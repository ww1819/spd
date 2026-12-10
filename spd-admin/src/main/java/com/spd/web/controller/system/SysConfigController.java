package com.spd.web.controller.system;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.spd.common.annotation.Log;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.core.page.TableDataInfo;
import com.spd.common.enums.BusinessType;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.poi.ExcelUtil;
import com.spd.system.domain.SbCustomer;
import com.spd.system.domain.SysConfig;
import com.spd.system.service.ISbCustomerService;
import com.spd.system.service.ISysConfigService;

/**
 * 参数配置 信息操作处理。
 * 全局模板：sys_config（平台维护）；本院覆盖：sys_config_tenant（机构管理员维护，互不影响）。
 * 列表/按键取值：平台与机构均可；增删改定义仅平台；机构改键值写入本院覆盖。
 *
 * @author spd
 */
@RestController
@RequestMapping("/system/config")
public class SysConfigController extends BaseController
{
    /** 布局设置等按键更新允许的品牌/Logo 相关键 */
    private static final Set<String> UPDATE_BY_KEY_WHITELIST = new HashSet<>(Arrays.asList(
            "sys.index.sidebarLogo"
    ));

    private static final String HOSPITAL_NAME_KEY = "sys.hospital.name";
    private static final String HOSPITAL_NAME_LABEL = "组织机构名称";

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ISbCustomerService sbCustomerService;

    /**
     * 获取参数配置列表。
     * 平台：需 system:config:list；机构：已登录即可。
     * 机构用户看到的键值为本院覆盖（无覆盖则回落全局模板）。
     */
    @PreAuthorize("(@ss.isPlatformUser() and @ss.hasPermi('system:config:list')) or @ss.isTenantUser()")
    @GetMapping("/list")
    public TableDataInfo list(SysConfig config)
    {
        startPage();
        List<SysConfig> list = configService.selectConfigList(config);
        applyOrgNameToHospitalConfig(list);
        return getDataTable(list);
    }

    @Log(title = "参数管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.isPlatformUser() and @ss.hasPermi('system:config:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysConfig config)
    {
        List<SysConfig> list = configService.selectConfigList(config);
        ExcelUtil<SysConfig> util = new ExcelUtil<SysConfig>(SysConfig.class);
        util.exportExcel(response, list, "参数数据");
    }

    /**
     * 根据参数编号获取详细信息（叠加本院覆盖值）
     */
    @PreAuthorize("(@ss.isPlatformUser() and @ss.hasPermi('system:config:query')) or (@ss.isTenantUser() and @ss.hasPermi('system:config:edit'))")
    @GetMapping(value = "/{configId}")
    public AjaxResult getInfo(@PathVariable Long configId)
    {
        return success(configService.selectConfigByIdForCurrentUser(configId));
    }

    /**
     * 根据参数键名查询参数值。
     * sys.hospital.name：优先取当前登录账号所属组织机构名称。
     * 其余键：本院覆盖优先，否则全局模板。
     */
    @GetMapping(value = "/configKey/{configKey}")
    public AjaxResult getConfigKey(@PathVariable String configKey)
    {
        if (HOSPITAL_NAME_KEY.equals(configKey)) {
            String orgName = resolveCurrentOrgName();
            if (StringUtils.isNotEmpty(orgName)) {
                return success(orgName);
            }
        }
        return success(configService.selectConfigByKey(configKey));
    }

    /** 列表中把「使用医院名称」展示为组织机构名称，键值取当前机构名 */
    private void applyOrgNameToHospitalConfig(List<SysConfig> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        String orgName = resolveCurrentOrgName();
        for (SysConfig row : list) {
            if (row == null || !HOSPITAL_NAME_KEY.equals(row.getConfigKey())) {
                continue;
            }
            row.setConfigName(HOSPITAL_NAME_LABEL);
            if (StringUtils.isNotEmpty(orgName)) {
                row.setConfigValue(orgName);
            }
            if (StringUtils.isEmpty(row.getRemark()) || row.getRemark().contains("医院名称")) {
                row.setRemark("取当前登录账号所属组织机构名称");
            }
        }
    }

    private String resolveCurrentOrgName() {
        try {
            String customerId = StringUtils.trimToEmpty(SecurityUtils.getCustomerId());
            if (StringUtils.isEmpty(customerId)) {
                customerId = StringUtils.trimToEmpty(SecurityUtils.resolveEffectiveTenantId(null));
            }
            if (StringUtils.isEmpty(customerId)) {
                return null;
            }
            SbCustomer customer = sbCustomerService.selectSbCustomerById(customerId);
            return customer != null ? customer.getCustomerName() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 新增参数配置（仅平台用户；机构用户不能新增全局定义）
     */
    @PreAuthorize("@ss.isPlatformUser() and @ss.hasPermi('system:config:add')")
    @Log(title = "参数管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SysConfig config)
    {
        if (!configService.checkConfigKeyUnique(config))
        {
            return error("新增参数'" + config.getConfigName() + "'失败，参数键名已存在");
        }
        config.setCreateBy(getUserIdStr());
        return toAjax(configService.insertConfig(config));
    }

    /**
     * 修改参数配置。
     * 平台：改全局模板；机构管理员：写本院覆盖（需 system:config:edit）。
     */
    @PreAuthorize("(@ss.isPlatformUser() and @ss.hasPermi('system:config:edit')) or (@ss.isTenantUser() and @ss.hasPermi('system:config:edit'))")
    @Log(title = "参数管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SysConfig config)
    {
        if (!configService.checkConfigKeyUnique(config))
        {
            return error("修改参数'" + config.getConfigName() + "'失败，参数键名已存在");
        }
        config.setUpdateBy(getUserIdStr());
        return toAjax(configService.updateConfig(config));
    }

    /**
     * 按键名更新白名单参数（侧栏 Logo 等；机构用户写本院覆盖）
     */
    @PreAuthorize("@ss.hasPermi('system:config:edit')")
    @Log(title = "参数管理", businessType = BusinessType.UPDATE)
    @PutMapping("/updateByKey")
    public AjaxResult updateByKey(@RequestBody Map<String, String> body)
    {
        String configKey = body != null ? body.get("configKey") : null;
        String configValue = body != null ? body.get("configValue") : null;
        if (StringUtils.isEmpty(configKey))
        {
            return error("参数键名不能为空");
        }
        if (!UPDATE_BY_KEY_WHITELIST.contains(configKey))
        {
            return error("该参数不允许按键更新");
        }
        if ("sys.index.sidebarLogo".equals(configKey)
                && !"0".equals(configValue) && !"1".equals(configValue) && !"2".equals(configValue))
        {
            return error("侧边栏Logo参数值只能为 0（隐藏）、1 或 2");
        }
        int rows = configService.updateConfigByKey(configKey, configValue, getUserIdStr());
        if (rows <= 0)
        {
            return error("参数不存在或更新失败，请先执行 Logo 参数种子脚本");
        }
        return success();
    }

    /**
     * 删除参数配置。
     * 平台：删全局定义；机构：清除本院覆盖（恢复为全局模板值）。
     */
    @PreAuthorize("(@ss.isPlatformUser() and @ss.hasPermi('system:config:remove')) or (@ss.isTenantUser() and @ss.hasPermi('system:config:remove'))")
    @Log(title = "参数管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{configIds}")
    public AjaxResult remove(@PathVariable Long[] configIds)
    {
        configService.deleteConfigByIds(configIds);
        return success();
    }

    /**
     * 刷新参数缓存。平台清全局；机构仅清本院覆盖缓存。
     */
    @PreAuthorize("(@ss.isPlatformUser() and @ss.hasPermi('system:config:remove')) or (@ss.isTenantUser() and @ss.hasPermi('system:config:remove'))")
    @Log(title = "参数管理", businessType = BusinessType.CLEAN)
    @DeleteMapping("/refreshCache")
    public AjaxResult refreshCache()
    {
        configService.resetConfigCache();
        return success();
    }
}
