package com.spd.system.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.spd.common.annotation.DataSource;
import com.spd.common.constant.CacheConstants;
import com.spd.common.constant.UserConstants;
import com.spd.common.core.domain.entity.SysUser;
import com.spd.common.core.domain.model.LoginUser;
import com.spd.common.core.redis.RedisCache;
import com.spd.common.core.text.Convert;
import com.spd.common.enums.DataSourceType;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.system.domain.SysConfig;
import com.spd.system.domain.SysConfigTenant;
import com.spd.system.mapper.SysConfigMapper;
import com.spd.system.mapper.SysConfigTenantMapper;
import com.spd.system.service.ISysConfigService;

/**
 * 参数配置 服务层实现。
 * 全局模板：sys_config；组织机构覆盖：sys_config_tenant。
 *
 * @author spd
 */
@Service
public class SysConfigServiceImpl implements ISysConfigService
{
    /** 机构用户禁止覆盖的键（平台登录/账号策略等） */
    private static final Set<String> TENANT_EDIT_DENY_KEYS = new HashSet<>(Arrays.asList(
            "sys.account.captchaEnabled",
            "sys.account.registerUser",
            "sys.account.initialPassword",
            "hc.login.defaultCustomerId"
    ));

    private static final String[] TENANT_EDIT_DENY_PREFIXES = new String[] { "sso." };

    @Autowired
    private SysConfigMapper configMapper;

    @Autowired
    private SysConfigTenantMapper configTenantMapper;

    @Autowired
    private RedisCache redisCache;

    @PostConstruct
    public void init()
    {
        try {
            loadingConfigCache();
        } catch (Exception e) {
            System.err.println("警告: Redis连接失败，配置缓存初始化跳过。错误信息: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public SysConfig selectConfigById(Long configId)
    {
        SysConfig config = new SysConfig();
        config.setConfigId(configId);
        return configMapper.selectConfig(config);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public SysConfig selectConfigByIdForCurrentUser(Long configId)
    {
        SysConfig config = selectConfigById(configId);
        if (config == null)
        {
            return null;
        }
        applyTenantOverride(config, resolveTenantIdForConfig());
        return config;
    }

    @Override
    public String selectConfigByKey(String configKey)
    {
        String tenantId = resolveTenantIdForConfig();
        if (StringUtils.isNotEmpty(tenantId))
        {
            String tenantCached = readTenantCache(tenantId, configKey);
            if (tenantCached != null)
            {
                return tenantCached;
            }
            SysConfigTenant override = configTenantMapper.selectByTenantAndKey(tenantId, configKey);
            if (override != null)
            {
                String value = override.getConfigValue() != null ? override.getConfigValue() : StringUtils.EMPTY;
                writeTenantCache(tenantId, configKey, value);
                return value;
            }
        }

        try {
            String configValue = Convert.toStr(redisCache.getCacheObject(getCacheKey(configKey)));
            if (StringUtils.isNotEmpty(configValue))
            {
                return configValue;
            }
        } catch (Exception e) {
            // Redis不可用时，直接从数据库查询
        }
        SysConfig config = new SysConfig();
        config.setConfigKey(configKey);
        SysConfig retConfig = configMapper.selectConfig(config);
        if (StringUtils.isNotNull(retConfig))
        {
            try {
                redisCache.setCacheObject(getCacheKey(configKey), retConfig.getConfigValue());
            } catch (Exception e) {
                // Redis不可用时，忽略缓存操作
            }
            return retConfig.getConfigValue();
        }
        return StringUtils.EMPTY;
    }

    @Override
    public boolean selectCaptchaEnabled()
    {
        // 验证码在登录前无租户上下文，始终读全局
        String captchaEnabled;
        try {
            captchaEnabled = Convert.toStr(redisCache.getCacheObject(getCacheKey("sys.account.captchaEnabled")));
        } catch (Exception e) {
            captchaEnabled = null;
        }
        if (StringUtils.isEmpty(captchaEnabled))
        {
            SysConfig query = new SysConfig();
            query.setConfigKey("sys.account.captchaEnabled");
            SysConfig row = configMapper.selectConfig(query);
            captchaEnabled = row != null ? row.getConfigValue() : null;
        }
        if (StringUtils.isEmpty(captchaEnabled))
        {
            return true;
        }
        return Convert.toBool(captchaEnabled);
    }

    @Override
    public List<SysConfig> selectConfigList(SysConfig config)
    {
        List<SysConfig> list = configMapper.selectConfigList(config);
        applyTenantOverrides(list, resolveTenantIdForConfig());
        return list;
    }

    @Override
    public int insertConfig(SysConfig config)
    {
        if (isTenantOperator())
        {
            throw new ServiceException("机构用户不能新增全局参数定义，请联系平台管理员");
        }
        validateInterfaceConfig(config);
        int row = configMapper.insertConfig(config);
        if (row > 0)
        {
            try {
                redisCache.setCacheObject(getCacheKey(config.getConfigKey()), config.getConfigValue());
            } catch (Exception e) {
                // Redis不可用时，忽略缓存操作
            }
        }
        return row;
    }

    @Override
    public int updateConfig(SysConfig config)
    {
        validateInterfaceConfig(config);
        if (isTenantOperator())
        {
            return upsertTenantOverride(config);
        }

        SysConfig temp = configMapper.selectConfigById(config.getConfigId());
        if (!StringUtils.equals(temp.getConfigKey(), config.getConfigKey()))
        {
            try {
                redisCache.deleteObject(getCacheKey(temp.getConfigKey()));
            } catch (Exception e) {
                // Redis不可用时，忽略缓存操作
            }
        }

        int row = configMapper.updateConfig(config);
        if (row > 0)
        {
            try {
                redisCache.setCacheObject(getCacheKey(config.getConfigKey()), config.getConfigValue());
            } catch (Exception e) {
                // Redis不可用时，忽略缓存操作
            }
        }
        return row;
    }

    @Override
    public int updateConfigByKey(String configKey, String configValue, String updateBy)
    {
        if (StringUtils.isEmpty(configKey))
        {
            return 0;
        }
        SysConfig existing = configMapper.checkConfigKeyUnique(configKey);
        if (StringUtils.isNull(existing))
        {
            return 0;
        }
        String value = configValue != null ? configValue : "";
        if (isTenantOperator())
        {
            SysConfig patch = new SysConfig();
            patch.setConfigId(existing.getConfigId());
            patch.setConfigKey(existing.getConfigKey());
            patch.setConfigName(existing.getConfigName());
            patch.setConfigValue(value);
            patch.setConfigType(existing.getConfigType());
            patch.setRemark(existing.getRemark());
            patch.setUpdateBy(updateBy);
            return upsertTenantOverride(patch);
        }
        int row = configMapper.updateConfigValueById(existing.getConfigId(), value, updateBy);
        if (row > 0)
        {
            try {
                redisCache.setCacheObject(getCacheKey(configKey), value);
            } catch (Exception e) {
                // Redis不可用时，忽略缓存操作
            }
        }
        return row;
    }

    @Override
    public void deleteConfigByIds(Long[] configIds)
    {
        if (isTenantOperator())
        {
            clearTenantOverridesByConfigIds(configIds);
            return;
        }
        for (Long configId : configIds)
        {
            SysConfig config = selectConfigById(configId);
            if (StringUtils.equals(UserConstants.YES, config.getConfigType()))
            {
                throw new ServiceException(String.format("内置参数【%1$s】不能删除 ", config.getConfigKey()));
            }
            configMapper.deleteConfigById(configId);
            try {
                redisCache.deleteObject(getCacheKey(config.getConfigKey()));
            } catch (Exception e) {
                // Redis不可用时，忽略缓存操作
            }
        }
    }

    @Override
    public void loadingConfigCache()
    {
        try {
            List<SysConfig> configsList = configMapper.selectConfigList(new SysConfig());
            for (SysConfig config : configsList)
            {
                redisCache.setCacheObject(getCacheKey(config.getConfigKey()), config.getConfigValue());
            }
        } catch (Exception e) {
            System.err.println("警告: 加载配置缓存失败，Redis可能未启动。错误信息: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void clearConfigCache()
    {
        try {
            Collection<String> keys = redisCache.keys(CacheConstants.SYS_CONFIG_KEY + "*");
            redisCache.deleteObject(keys);
        } catch (Exception e) {
            // Redis不可用时，忽略缓存操作
        }
    }

    @Override
    public void resetConfigCache()
    {
        if (isTenantOperator())
        {
            String tenantId = requireTenantId();
            clearTenantCache(tenantId);
            return;
        }
        clearConfigCache();
        loadingConfigCache();
    }

    @Override
    public boolean checkConfigKeyUnique(SysConfig config)
    {
        Long configId = StringUtils.isNull(config.getConfigId()) ? -1L : config.getConfigId();
        SysConfig info = configMapper.checkConfigKeyUnique(config.getConfigKey());
        if (StringUtils.isNotNull(info) && info.getConfigId().longValue() != configId.longValue())
        {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    private int upsertTenantOverride(SysConfig config)
    {
        String tenantId = requireTenantId();
        String configKey = StringUtils.trim(config.getConfigKey());
        if (StringUtils.isEmpty(configKey) && config.getConfigId() != null)
        {
            SysConfig global = selectConfigById(config.getConfigId());
            if (global != null)
            {
                configKey = global.getConfigKey();
                if (StringUtils.isEmpty(config.getConfigName()))
                {
                    config.setConfigName(global.getConfigName());
                }
            }
        }
        if (StringUtils.isEmpty(configKey))
        {
            throw new ServiceException("参数键名不能为空");
        }
        assertTenantMayEdit(configKey);

        SysConfig global = configMapper.checkConfigKeyUnique(configKey);
        if (global == null)
        {
            throw new ServiceException("参数不存在，机构用户只能修改已有参数键值");
        }

        String value = config.getConfigValue() != null ? config.getConfigValue() : "";
        String updateBy = StringUtils.isNotEmpty(config.getUpdateBy()) ? config.getUpdateBy() : SecurityUtils.getUserIdStr();
        SysConfigTenant existing = configTenantMapper.selectByTenantAndKey(tenantId, configKey);
        if (existing != null)
        {
            SysConfigTenant patch = new SysConfigTenant();
            patch.setTenantId(tenantId);
            patch.setConfigKey(configKey);
            patch.setConfigName(StringUtils.isNotEmpty(config.getConfigName()) ? config.getConfigName() : existing.getConfigName());
            patch.setConfigValue(value);
            patch.setRemark(config.getRemark());
            patch.setUpdateBy(updateBy);
            int row = configTenantMapper.updateConfigTenant(patch);
            writeTenantCache(tenantId, configKey, value);
            return row;
        }

        SysConfigTenant ins = new SysConfigTenant();
        ins.setTenantId(tenantId);
        ins.setConfigKey(configKey);
        ins.setConfigName(StringUtils.isNotEmpty(config.getConfigName()) ? config.getConfigName() : global.getConfigName());
        ins.setConfigValue(value);
        ins.setConfigType("N");
        ins.setRemark(config.getRemark());
        ins.setCreateBy(updateBy);
        int row = configTenantMapper.insertConfigTenant(ins);
        writeTenantCache(tenantId, configKey, value);
        return row;
    }

    private void clearTenantOverridesByConfigIds(Long[] configIds)
    {
        String tenantId = requireTenantId();
        List<String> keys = new ArrayList<>();
        for (Long configId : configIds)
        {
            SysConfig config = selectConfigById(configId);
            if (config == null || StringUtils.isEmpty(config.getConfigKey()))
            {
                continue;
            }
            assertTenantMayEdit(config.getConfigKey());
            keys.add(config.getConfigKey());
            deleteTenantCache(tenantId, config.getConfigKey());
        }
        if (keys.isEmpty())
        {
            return;
        }
        configTenantMapper.deleteByTenantAndKeys(tenantId, keys);
    }

    private void applyTenantOverrides(List<SysConfig> list, String tenantId)
    {
        if (list == null || list.isEmpty() || StringUtils.isEmpty(tenantId))
        {
            return;
        }
        List<SysConfigTenant> overrides = configTenantMapper.selectByTenantId(tenantId);
        if (overrides == null || overrides.isEmpty())
        {
            return;
        }
        Map<String, SysConfigTenant> map = new HashMap<>();
        for (SysConfigTenant ov : overrides)
        {
            if (ov != null && StringUtils.isNotEmpty(ov.getConfigKey()))
            {
                map.put(ov.getConfigKey(), ov);
            }
        }
        for (SysConfig row : list)
        {
            if (row == null || StringUtils.isEmpty(row.getConfigKey()))
            {
                continue;
            }
            SysConfigTenant ov = map.get(row.getConfigKey());
            if (ov != null)
            {
                row.setConfigValue(ov.getConfigValue());
                if (StringUtils.isNotEmpty(ov.getRemark()))
                {
                    row.setRemark(ov.getRemark());
                }
            }
        }
    }

    private void applyTenantOverride(SysConfig config, String tenantId)
    {
        if (config == null || StringUtils.isEmpty(tenantId) || StringUtils.isEmpty(config.getConfigKey()))
        {
            return;
        }
        SysConfigTenant ov = configTenantMapper.selectByTenantAndKey(tenantId, config.getConfigKey());
        if (ov != null)
        {
            config.setConfigValue(ov.getConfigValue());
            if (StringUtils.isNotEmpty(ov.getRemark()))
            {
                config.setRemark(ov.getRemark());
            }
        }
    }

    private void assertTenantMayEdit(String configKey)
    {
        String key = StringUtils.trim(configKey);
        if (TENANT_EDIT_DENY_KEYS.contains(key))
        {
            throw new ServiceException("参数【" + key + "】仅平台管理员可修改");
        }
        for (String prefix : TENANT_EDIT_DENY_PREFIXES)
        {
            if (key.startsWith(prefix))
            {
                throw new ServiceException("参数【" + key + "】仅平台管理员可修改");
            }
        }
    }

    /**
     * 机构用户：登录快照有 customerId。平台超管即使带 X-Tenant-Id 也不走覆盖写。
     */
    private boolean isTenantOperator()
    {
        try
        {
            LoginUser loginUser = SecurityUtils.getLoginUser();
            if (loginUser == null || loginUser.getUser() == null)
            {
                return false;
            }
            SysUser user = loginUser.getUser();
            if (SecurityUtils.isAdmin(user.getUserId()))
            {
                return false;
            }
            return StringUtils.isNotEmpty(user.getCustomerId());
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private String resolveTenantIdForConfig()
    {
        if (!isTenantOperator())
        {
            return null;
        }
        try
        {
            return StringUtils.trimToNull(SecurityUtils.getCustomerId());
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String requireTenantId()
    {
        String tenantId = resolveTenantIdForConfig();
        if (StringUtils.isEmpty(tenantId))
        {
            throw new ServiceException("无法解析当前组织机构，请重新登录后重试");
        }
        return tenantId;
    }

    private String getCacheKey(String configKey)
    {
        return CacheConstants.SYS_CONFIG_KEY + configKey;
    }

    private String getTenantCacheKey(String tenantId, String configKey)
    {
        return CacheConstants.SYS_CONFIG_KEY + "t:" + tenantId + ":" + configKey;
    }

    /** 命中本院缓存返回值；未命中返回 null（与空串覆盖区分） */
    private String readTenantCache(String tenantId, String configKey)
    {
        try
        {
            Object cached = redisCache.getCacheObject(getTenantCacheKey(tenantId, configKey));
            if (cached == null)
            {
                return null;
            }
            return Convert.toStr(cached);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private void writeTenantCache(String tenantId, String configKey, String value)
    {
        try
        {
            redisCache.setCacheObject(getTenantCacheKey(tenantId, configKey), value != null ? value : "");
        }
        catch (Exception e)
        {
            // ignore
        }
    }

    private void deleteTenantCache(String tenantId, String configKey)
    {
        try
        {
            redisCache.deleteObject(getTenantCacheKey(tenantId, configKey));
        }
        catch (Exception e)
        {
            // ignore
        }
    }

    private void clearTenantCache(String tenantId)
    {
        try
        {
            Collection<String> keys = redisCache.keys(CacheConstants.SYS_CONFIG_KEY + "t:" + tenantId + ":*");
            if (keys != null && !keys.isEmpty())
            {
                redisCache.deleteObject(keys);
            }
        }
        catch (Exception e)
        {
            // ignore
        }
    }

    private void validateInterfaceConfig(SysConfig config)
    {
        if (config == null || StringUtils.isEmpty(config.getConfigKey()))
        {
            return;
        }
        String key = StringUtils.trim(config.getConfigKey());
        String value = StringUtils.trim(config.getConfigValue());
        if ("spd.interface.ip".equals(key))
        {
            if (StringUtils.isEmpty(value))
            {
                throw new ServiceException("参数 spd.interface.ip 不能为空");
            }
            String hostRegex = "^(localhost|((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3})|([a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(\\.[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*))$";
            if (!value.matches(hostRegex))
            {
                throw new ServiceException("参数 spd.interface.ip 格式不正确，请填写IP、域名或localhost（不含协议和端口）");
            }
        }
        if ("spd.interface.port".equals(key))
        {
            if (StringUtils.isEmpty(value))
            {
                throw new ServiceException("参数 spd.interface.port 不能为空");
            }
            if (!value.matches("^\\d{1,5}$"))
            {
                throw new ServiceException("参数 spd.interface.port 格式不正确，请填写1-65535的数字");
            }
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65535)
            {
                throw new ServiceException("参数 spd.interface.port 超出范围，请填写1-65535");
            }
        }
    }
}
