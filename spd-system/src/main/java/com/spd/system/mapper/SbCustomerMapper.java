package com.spd.system.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.spd.system.domain.SbCustomer;

/**
 * 设备系统客户表 sb_customer 数据层
 */
public interface SbCustomerMapper {

  List<SbCustomer> selectSbCustomerList(SbCustomer customer);

  /** 菜单批量赋权：在库耗材租户，支持名称/编码/租户ID模糊搜索 */
  List<SbCustomer> selectActiveHcCustomersForMenuGrant(@Param("keyword") String keyword);

  SbCustomer selectSbCustomerById(String customerId);

  SbCustomer selectSbCustomerByCode(String customerCode);

  /** 按 tenant_key（枚举 name）查询，用于唯一性校验 */
  SbCustomer selectSbCustomerByTenantKey(String tenantKey);

  SbCustomer checkSbCustomerCodeUnique(String customerCode);

  int insertSbCustomer(SbCustomer customer);

  int updateSbCustomer(SbCustomer customer);

  /** 审核通过后写回已生效的单价/金额小数位 */
  int updateEffectiveMoneyScale(@Param("customerId") String customerId,
      @Param("priceDecimalPlaces") Integer priceDecimalPlaces,
      @Param("amountDecimalPlaces") Integer amountDecimalPlaces,
      @Param("moneyRoundMode") String moneyRoundMode,
      @Param("updateBy") String updateBy);

  /**
   * 逻辑删除（置删除者、删除时间）
   */
  int deleteSbCustomerById(@Param("customerId") String customerId, @Param("deleteBy") String deleteBy);

  /**
   * 租户是否已有业务/基础档案数据（不含开户产生的管理员、菜单授权）。&gt;0 则不可删机构。
   */
  int countTenantBusinessUsage(@Param("tenantId") String tenantId);
}
