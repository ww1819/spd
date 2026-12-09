package com.spd.system.service;

import java.util.List;

import com.spd.system.domain.SbCustomer;
import com.spd.system.domain.SbCustomerPeriodLog;
import com.spd.system.domain.SbCustomerStatusLog;
import com.spd.system.domain.hc.HcCustomerPeriodLog;
import com.spd.system.domain.hc.HcCustomerStatusLog;

/**
 * 设备系统客户（SaaS租户） 服务接口
 */
public interface ISbCustomerService {

  List<SbCustomer> selectSbCustomerList(SbCustomer customer);

  SbCustomer selectSbCustomerById(String customerId);

  /** 根据客户编码查询（用于登录等） */
  SbCustomer selectSbCustomerByCode(String customerCode);

  /** 按 tenant_key（TenantEnum.name）查询 */
  SbCustomer selectSbCustomerByTenantKey(String tenantKey);

  boolean checkSbCustomerCodeUnique(SbCustomer customer);

  /**
   * 新增机构并自动创建管理员。返回 customerId、adminUserName、initPassword 等，供前端提示登录信息。
   */
  java.util.Map<String, Object> insertSbCustomer(SbCustomer customer);

  int updateSbCustomer(SbCustomer customer);

  int deleteSbCustomerById(String customerId);

  /**
   * 客户启停用（设备侧，必须填写原因，会写入 sb 启停用记录与时间段）
   */
  int changeStatus(String customerId, String status, String statusChangeReason);

  List<SbCustomerStatusLog> selectStatusLogList(String customerId);

  List<SbCustomerPeriodLog> selectPeriodLogList(String customerId);

  /**
   * 耗材侧客户启停用（更新 hc_status，写入 hc_customer_status_log、hc_customer_period_log）
   */
  int changeHcStatus(String customerId, String status, String statusChangeReason);

  List<HcCustomerStatusLog> selectHcStatusLogList(String tenantId);

  List<HcCustomerPeriodLog> selectHcPeriodLogList(String tenantId);

  /**
   * 到达计划停用时间时自动将客户设为已停用，并生成启停用记录与启停用时间段记录，停用原因为「已到达计划停用时间」。
   * 若客户已停用或未到计划停用时间则不做任何操作。通常在登录校验发现已到期时调用。
   */
  void autoDisableByPlannedTime(String customerId);

  /**
   * 耗材功能重置：若 super 组（岗位）和机构管理员（aspt_NN）不存在则创建；重置耗材客户菜单权限、super 岗位菜单权限、机构管理员菜单权限为系统设置下非平台管理功能。
   */
  void resetMaterialFunctions(String customerId);

  /**
   * 机构授权保存后副作用：以当前 hc_customer_menu 为真源，清理该租户岗位/用户越权菜单，
   * 并将机构管理员（aspt_NN）与 super 岗位菜单同步为本次授权结果（侧栏 getRouters 读 sys_user_menu）。
   */
  void applyCustomerMenuAuthSideEffects(String customerId, List<Long> menuIds);

  /**
   * 开户初始化：为机构补齐管理员账号（aspt_01，已占用则 aspt_02…）、super 岗位与默认菜单。
   * 返回 userName、created、initPassword（仅新建时有值）。
   */
  java.util.Map<String, Object> initTenantAdminAccount(String customerId);

  /**
   * 提交金额小数位变更申请（待审；同一客户仅允许一条待审）。
   */
  String submitMoneyScaleAudit(String customerId, Integer priceDecimalPlaces, Integer amountDecimalPlaces,
      String moneyRoundMode, String applyRemark);

  /** 审核通过（允许自审）；写回客户已生效字段。 */
  int approveMoneyScaleAudit(String auditId, String auditRemark);

  /** 审核驳回（允许自审）。 */
  int rejectMoneyScaleAudit(String auditId, String auditRemark);

  List<com.spd.system.domain.SbCustomerMoneyScaleAudit> selectMoneyScaleAuditList(String customerId);
}
