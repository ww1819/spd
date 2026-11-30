package com.spd.web.controller.system;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.spd.common.constant.Constants;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.core.domain.entity.SysMenu;
import com.spd.common.core.domain.entity.SysUser;
import com.spd.common.core.domain.model.LoginBody;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.core.domain.model.LoginUser;
import com.spd.framework.web.service.SysLoginService;
import com.spd.framework.web.service.SysPermissionService;
import com.spd.framework.web.service.TokenService;
import com.spd.system.domain.SbCustomer;
import com.spd.system.mapper.HcCustomerMenuMapper;
import com.spd.system.service.ISbCustomerService;
import com.spd.system.service.ISysConfigService;
import com.spd.system.service.ISysMenuService;
import com.spd.system.service.ISysPostService;
import com.spd.system.service.ISysUserService;
import com.spd.system.service.ITenantScopeService;

/**
 * 登录验证
 *
 * @author spd
 */
@RestController
public class SysLoginController
{
    @Autowired
    private SysLoginService loginService;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private ISbCustomerService sbCustomerService;

    @Autowired
    private HcCustomerMenuMapper hcCustomerMenuMapper;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ISysPostService postService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ITenantScopeService tenantScopeService;

    /**
     * 登录方法
     *
     * @param loginBody 登录信息
     * @return 结果
     */
    @PostMapping("/login")
    public AjaxResult login(@RequestBody LoginBody loginBody)
    {
        AjaxResult ajax = AjaxResult.success();
        String username = loginBody.getUsername();
        String customerId = loginBody.getCustomerId();
        String systemType = loginBody.getSystemType();
        String token = loginService.login(username, loginBody.getPassword(), loginBody.getCode(), loginBody.getUuid(), customerId, systemType);
        ajax.put(Constants.TOKEN, token);
        if (StringUtils.isNotEmpty(customerId)) {
            putTenantIfPresent(ajax, customerId);
        }
        return ajax;
    }

    /**
     * 平台管理员切换为指定租户的机构管理员（super_01）并重签 token。
     */
    @PostMapping("/switchTenant")
    public AjaxResult switchTenant(@RequestBody LoginBody loginBody)
    {
        String customerId = loginBody != null ? loginBody.getCustomerId() : null;
        String systemType = loginBody != null ? loginBody.getSystemType() : null;
        String token = loginService.switchTenantAsSuper(customerId, systemType);
        AjaxResult ajax = AjaxResult.success();
        ajax.put(Constants.TOKEN, token);
        putTenantIfPresent(ajax, customerId);
        return ajax;
    }

    /**
     * 登录页租户下拉选项（未登录可访问，需在安全配置中放行）
     * 仿照设备系统：耗材登录传 systemType=hc 仅返回耗材启用租户（hc_status=0），设备登录不传或传其他仅返回设备启用租户（status=0）
     *
     * @param systemType 可选，hc=耗材系统（只返回 hc_status=0 的租户），不传或其它=设备系统（只返回 status=0 的租户）
     */
    @GetMapping("/getCustomerOptions")
    public AjaxResult getCustomerOptions(String systemType)
    {
        SbCustomer q = new SbCustomer();
        q.setHcStatus("0");
        List<SbCustomer> list = sbCustomerService.selectSbCustomerList(q);
        List<java.util.Map<String, String>> options = new java.util.ArrayList<>();
        for (SbCustomer c : list) {
            if (c.getDeleteTime() == null && c.getCustomerId() != null) {
                java.util.Map<String, String> m = new java.util.HashMap<>();
                m.put("customerId", c.getCustomerId());
                m.put("customerCode", c.getCustomerCode());
                m.put("customerName", c.getCustomerName());
                options.add(m);
            }
        }
        AjaxResult ajax = AjaxResult.success(options);
        if ("hc".equalsIgnoreCase(StringUtils.trimToEmpty(systemType))) {
            String def = StringUtils.trimToEmpty(configService.selectConfigByKey("hc.login.defaultCustomerId"));
            if (StringUtils.isNotEmpty(def)) {
                ajax.put("defaultCustomerId", def);
            }
        }
        return ajax;
    }

    /**
     * 获取用户信息
     *
     * @return 用户信息
     */
    @GetMapping("getInfo")
    public AjaxResult getInfo()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysUser user = loginUser.getUser();
        refreshHcConsumablePostIds(user);
        // 消息提醒权限以库为准（授权后无需重新登录即可 getInfo 刷新）
        if (user != null && user.getUserId() != null)
        {
            SysUser dbUser = userService.selectUserById(user.getUserId());
            if (dbUser != null)
            {
                user.setMessageReminderKeys(dbUser.getMessageReminderKeys());
                user.setMessageReminderPopupKeys(dbUser.getMessageReminderPopupKeys());
                user.setHomePageKeys(dbUser.getHomePageKeys());
                user.setDefaultWarehouseId(dbUser.getDefaultWarehouseId());
                user.setDefaultDepartmentId(dbUser.getDefaultDepartmentId());
            }
        }
        Set<String> roles = permissionService.getRolePermission(user);
        Set<String> permissions = permissionService.getMenuPermission(user);
        loginUser.setPermissions(permissions);
        tokenService.setLoginUser(loginUser);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("user", user);
        ajax.put("roles", roles);
        ajax.put("permissions", permissions);
        String[] reminderKeys = com.spd.system.service.impl.SysUserServiceImpl.splitMessageReminderKeys(
            user != null ? user.getMessageReminderKeys() : null);
        ajax.put("messageReminderKeys", reminderKeys);
        String[] popupKeys = com.spd.system.service.impl.SysUserServiceImpl.splitMessageReminderKeys(
            user != null ? user.getMessageReminderPopupKeys() : null);
        ajax.put("messageReminderPopupKeys", popupKeys);
        ajax.put("homePageKeys", com.spd.system.service.impl.SysUserServiceImpl.splitHomePageKeys(
            user != null ? user.getHomePageKeys() : null));
        // 平台管理员 user.customerId 为空，须回落请求头 X-Tenant-Id / TenantContext（登录页所选机构）
        putTenantIfPresent(ajax, SecurityUtils.resolveEffectiveTenantId(user != null ? user.getCustomerId() : null));
        putTenantSuperFlag(ajax, user);
        return ajax;
    }

    /** 从 sys_user_post 刷新当前用户的耗材工作组（岗位）ID */
    private void refreshHcConsumablePostIds(SysUser user)
    {
        if (user == null || user.getUserId() == null)
        {
            return;
        }
        java.util.List<Long> ids = postService.selectPostListByUserId(user.getUserId());
        if (ids != null && !ids.isEmpty())
        {
            user.setPostIds(ids.toArray(new Long[0]));
        }
        else
        {
            user.setPostIds(null);
        }
    }

    /** 是否机构管理员（super 账号），供前端控制仅 super 可见的功能 */
    private void putTenantSuperFlag(AjaxResult ajax, SysUser user)
    {
        if (user == null || user.getUserId() == null)
        {
            ajax.put("tenantSuper", false);
            return;
        }
        String customerId = StringUtils.trimToEmpty(SecurityUtils.resolveEffectiveTenantId(user.getCustomerId()));
        ajax.put("tenantSuper", StringUtils.isNotEmpty(customerId)
            && tenantScopeService.isTenantSuper(user.getUserId(), customerId));
    }

    /**
     * 若为租户用户则放入租户信息（customerName 用于首页展示；customerId、customerCode 供前端请求携带，界面可隐藏）
     */
    private void putTenantIfPresent(AjaxResult ajax, String customerId)
    {
        if (StringUtils.isEmpty(customerId)) {
            return;
        }
        SbCustomer customer = sbCustomerService.selectSbCustomerById(customerId);
        if (customer == null) {
            return;
        }
        java.util.Map<String, Object> tenant = new java.util.HashMap<>();
        tenant.put("customerName", customer.getCustomerName());
        tenant.put("customerId", customer.getCustomerId());
        tenant.put("customerCode", customer.getCustomerCode());
        tenant.put("tenantKey", StringUtils.isNotEmpty(customer.getTenantKey()) ? customer.getTenantKey() : null);
        tenant.put("priceDecimalPlaces", customer.getPriceDecimalPlaces() != null ? customer.getPriceDecimalPlaces() : 3);
        tenant.put("amountDecimalPlaces", customer.getAmountDecimalPlaces() != null ? customer.getAmountDecimalPlaces() : 3);
        tenant.put("moneyRoundMode", StringUtils.isNotEmpty(customer.getMoneyRoundMode()) ? customer.getMoneyRoundMode() : "HALF_UP");
        ajax.put("tenant", tenant);
    }

    /**
     * 实时获取当前用户租户信息（避免前端仅依赖登录态缓存）。
     */
    @GetMapping("getCurrentTenant")
    public AjaxResult getCurrentTenant()
    {
        AjaxResult ajax = AjaxResult.success();
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser == null || loginUser.getUser() == null) {
            return ajax;
        }
        // 与 getInfo 一致：平台管理员无绑定 customerId 时，用工作台所选租户（请求头）
        putTenantIfPresent(ajax, SecurityUtils.resolveEffectiveTenantId(loginUser.getUser().getCustomerId()));
        return ajax;
    }

    /**
     * 获取路由信息
     *
     * @return 路由信息
     */
    @GetMapping("getRouters")
    public AjaxResult getRouters()
    {
        Long userId = SecurityUtils.getUserId();
        SysUser user = SecurityUtils.getLoginUser() != null ? SecurityUtils.getLoginUser().getUser() : null;
        boolean forTenant = user != null && StringUtils.isNotEmpty(user.getCustomerId());
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId, forTenant);
        Set<Long> pausedMenuIds = null;
        if (user != null && StringUtils.isNotEmpty(user.getCustomerId())) {
            List<Long> list = hcCustomerMenuMapper.selectPausedMenuIdsByTenantId(user.getCustomerId());
            if (list != null && !list.isEmpty()) {
                pausedMenuIds = new HashSet<>(list);
            }
        }
        return AjaxResult.success(menuService.buildMenus(menus, pausedMenuIds));
    }
}
