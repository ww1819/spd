package com.spd.system.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.spd.system.domain.SysUserUiConfig;
import com.spd.system.mapper.SysUserUiConfigMapper;
import com.spd.system.service.ISysUserUiConfigService;

@Service
public class SysUserUiConfigServiceImpl implements ISysUserUiConfigService
{
    private static final Logger log = LoggerFactory.getLogger(SysUserUiConfigServiceImpl.class);

    @Autowired
    private SysUserUiConfigMapper sysUserUiConfigMapper;

    @Override
    public String getConfigValue(Long userId, String configKey)
    {
        if (userId == null || configKey == null)
        {
            return null;
        }
        try
        {
            SysUserUiConfig row = sysUserUiConfigMapper.selectByUserAndKey(userId, configKey);
            return row != null ? row.getConfigValue() : null;
        }
        catch (Exception e)
        {
            // 存量库未跑到 schema-version=3 时表可能不存在；读失败按无配置降级，避免首页刷屏 500
            log.warn("读取 sys_user_ui_config 失败（可执行结构补全或重启触发 DDL）: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public void saveConfig(Long userId, String configKey, String configValue)
    {
        SysUserUiConfig row = new SysUserUiConfig();
        row.setUserId(userId);
        row.setConfigKey(configKey);
        row.setConfigValue(configValue);
        try
        {
            sysUserUiConfigMapper.insertOrUpdate(row);
        }
        catch (Exception e)
        {
            log.warn("写入 sys_user_ui_config 失败（可执行结构补全或重启触发 DDL）: {}", e.getMessage());
        }
    }
}
