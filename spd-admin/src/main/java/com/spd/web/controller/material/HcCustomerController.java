package com.spd.web.controller.material;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.spd.common.core.controller.BaseController;
import com.spd.common.annotation.Log;
import com.spd.common.constant.UserConstants;
import com.spd.common.enums.BusinessType;
import com.spd.common.enums.TenantEnum;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.core.page.TableDataInfo;
import com.spd.system.domain.SbCustomer;
import com.spd.system.domain.hc.HcCustomerMenu;
import com.spd.system.domain.hc.HcCustomerPeriodLog;
import com.spd.system.domain.hc.HcCustomerStatusLog;
import com.spd.system.mapper.HcCustomerMenuMapper;
import com.spd.system.mapper.HcCustomerPeriodLogMapper;
import com.spd.system.mapper.HcCustomerStatusLogMapper;
import com.spd.system.mapper.HcUserPermissionMenuMapper;
import com.spd.system.mapper.SysPostMenuMapper;
import com.spd.system.service.ISbCustomerService;
import com.spd.system.service.ITenantDataPurgeService;
import com.spd.common.core.domain.entity.SysMenu;
import com.spd.common.exception.ServiceException;
import com.spd.system.service.ISysMenuService;

/**
 * 耗材系统-客户启停记录与时间段、耗材客户菜单权限分配（与设备共用客户列表，耗材侧单独记录）
 */
@RestController
@RequestMapping("/material/system/customer")
@PreAuthorize("@ss.isPlatformUser()")
public class HcCustomerController extends BaseController {

  @Autowired
  private HcCustomerStatusLogMapper hcCustomerStatusLogMapper;
  @Autowired
  private HcCustomerPeriodLogMapper hcCustomerPeriodLogMapper;
  @Autowired
  private ISysMenuService sysMenuService;
  @Autowired
  private HcCustomerMenuMapper hcCustomerMenuMapper;
  @Autowired
  private HcUserPermissionMenuMapper hcUserPermissionMenuMapper;
  @Autowired
  private SysPostMenuMapper sysPostMenuMapper;
  @Autowired
  private ISbCustomerService sbCustomerService;
  @Autowired
  private ITenantDataPurgeService tenantDataPurgeService;

  /** 耗材侧客户列表 */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:list') or @ss.hasPermi('hc:system:customerMenuManage:list')")
  @GetMapping("/list")
  public TableDataInfo listCustomers(SbCustomer query) {
    startPage();
    List<SbCustomer> list = sbCustomerService.selectSbCustomerList(query);
    return getDataTable(list);
  }

  /** 耗材侧客户详情（含 hcStatus、hcPlannedDisableTime） */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @GetMapping("/{customerId}")
  public AjaxResult getInfo(@PathVariable String customerId) {
    if (StringUtils.isEmpty(customerId)) {
      return error("客户ID不能为空");
    }
    SbCustomer customer = sbCustomerService.selectSbCustomerById(customerId);
    return customer != null ? success(customer) : error("客户不存在");
  }

  /** 耗材侧客户更新：客户名称、备注、耗材状态、耗材/设备系统计划停用时间（不修改设备侧 status） */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @PutMapping
  public AjaxResult update(@RequestBody SbCustomer body) {
    if (body == null || StringUtils.isEmpty(body.getCustomerId())) {
      return error("客户ID不能为空");
    }
    SbCustomer existing = sbCustomerService.selectSbCustomerById(body.getCustomerId());
    if (existing == null) {
      return error("客户不存在");
    }
    existing.setCustomerName(body.getCustomerName());
    existing.setRemark(body.getRemark());
    existing.setHcStatus(body.getHcStatus());
    existing.setHcPlannedDisableTime(body.getHcPlannedDisableTime());
    existing.setSocialCreditCode(body.getSocialCreditCode());
    existing.setAddress(body.getAddress());
    existing.setContactName(body.getContactName());
    existing.setContactPhone(body.getContactPhone());
    existing.setUpdateBy(SecurityUtils.getUserIdStr());
    return toAjax(sbCustomerService.updateSbCustomer(existing));
  }

  @PreAuthorize("@ss.hasPermi('hc:system:customer:list')")
  @GetMapping("/tenantEnumList")
  public AjaxResult tenantEnumList() {
    return success(TenantEnum.toVoList());
  }

  @PreAuthorize("@ss.hasPermi('hc:system:customer:list')")
  @Log(title = "耗材客户", businessType = BusinessType.INSERT)
  @PostMapping
  public AjaxResult add(@Validated @RequestBody SbCustomer customer) {
    if (StringUtils.isEmpty(customer.getTenantKey())) {
      return error("请从代码内租户列表选择租户类型（tenantKey）");
    }
    if (UserConstants.NOT_UNIQUE == sbCustomerService.checkSbCustomerCodeUnique(customer)) {
      return error("新增客户'" + customer.getCustomerName() + "'失败，客户编码已存在");
    }
    customer.setCreateBy(SecurityUtils.getUserIdStr());
    java.util.Map<String, Object> data = sbCustomerService.insertSbCustomer(customer);
    AjaxResult ajax = success(data);
    Object msg = data != null ? data.get("message") : null;
    if (msg != null) {
      ajax.put("msg", String.valueOf(msg));
    }
    return ajax;
  }

  @PreAuthorize("@ss.hasPermi('hc:system:customer:list')")
  @Log(title = "耗材客户", businessType = BusinessType.DELETE)
  @DeleteMapping("/{customerId}")
  public AjaxResult remove(@PathVariable String customerId) {
    return toAjax(sbCustomerService.deleteSbCustomerById(customerId));
  }

  /** 耗材侧客户启停用（更新 hc_status，写 hc_customer_status_log、hc_customer_period_log） */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @PutMapping("/changeHcStatus")
  public AjaxResult changeHcStatus(@RequestBody ChangeHcStatusBody body) {
    if (body == null || StringUtils.isEmpty(body.getCustomerId()) || StringUtils.isEmpty(body.getStatus())) {
      return error("客户ID和状态不能为空");
    }
    if (StringUtils.isEmpty(body.getStatusChangeReason()) || body.getStatusChangeReason().trim().isEmpty()) {
      return error("请输入启停用原因");
    }
    return toAjax(sbCustomerService.changeHcStatus(body.getCustomerId(), body.getStatus(), body.getStatusChangeReason()));
  }

  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @GetMapping("/statusLog")
  public AjaxResult getStatusLogs(@RequestParam String tenantId) {
    if (StringUtils.isEmpty(tenantId)) {
      return error("租户ID不能为空");
    }
    List<HcCustomerStatusLog> list = hcCustomerStatusLogMapper.selectByTenantId(tenantId);
    return success(list);
  }

  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @GetMapping("/periodLog")
  public AjaxResult getPeriodLogs(@RequestParam String tenantId) {
    if (StringUtils.isEmpty(tenantId)) {
      return error("租户ID不能为空");
    }
    List<HcCustomerPeriodLog> list = hcCustomerPeriodLogMapper.selectByTenantId(tenantId);
    return success(list);
  }

  /** 耗材客户权限分配：菜单树（排除客户管理、客户菜单功能管理） */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @GetMapping("/treeselectMenu")
  public AjaxResult treeselectMenu() {
    return success(sysMenuService.selectMenuTreeForHcCustomerAssign());
  }

  /** 耗材客户权限：已分配菜单ID列表 */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @GetMapping("/menuIds/{customerId}")
  public AjaxResult getMenuIds(@PathVariable("customerId") String customerId) {
    if (StringUtils.isEmpty(customerId)) {
      return error("客户ID不能为空");
    }
    List<Long> menuIds = hcCustomerMenuMapper.selectMenuIdsByTenantId(customerId);
    return success(menuIds != null ? menuIds.stream().map(String::valueOf).collect(Collectors.toList()) : new ArrayList<>());
  }

  /** 耗材客户权限：保存（覆盖）；收回的菜单会同步从该租户下工作组(sys_post_menu)与用户(hc_user_permission_menu)中移除；本次开通的菜单会同步标记 sys_menu.default_open_to_customer=1 */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @PutMapping("/menu")
  @Transactional(rollbackFor = Exception.class)
  public AjaxResult saveMenus(@RequestParam String customerId, @RequestBody SaveMenusBody body) {
    if (StringUtils.isEmpty(customerId)) {
      return error("客户ID不能为空");
    }
    List<Long> menuIds = new ArrayList<>();
    if (body != null && body.getMenuIds() != null) {
      for (Object id : body.getMenuIds()) {
        if (id instanceof Number) {
          menuIds.add(((Number) id).longValue());
        } else if (id != null && !StringUtils.isEmpty(id.toString())) {
          try {
            menuIds.add(Long.parseLong(id.toString()));
          } catch (NumberFormatException ignored) { }
        }
      }
    }
    // 勾选父目录时一并写入全部子孙菜单 ID，避免 hc_customer_menu 仅有父节点导致工作组/用户授权树缺少「收货确认」等子功能
    List<Long> oldMenuIds = hcCustomerMenuMapper.selectMenuIdsByTenantId(customerId);
    if (oldMenuIds == null) {
      oldMenuIds = new ArrayList<>();
    }
    menuIds = sysMenuService.expandMenuIdsWithDescendants(menuIds);
    // 去重，避免同批 insert 出现重复 (tenant_id, menu_id)
    menuIds = menuIds.stream().filter(id -> id != null && id > 0).distinct().collect(Collectors.toList());
    for (Long menuId : menuIds) {
      SysMenu menu = sysMenuService.selectMenuById(menuId);
      if (menu != null && "1".equals(menu.getIsPlatform())) {
        throw new ServiceException("不能将平台管理菜单分配给客户，请从可分配菜单中选择");
      }
    }
    Set<Long> newMenuSet = new HashSet<>(menuIds);
    List<Long> removedDirect = oldMenuIds.stream()
        .filter(id -> id != null && id > 0 && !newMenuSet.contains(id))
        .collect(Collectors.toList());
    List<Long> removedExpanded = sysMenuService.expandMenuIdsWithDescendants(removedDirect);
    List<Long> purgeMenuIds = removedExpanded.stream()
        .filter(id -> id != null && id > 0 && !newMenuSet.contains(id))
        .distinct()
        .collect(Collectors.toList());
    if (!purgeMenuIds.isEmpty()) {
      hcUserPermissionMenuMapper.deleteByTenantIdAndMenuIds(customerId, purgeMenuIds);
      sysPostMenuMapper.deleteByTenantIdAndMenuIds(customerId, purgeMenuIds);
    }
    String username = SecurityUtils.getUserIdStr();
    String createByName = SecurityUtils.getUsernameSafe();
    hcCustomerMenuMapper.deleteByTenantId(customerId);
    if (!menuIds.isEmpty()) {
      List<HcCustomerMenu> list = new ArrayList<>();
      for (Long menuId : menuIds) {
        HcCustomerMenu e = new HcCustomerMenu();
        e.setTenantId(customerId);
        e.setMenuId(menuId);
        e.setStatus("0");
        e.setIsEnabled("1");
        e.setCreateBy(username);
        e.setCreateByName(createByName);
        list.add(e);
      }
      hcCustomerMenuMapper.batchInsert(list);
    }
    // 客户授权保存时同步标记「默认对客户开放」，避免再到菜单管理单独勾选（功能重置、新租户默认授权依赖此标记）
    if (!menuIds.isEmpty()) {
      sysMenuService.markMenusDefaultOpenToCustomer(menuIds);
    }
    return success();
  }

  public static class SaveMenusBody {
    private List<Object> menuIds;
    public List<Object> getMenuIds() { return menuIds; }
    public void setMenuIds(List<Object> menuIds) { this.menuIds = menuIds; }
  }

  /**
   * 耗材功能重置：若 super 组（岗位）和机构管理员不存在则创建；重置耗材客户菜单权限、super 岗位菜单权限、机构管理员菜单权限为系统设置下非平台管理功能。
   */
  @PreAuthorize("@ss.hasPermi('hc:system:customerMenuManage:edit')")
  @PutMapping("/resetMaterial/{customerId}")
  public AjaxResult resetMaterial(@PathVariable String customerId) {
    sbCustomerService.resetMaterialFunctions(customerId);
    return success();
  }

  /**
   * 开户初始化：生成/补齐机构管理员 aspt_01（冲突则 aspt_02…）及默认菜单，返回账号与初始密码便于登录。
   */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @Log(title = "机构开户初始化", businessType = BusinessType.UPDATE)
  @PostMapping("/initAdmin/{customerId}")
  public AjaxResult initAdmin(@PathVariable String customerId) {
    return success(sbCustomerService.initTenantAdminAccount(customerId));
  }

  /**
   * 平台级：清空全部租户与业务数据，保留菜单/字典/参数/角色菜单定义等；仅保留 user_name=admin。
   * 请求体 confirmToken 须为 {@link ITenantDataPurgeService#FULL_RESET_CONFIRM_TOKEN} 的常量值。
   */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:initDb')")
  @PostMapping("/initFullDatabase")
  public AjaxResult initFullDatabase(@RequestBody FullDbInitBody body) {
    if (body == null || StringUtils.isEmpty(body.getConfirmToken())) {
      return error("缺少确认口令");
    }
    tenantDataPurgeService.purgeAllDataKeepPlatform(body.getConfirmToken());
    return success("已执行全库初始化（租户数据已清空，请重新登录验证）");
  }

  /**
   * 按租户物理删除耗材侧数据（含该租户 sys_user）；不删除 sb_customer 行。
   */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:purgeHc')")
  @PostMapping("/{customerId}/purgeConsumablesData")
  public AjaxResult purgeConsumablesData(@PathVariable String customerId, @RequestBody(required = false) PurgeConfirmBody body) {
    if (body == null || !"PURGE_HC".equals(body.getConfirm())) {
      return error("请在请求体中传入 {\"confirm\":\"PURGE_HC\"} 以确认清理耗材数据");
    }
    int n = tenantDataPurgeService.purgeConsumablesDataForTenant(customerId);
    return success("已清理耗材数据，影响行数约 " + n);
  }

  /** 提交金额小数位变更（待审；允许后续自审） */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @Log(title = "客户金额小数位", businessType = BusinessType.UPDATE)
  @PostMapping("/{customerId}/moneyScale/submit")
  public AjaxResult submitMoneyScale(@PathVariable String customerId, @RequestBody MoneyScaleBody body) {
    if (body == null) {
      return error("参数不能为空");
    }
    String auditId = sbCustomerService.submitMoneyScaleAudit(customerId, body.getPriceDecimalPlaces(),
        body.getAmountDecimalPlaces(), body.getMoneyRoundMode(), body.getApplyRemark());
    return success(auditId);
  }

  /** 金额小数位审核通过（允许自审） */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @Log(title = "客户金额小数位审核", businessType = BusinessType.UPDATE)
  @PutMapping("/moneyScale/approve/{auditId}")
  public AjaxResult approveMoneyScale(@PathVariable String auditId, @RequestBody(required = false) MoneyScaleAuditBody body) {
    return toAjax(sbCustomerService.approveMoneyScaleAudit(auditId, body != null ? body.getAuditRemark() : null));
  }

  /** 金额小数位审核驳回（允许自审） */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @Log(title = "客户金额小数位驳回", businessType = BusinessType.UPDATE)
  @PutMapping("/moneyScale/reject/{auditId}")
  public AjaxResult rejectMoneyScale(@PathVariable String auditId, @RequestBody MoneyScaleAuditBody body) {
    if (body == null || StringUtils.isEmpty(body.getAuditRemark())) {
      return error("驳回原因不能为空");
    }
    return toAjax(sbCustomerService.rejectMoneyScaleAudit(auditId, body.getAuditRemark()));
  }

  /** 金额小数位变更记录 */
  @PreAuthorize("@ss.hasPermi('hc:system:customer:query')")
  @GetMapping("/{customerId}/moneyScale/audits")
  public AjaxResult moneyScaleAudits(@PathVariable String customerId) {
    return success(sbCustomerService.selectMoneyScaleAuditList(customerId));
  }

  public static class MoneyScaleBody {
    private Integer priceDecimalPlaces;
    private Integer amountDecimalPlaces;
    private String moneyRoundMode;
    private String applyRemark;
    public Integer getPriceDecimalPlaces() { return priceDecimalPlaces; }
    public void setPriceDecimalPlaces(Integer priceDecimalPlaces) { this.priceDecimalPlaces = priceDecimalPlaces; }
    public Integer getAmountDecimalPlaces() { return amountDecimalPlaces; }
    public void setAmountDecimalPlaces(Integer amountDecimalPlaces) { this.amountDecimalPlaces = amountDecimalPlaces; }
    public String getMoneyRoundMode() { return moneyRoundMode; }
    public void setMoneyRoundMode(String moneyRoundMode) { this.moneyRoundMode = moneyRoundMode; }
    public String getApplyRemark() { return applyRemark; }
    public void setApplyRemark(String applyRemark) { this.applyRemark = applyRemark; }
  }

  public static class MoneyScaleAuditBody {
    private String auditRemark;
    public String getAuditRemark() { return auditRemark; }
    public void setAuditRemark(String auditRemark) { this.auditRemark = auditRemark; }
  }

  public static class FullDbInitBody {
    private String confirmToken;
    public String getConfirmToken() { return confirmToken; }
    public void setConfirmToken(String confirmToken) { this.confirmToken = confirmToken; }
  }

  public static class PurgeConfirmBody {
    private String confirm;
    public String getConfirm() { return confirm; }
    public void setConfirm(String confirm) { this.confirm = confirm; }
  }

  public static class ChangeHcStatusBody {
    private String customerId;
    private String status;
    private String statusChangeReason;
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusChangeReason() { return statusChangeReason; }
    public void setStatusChangeReason(String statusChangeReason) { this.statusChangeReason = statusChangeReason; }
  }
}
