package com.spd.warehouse.mapper;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.spd.common.core.page.TotalInfo;
import com.spd.warehouse.domain.StkIoBill;
import com.spd.warehouse.domain.StkIoBillEntry;
import com.spd.warehouse.domain.vo.StkOutBillExportFlatRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

/**
 * 出入库Mapper接口
 *
 * @author spd
 * @date 2023-12-17
 */
@Mapper
@Repository
public interface StkIoBillMapper
{
    /**
     * 查询出入库
     *
     * @param id 出入库主键
     * @return 出入库
     */
    public StkIoBill selectStkIoBillById(Long id);

    /**
     * 查询出入库列表
     *
     * @param stkIoBill 出入库
     * @return 出入库集合
     */
    public List<StkIoBill> selectStkIoBillList(StkIoBill stkIoBill);

    /**
     * 出库单按单导出：扁平行（bill_type=201）
     * @param billIds 非空时仅导出这些主键；空时按 q 条件筛选
     */
    List<StkOutBillExportFlatRow> selectOutBillGroupedExportRows(@Param("q") StkIoBill q, @Param("billIds") List<Long> billIds);

    /**
     * 查询出入库列表总金额（与列表同条件，不分页）
     *
     * @param stkIoBill 出入库
     * @return 总金额
     */
    BigDecimal selectStkIoBillTotal(StkIoBill stkIoBill);

    /**
     * 按科室汇总当月出退库金额与数量（bill_type 201/401，已审核；大屏科室排名等）
     *
     * @return 列表项：departmentId, departmentName, outboundAmount, outboundQuantity
     */
    List<Map<String, Object>> selectOutboundSummaryByDepartment(@Param("yearMonth") String yearMonth);

    /**
     * 新增出入库
     *
     * @param stkIoBill 出入库
     * @return 结果
     */
    public int insertStkIoBill(StkIoBill stkIoBill);

    /**
     * 修改出入库
     *
     * @param stkIoBill 出入库
     * @return 结果
     */
    public int updateStkIoBill(StkIoBill stkIoBill);

//    /**
//     * 删除出入库
//     *
//     * @param id 出入库主键
//     * @return 结果
//     */
//    public int deleteStkIoBillById(Long id);
//
//    /**
//     * 批量删除出入库
//     *
//     * @param ids 需要删除的数据主键集合
//     * @return 结果
//     */
//    public int deleteStkIoBillByIds(Long[] ids);

    /**
     * 批量逻辑删除出入库明细（设置 del_flag=1, delete_by, delete_time）
     *
     * @param parenIds 主表ID集合
     * @param deleteBy 删除者
     * @param deleteTime 删除时间
     * @return 结果
     */
    public int deleteStkIoBillEntryByParenIds(@Param("parenIds") Long[] parenIds, @Param("deleteBy") String deleteBy, @Param("deleteTime") java.util.Date deleteTime);

    /**
     * 批量新增出入库明细
     *
     * @param stkIoBillEntryList 出入库明细列表
     * @return 结果
     */
    public int batchStkIoBillEntry(List<StkIoBillEntry> stkIoBillEntryList);


    /**
     * 通过出入库主键逻辑删除出入库明细信息（设置 del_flag=1, delete_by, delete_time）
     *
     * @param parenId 出入库ID
     * @param deleteBy 删除者
     * @param deleteTime 删除时间
     * @return 结果
     */
    public int deleteStkIoBillEntryByParenId(@Param("parenId") Long parenId, @Param("deleteBy") String deleteBy, @Param("deleteTime") java.util.Date deleteTime);

    /**
     * 查询主表下未删除的明细ID
     */
    List<Long> selectActiveStkIoBillEntryIdsByParenId(@Param("parenId") Long parenId);

    /**
     * 查询主表下未删除的明细
     */
    List<StkIoBillEntry> selectActiveStkIoBillEntriesByParenId(@Param("parenId") Long parenId);

    /**
     * 按明细ID更新（仅未删除行）
     */
    int updateStkIoBillEntryById(StkIoBillEntry stkIoBillEntry);

    /**
     * 查询出入库表当天最大的单号
     * @param date 当天日期
     * @return
     */
    String selectMaxBillNo(String date);

    String selectOutMaxBillNo(@Param("date") String date);

    /** 出库单（CK+日期）当日最大流水号，不按 bill_type 过滤，避免漏计已占号单据 */
    Long selectOutMaxCkSerial(@Param("date") String date);

    /** 入库单（RK+日期）当日最大流水号，不按 bill_type 过滤，避免漏计已占号单据 */
    Long selectRkMaxSerial(@Param("date") String date);

    Long selectTkMaxSerial(@Param("date") String date);

    Long selectThMaxSerial(@Param("date") String date);

    Long selectJsMaxSerial(@Param("prefix") String prefix, @Param("date") String date);

    StkIoBillEntry selectStkIoBillEntryById(@Param("id") Long id);

    int occupySettlementSource(@Param("sourceEntryId") Long sourceEntryId,
        @Param("settleBillId") Long settleBillId, @Param("settleBillNo") String settleBillNo);

    int releaseSettlementOccupyByBillId(@Param("settleBillId") Long settleBillId);

    int markSettlementOccupiedAsSettled(@Param("settleBillId") Long settleBillId);

    int casAuditSettlementBill(@Param("id") Long id, @Param("auditBy") String auditBy,
        @Param("auditByName") String auditByName);

    /**
     * 逻辑删除
     * @param stkIoBillEntry
     * @return
     */
    int updatestkIobillEntry(StkIoBillEntry stkIoBillEntry);

    /** 入库审核：反写仓库库存主键，kc_no 同步为兼容镜像 */
    int updateStkIoBillEntryInboundWhRef(@Param("id") Long id, @Param("stkInventoryId") Long stkInventoryId);

    /** 出库审核：反写来源仓库存 + 科室库存主键；kc_no 与 dep_inventory_id 同步（兼容旧接口） */
    int updateStkIoBillEntryOutboundAuditRefs(@Param("id") Long id, @Param("stkInventoryId") Long stkInventoryId, @Param("depInventoryId") Long depInventoryId);

    /** 收货确认等：仅补写科室库存主键 */
    int updateStkIoBillEntryDepInventoryRef(@Param("id") Long id, @Param("depInventoryId") Long depInventoryId);

    /**
     * 入库单（bill_type=101）：将主单下未删除明细的 suppler_id 统一为主表供应商（与主表一致）
     */
    int updateInboundEntrySupplerByParenId(@Param("parenId") Long parenId, @Param("supplerId") String supplerId,
        @Param("updateBy") String updateBy);

    /**
     * 查询出入库明细表耗材是否存在
     * @param id 耗材ID
     * @return
     */
    int selectStkIobillEntryMaterialIsExist(Long id);

    /**
     * 查询出入库表退货当天最大的单号
     * @param date 当天日期
     * @return
     */
    String selectTHMaxBillNo(@Param("date") String date);

    /**
     * 查询出入库表退库当天最大的单号
     * @param date 当天日期
     * @return
     */
    String selectTKMaxBillNo(@Param("date") String date);

    /**
     * 查询出入库表结算当天最大的单号
     * @param date 当天日期
     * @return
     */
    String selectJSMaxBillNo(@Param("date") String date);

    /**
     * 查询入退货列表
     * @param stkIoBill
     * @return
     */
    List<Map<String, Object>> selectRTHStkIoBillList(StkIoBill stkIoBill);

    /**
     * 查询入退货列表合计
     * @param stkIoBill
     * @return
     */
    TotalInfo selectRTHStkIoBillListTotal(StkIoBill stkIoBill);

    /**
     * 查询出退库列表
     * @param stkIoBill
     * @return
     */
    List<Map<String, Object>> selectCTKStkIoBillList(StkIoBill stkIoBill);
    /**
     * 查询入退货汇总列表
     * @param stkIoBill
     * @return
     */
    List<Map<String, Object>> selectRTHStkIoBillSummaryList(StkIoBill stkIoBill);

    /**
     * 查询出退库汇总列表
     * @param stkIoBill
     * @return
     */
    List<Map<String, Object>> selectCTKStkIoBillListSummary(StkIoBill stkIoBill);

    /**
     * 出退库汇总原始明细行（未按仓库+编码+单价分组）
     */
    List<Map<String, Object>> selectCTKStkIoBillListSummaryRaw(StkIoBill stkIoBill);

    /**
     * 查询出退库列表合计
     * @param stkIoBill
     * @return
     */
    TotalInfo selectCTKStkIoBillListTotal(StkIoBill stkIoBill);

    /**
     * 查询出退库汇总列表合计
     * @param stkIoBill
     * @return
     */
    TotalInfo selectCTKStkIoBillListSummaryTotal(StkIoBill stkIoBill);

    /**
     * 查询历史库存
     * @param previousDateString
     * @return
     */
    List<Map<String, Object>> selectHistoryInventory(String previousDateString);

    /**
     * 查询进销存明细列表
     * @param stkIoBill
     * @return
     */
    List<Map<String, Object>> selectListPurInventory(StkIoBill stkIoBill);
    /**
     * 查询进销存明细合计
     * @param stkIoBill
     * @return
     */
    TotalInfo selectListPurInventoryTotal(StkIoBill stkIoBill);

    /**
     * 查询月结初始化列表
     * @return
     */
    List<Map<String, Object>> selectMonthInitDataList(@Param("beginDate") String beginDate, @Param("endDate") String endDate,
                                                      @Param("toStatDate") String toStatDate, @Param("toEndDate") String toEndDate,
                                                      @Param("warehouseId") Long warehouseId);

    /**
     * 月结处理
     * @param beginDate
     * @param endDate
     * @return
     */
    List<StkIoBill> getMonthHandleDataList(@Param("beginDate") String beginDate,@Param("endDate") String endDate);

    /**
     * 查询结算明细：根据供应商、日期范围、仓库结算类型查询出库明细
     * @param stkIoBill 查询条件
     * @return 结算明细列表
     */
    List<StkIoBillEntry> selectSettlementDetails(StkIoBill stkIoBill);

    /**
     * 查询领用明细列表
     * @param stkIoBill 查询条件
     * @return 领用明细列表
     */
    List<Map<String, Object>> selectConsumeDetailList(StkIoBill stkIoBill);

    /**
     * 领用明细：当前筛选下数量、金额合计
     */
    TotalInfo selectConsumeDetailListTotal(StkIoBill stkIoBill);

    /**
     * 查询领用汇总列表（按耗材汇总）
     * @param stkIoBill 查询条件
     * @return 领用汇总列表
     */
    List<Map<String, Object>> selectConsumeSummaryList(StkIoBill stkIoBill);

    /**
     * 领用汇总：当前筛选下数量、金额合计
     */
    TotalInfo selectConsumeSummaryListTotal(StkIoBill stkIoBill);

    /**
     * 查询领用排名列表（按金额降序）
     * @param stkIoBill 查询条件
     * @return 领用排名列表
     */
    List<Map<String, Object>> selectConsumeRankingList(StkIoBill stkIoBill);

    /**
     * 领用排名：当前筛选下数量、金额合计
     */
    TotalInfo selectConsumeRankingListTotal(StkIoBill stkIoBill);

    /**
     * 科室领用—出退库汇总（按科室+仓库+耗材等维度汇总，201/401 净出库）
     */
    List<Map<String, Object>> selectConsumeOutReturnSummaryList(StkIoBill stkIoBill);

    /**
     * 科室领用—出退库汇总：当前筛选下净数量、净金额合计
     */
    TotalInfo selectConsumeOutReturnSummaryListTotal(StkIoBill stkIoBill);

    /**
     * 查询仓库进销存
     * @param stkIoBill
     * @return
     */
    List<Map<String, Object>> selectWarehousePsiReport(StkIoBill stkIoBill);

    /**
     * 进销存汇总（按产品档案）
     */
    List<Map<String, Object>> selectWarehousePsiReportByMaterial(StkIoBill stkIoBill);

    /**
     * 进销存产品汇总：全量筛选合计
     */
    Map<String, Object> selectWarehousePsiReportByMaterialTotal(StkIoBill stkIoBill);

    /**
     * 采购汇总报表（按供应商）
     */
    List<Map<String, Object>> selectPurchaseSummaryBySupplier(StkIoBill stkIoBill);

    /**
     * 采购购入报表（按分类）：供应商 + 库房分类汇总数量/金额
     */
    List<Map<String, Object>> selectPurchaseInboundByCategory(StkIoBill stkIoBill);

    /**
     * 采购购入报表（按分类）全量合计
     */
    Map<String, Object> selectPurchaseInboundByCategoryTotal(StkIoBill stkIoBill);

    /**
     * 采购购入报表（按供应商）
     */
    List<Map<String, Object>> selectPurchaseInboundBySupplier(StkIoBill stkIoBill);

    /**
     * 采购购入报表（按供应商）全量合计
     */
    Map<String, Object> selectPurchaseInboundBySupplierTotal(StkIoBill stkIoBill);

    /**
     * 科室领用报表：科室 + 库房分类汇总数量/金额
     */
    List<Map<String, Object>> selectDeptConsumeByCategory(StkIoBill stkIoBill);

    /**
     * 科室领用报表全量合计
     */
    Map<String, Object> selectDeptConsumeByCategoryTotal(StkIoBill stkIoBill);

    /**
     * 科室领用汇总报表：按科室汇总领用/退库/净领用
     */
    List<Map<String, Object>> selectDeptConsumeSummary(StkIoBill stkIoBill);

    /**
     * 科室领用汇总报表全量合计
     */
    Map<String, Object> selectDeptConsumeSummaryTotal(StkIoBill stkIoBill);

    /** 全院入库统计-采购明细 */
    List<Map<String, Object>> selectHospitalInboundDetail(StkIoBill stkIoBill);

    /** 全院入库统计-采购明细合计 */
    Map<String, Object> selectHospitalInboundDetailTotal(StkIoBill stkIoBill);

    /** 全院入库统计-按产品汇总 */
    List<Map<String, Object>> selectHospitalInboundByMaterial(StkIoBill stkIoBill);

    /** 全院入库统计-按产品汇总合计 */
    Map<String, Object> selectHospitalInboundByMaterialTotal(StkIoBill stkIoBill);

    /** 全院入库统计-产品采购排名 */
    List<Map<String, Object>> selectHospitalProductPurchaseRank(StkIoBill stkIoBill);

    /** 全院入库统计-产品采购排名合计 */
    Map<String, Object> selectHospitalProductPurchaseRankTotal(StkIoBill stkIoBill);

    List<Map<String, Object>> selectHospitalOutboundByDept(StkIoBill stkIoBill);
    Map<String, Object> selectHospitalOutboundByDeptTotal(StkIoBill stkIoBill);
    List<Map<String, Object>> selectHospitalOutboundByFinance(StkIoBill stkIoBill);
    Map<String, Object> selectHospitalOutboundByFinanceTotal(StkIoBill stkIoBill);
    List<Map<String, Object>> selectHospitalOutboundByWarehouseCategory(StkIoBill stkIoBill);
    Map<String, Object> selectHospitalOutboundByWarehouseCategoryTotal(StkIoBill stkIoBill);
    List<Map<String, Object>> selectHospitalOutboundDetail(StkIoBill stkIoBill);
    Map<String, Object> selectHospitalOutboundDetailTotal(StkIoBill stkIoBill);
    List<Map<String, Object>> selectHospitalDeptConsumeRank(StkIoBill stkIoBill);
    Map<String, Object> selectHospitalDeptConsumeRankTotal(StkIoBill stkIoBill);

    /** 科室年度领用（按月金额） */
    List<Map<String, Object>> selectDeptAnnualConsume(StkIoBill stkIoBill);

    /** 科室年度领用合计 */
    Map<String, Object> selectDeptAnnualConsumeTotal(StkIoBill stkIoBill);

    /**
     * 耗材使用排名（出/退库净出库按耗材汇总）
     */
    List<com.spd.warehouse.domain.StkMaterialUsageRankVo> selectMaterialUsageRank(StkIoBill stkIoBill);

    /**
     * 查询产品档案入库供应商列表（仅已审核入库单 bill_type=101）
     */
    List<Map<String, Object>> selectMaterialInboundSuppliers(@Param("materialId") Long materialId);

    /**
     * 查询产品档案入库记录（仅已审核入库单 bill_type=101）
     */
    List<Map<String, Object>> selectMaterialInboundRecords(@Param("materialId") Long materialId,
                                                           @Param("supplierId") Long supplierId,
                                                           @Param("warehouseId") Long warehouseId,
                                                           @Param("auditBeginTime") String auditBeginTime,
                                                           @Param("auditEndTime") String auditEndTime,
                                                           @Param("orderMode") String orderMode);

    /**
     * 财务结算汇总：按材料/试剂 + 供货单位聚合批发金额（出退库 201/401，单价×数量）
     */
    List<Map<String, Object>> selectFinanceSettlementSupplierSummary(StkIoBill stkIoBill);

    /**
     * 财务结算汇总表二：按科室聚合出退库金额；产品档案 storeroom_id 12 普通耗材、11 高值耗材、13 试剂（出退库 201/401）
     */
    List<Map<String, Object>> selectFinanceDeptConsumablePickupSummary(StkIoBill stkIoBill);

    /**
     * 财务结算汇总表三：按科室聚合出退库金额；计费/不计费按产品档案 is_billing 拆分（出退库 201/401）
     */
    List<Map<String, Object>> selectFinanceDeptMonthlyConsumptionSummary(StkIoBill stkIoBill);

    /**
     * 卫材入库汇总（耗材出退库 bill_type 201/401）：按 日期+供应商+材料类别 聚合金额；出库为正、退库为负
     */
    List<Map<String, Object>> selectMedicalInboundSummary(StkIoBill stkIoBill);

    /**
     * 卫材入库汇总聚合行数（与 {@link #selectMedicalInboundSummary} 分组口径一致）
     */
    long countMedicalInboundSummary(StkIoBill stkIoBill);

    /**
     * 卫材入库汇总：在相同筛选与分组口径下，对聚合后各行的金额求和（含退库负值）
     */
    BigDecimal sumMedicalInboundSummaryAmount(StkIoBill stkIoBill);

    /**
     * 卫材出库汇总（耗材出退库 bill_type 201/401）：按 日期+科室+材料类别+单位+是否高值 聚合金额；出库为正、退库为负
     */
    List<Map<String, Object>> selectMedicalOutboundSummary(StkIoBill stkIoBill);

    /**
     * 卫材出库汇总聚合行数（与 {@link #selectMedicalOutboundSummary} 分组口径一致）
     */
    long countMedicalOutboundSummary(StkIoBill stkIoBill);

    /**
     * 卫材出库汇总：在相同筛选与分组口径下，对聚合后各行的金额求和（含退库负值）
     */
    BigDecimal sumMedicalOutboundSummaryAmount(StkIoBill stkIoBill);

    /**
     * 按配送单引用行汇总已制入库单明细数量（不含逻辑删除；可排除指定主表用于修改单自检）
     */
    BigDecimal sumInboundQtyByDeliveryLine(@Param("tenantId") String tenantId,
        @Param("deliveryNo") String deliveryNo,
        @Param("lineSign") String lineSign,
        @Param("excludeBillId") Long excludeBillId);

    /**
     * 科室消息提醒：已审核出库(bill_type=201,bill_status=2)、收货未确认，与收货确认列表口径一致，最多 500 条
     */
    List<StkIoBill> selectDepartmentUnreceivedReceiptReminderList(StkIoBill stkIoBill);

    Long countDepartmentUnreceivedReceiptReminder(StkIoBill stkIoBill);

    /**
     * 首页仓库采购图：单月、多仓库聚合（入退货 + 出退库）
     */
    List<Map<String, Object>> selectHomeWarehousePurchaseMonthAgg(@Param("beginDate") Date beginDate,
        @Param("endDate") Date endDate,
        @Param("warehouseIds") List<Long> warehouseIds);

    /**
     * 首页科室使用图：按「审核月」聚合全年出退库数量/金额（租户级，不含 stkIoBillDepartmentScopeFilter）
     */
    List<Map<String, Object>> selectHomeDepartmentReceiveYearMonthAgg(@Param("beginDate") Date beginDate,
        @Param("endDate") Date endDate);

    /**
     * 数据可视化大屏：按供应商汇总已审核入退货（送货入库）数量与金额，取前 10
     */
    List<Map<String, Object>> selectBiScreenInboundSupplierTop10(@Param("yearMonth") String yearMonth);

    /**
     * 数据可视化大屏：指定月入退货按日汇总金额（高值/低值耗材）
     */
    List<Map<String, Object>> selectBiScreenInboundDailyHighLowValue(@Param("yearMonth") String yearMonth);

    /** 数据可视化大屏：指定月出退库按耗材汇总金额 TOP20 */
    List<Map<String, Object>> selectBiScreenOutboundMaterialMonthTop(@Param("yearMonth") String yearMonth);

    /** 数据可视化大屏：指定月入退货按财务分类汇总入库金额（降序） */
    List<Map<String, Object>> selectBiScreenInboundFinanceCategoryMonth(@Param("yearMonth") String yearMonth);

    /** 首页/大屏：指定月出退库按财务分类汇总出库金额（降序） */
    List<Map<String, Object>> selectBiScreenOutboundFinanceCategoryMonth(@Param("yearMonth") String yearMonth);

    /** 首页：指定月出退库按库房分类汇总出库金额（降序） */
    List<Map<String, Object>> selectBiScreenOutboundWarehouseCategoryMonth(@Param("yearMonth") String yearMonth);

    /**
     * 数据可视化大屏：出库/入库单据笔数。
     * statDay 有值时按该日统计；否则按 yearMonth 整月统计。
     */
    Map<String, Object> selectBiScreenTodayInboundOutboundBillCount(@Param("yearMonth") String yearMonth,
                                                                   @Param("statDay") String statDay);

    /** 数据可视化大屏：指定年已审核入退货按自然月汇总（入库 101 / 退货 301） */
    List<Map<String, Object>> selectBiScreenYearInboundReturnByMonth(@Param("statYear") Integer statYear);

    int clearWhApplyEntryIdOnDraftOutbillsByWhApplyId(@Param("whApplyId") String whApplyId,
        @Param("updateBy") String updateBy);

    int clearWhWarehouseApplyOnDraftOutbillsByWhApplyId(@Param("whApplyId") String whApplyId,
        @Param("updateBy") String updateBy);

    int clearDepPurApplyEntryIdOnDraftOutbillsByDepPurApplyId(@Param("depPurApplyId") Long depPurApplyId,
        @Param("updateBy") String updateBy);

    int clearDepPurchaseApplyOnDraftOutbillsByDepPurApplyId(@Param("depPurApplyId") Long depPurApplyId,
        @Param("updateBy") String updateBy);

    /** 高值核销确认结算单：按前缀取最大单号 */
    String selectMaxSettlementBillNo(@Param("prefix") String prefix, @Param("billType") Integer billType);

    int updateEntryHisPrepare(@Param("id") Long id, @Param("hisMemo") String hisMemo,
        @Param("hisSpdDetailId") String hisSpdDetailId, @Param("hisDrugId") String hisDrugId,
        @Param("hisDrugSpecPackingId") String hisDrugSpecPackingId, @Param("hisPushStatus") String hisPushStatus);

    int updateEntryHisPushStatus(@Param("id") Long id, @Param("hisPushStatus") String hisPushStatus,
        @Param("hisPushMsg") String hisPushMsg);

    int updateEntryHisPushResult(@Param("id") Long id, @Param("hisPharmacyStockId") String hisPharmacyStockId,
        @Param("hisStorageStockId") String hisStorageStockId, @Param("hisStockQueryId") String hisStockQueryId,
        @Param("hisPushStatus") String hisPushStatus, @Param("hisPushMsg") String hisPushMsg);

    int updateEntryHisStockIds(@Param("id") Long id, @Param("hisPharmacyStockId") String hisPharmacyStockId,
        @Param("hisStorageStockId") String hisStorageStockId, @Param("hisStockQueryId") String hisStockQueryId);

    int updateBillHisPushStatus(@Param("id") Long id, @Param("hisPushStatus") String hisPushStatus,
        @Param("hisPushMsg") String hisPushMsg, @Param("hisTraceId") String hisTraceId,
        @Param("hisPushTime") java.util.Date hisPushTime);

    int updateStkIoBillPrintRecord(StkIoBill stkIoBill);

    int updateDepInventoryHisStock(@Param("id") Long id, @Param("hisPharmacyStockId") String hisPharmacyStockId,
        @Param("hisStorageStockId") String hisStorageStockId, @Param("hisStockQueryId") String hisStockQueryId);

    /** 按明细主键读取 HIS 库存三字段（退库回填用） */
    StkIoBillEntry selectEntryHisStockById(@Param("id") Long id);

    /** 按科室库存主键查找已出库明细的 HIS 库存三字段（退库回填用） */
    StkIoBillEntry selectOutboundEntryHisStockByDepInventoryId(@Param("depInventoryId") Long depInventoryId);
}
