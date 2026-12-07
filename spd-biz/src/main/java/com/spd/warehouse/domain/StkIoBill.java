package com.spd.warehouse.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.spd.common.core.domain.entity.SysUser;
import com.spd.foundation.domain.*;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.spd.common.annotation.Excel;
import com.spd.common.core.domain.BaseEntity;

/**
 * 出入库对象 stk_io_bill
 *
 * @author spd
 * @date 2023-12-17
 */
public class StkIoBill extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 出入库单号 */
    @Excel(name = "出入库单号")
    private String billNo;

    /** 引用单号 */
    @Excel(name = "引用单号")
    private String refBillNo;

    /** 供应商ID */
    @Excel(name = "供应商ID")
    private Long supplerId;

    /** 出入库日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "出入库日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date billDate;

    /** 仓库ID */
    @Excel(name = "仓库ID")
    private Long warehouseId;

    /** 查询参数：仓库多选 */
    private Long[] warehouseIds;

    /** 科室ID */
    @Excel(name = "科室ID")
    private Long departmentId;

    /** 单据状态 */
    @Excel(name = "单据状态")
    private Integer billStatus;

    /** 操作人 */
    @Excel(name = "操作人")
    private Long userId;

    /** 出入库类型 */
    @Excel(name = "出入库类型")
    private Integer billType;

    @Excel(name = "产品档案ID")
    private String materialId;

    /** 产品名称/编码/拼音简码 模糊查询（出退库查询） */
    private String materialNameLike;
    /** 规格 模糊查询（出退库查询） */
    private String materialSpeciLike;
    /** 型号 模糊查询（出退库查询） */
    private String materialModelLike;

    /** 查询：产品档案是否集采（fd_material.is_procure：1是 2否，财务结算汇总等） */
    private String materialIsProcure;

    @Excel(name = "库房分类ID")
    private String warehouseCategoryId;

    /** 删除标识 */
    private Integer delFlag;

    /** 租户ID(同sb_customer.customer_id) */
    private String tenantId;

    /** 删除者 */
    private String deleteBy;
    /** 删除时间 */
    private Date deleteTime;

    /** 保存时后台自动去重过滤条数（不落库） */
    private Integer dedupFilteredCount;

    /** 结算方式（来自仓库：1入库结算 2出库结算 3消耗结算） */
    private String settlementType;

    /** 出入库明细信息 */
    private List<StkIoBillEntry> stkIoBillEntryList;

    /** 保存时可传：单据引用关联（不入库 stk_io_bill，写入 hc_doc_bill_ref） */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<HcDocBillRef> docRefList;

    /** 作为源单被下游引用状态：NONE 未引用 / PARTIAL 部分引用 / FULL 全部引用（列表查询计算，不落库） */
    private String docRefStatus;

    /** HIS 推送状态：0未推 1推中 2成功 3失败 */
    private String hisPushStatus;
    private String hisPushMsg;
    private Date hisPushTime;
    /** 2.5.41 inStockStatus */
    private String hisInStockStatus;
    /** 推送快照 storageDeptId */
    private String hisStorageDeptId;
    /** 推送快照 pharmacyDeptId */
    private String hisPharmacyDeptId;
    /** 2.5.41 spdMainId */
    private String hisSpdMainId;
    /** 2.5.41 saveCorrelationFlag */
    private String hisSaveCorrelationFlag;
    /** 2.5.42 isReturnToSupplier */
    private String hisIsReturnToSupplier;
    /** HIS traceId */
    private String hisTraceId;

    /** 供应商对象 */
    private FdSupplier supplier;

    /** 科室对象 */
    private FdDepartment department;

    /** 仓库对象 */
    private FdWarehouse warehouse;

    /** 调入仓库对象（用于调拨单） */
    private FdWarehouse toWarehouse;

    /** 库房分类对象 */
    private FdWarehouseCategory warehouseCategory;


//    /** 耗材对象 */
//    private FdMaterial material;

    /** 操作人对象 */
    private SysUser user;

    /** 审核日期 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "审核日期", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date auditDate;

    /** 配送员 */
    @Excel(name = "配送员")
    private String delPerson;

    /** 联系电话 */
    @Excel(name = "联系电话")
    private String telephone;

    /** 金额 */
    @Excel(name = "金额")
    private BigDecimal totalAmount;

    /** 发票号 */
    @Excel(name = "发票号")
    private String invoiceNumber;

    /** 发票金额 */
    @Excel(name = "发票金额")
    private String invoiceAmount;

    /** 发票时间 */
    @Excel(name = "发票时间")
    private String invoiceTime;

    /** 发票复核状态 0未复核 1已复核 */
    private Integer reviewStatus;

    /** 发票复核人账号 */
    private String reviewBy;

    /** 发票复核人姓名 */
    private String reviewByName;

    /** 发票复核时间 */
    private String reviewDate;

    /** 发票移交状态 0未移交 1已移交 */
    private Integer transferStatus;

    /** 发票移交人账号 */
    private String transferBy;

    /** 发票移交人姓名 */
    private String transferByName;

    /** 发票移交时间 */
    private String transferDate;

    /** 采购员 */
    @Excel(name = "采购员")
    private Long proPerson;

    /** 退货原因 */
    @Excel(name = "退货原因")
    private String returnReason;

    /** 审核人 */
    private SysUser auditPerson;


    /** 审核人姓名 */
    @Excel(name = "审核人")
    private String auditPersonName;

    /** 制单人 */
    private SysUser creater;


    /** 制单人姓名 */
    @Excel(name = "制单人")
    private String createrName;

    /** 更新人姓名 */
    private String updateByUserName;

    /** 更新人昵称 */
    private String updateByNickName;

    /** 是否月结 */
    private Integer isMonthInit;

    /** 收货确认状态（0=未确认，1=已确认） */
    private Integer receiptConfirmStatus;

    /** 最近打印时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date printDate;

    /** 最近打印人（昵称） */
    private String printPerson;

    /** 查询参数：起始日期 */
    private Date beginDate;

    /** 查询参数：截止日期 */
    private Date endDate;

    /** 查询参数：审核日期起（出库日期） */
    private Date auditBeginDate;

    /** 查询参数：审核日期止（出库日期） */
    private Date auditEndDate;

    /** 查询参数：耗材 */
    private String materialName;

    /** 查询参数：仓库 */
    private String warehouseName;

    /** 查询参数：供应商关键字（名称/编码/简码） */
    private String supplierKeyword;
    /** 查询参数：生产厂家关键字（编码/名称/简码） */
    private String factoryKeyword;
    /** 查询参数：生产厂家ID（下拉精确选择） */
    private Long queryFactoryId;
    /** 查询参数：仓库关键字（编码/名称/简拼） */
    private String warehouseKeyword;
    /** 查询参数：科室关键字（编码/名称/简拼） */
    private String departmentKeyword;

    /** 查询参数：是否过滤“上期=0且本期入出=0”的供应商（1=过滤） */
    private Integer excludeZeroNoBiz;
    /** 查询参数：财务分类关键字（编码/名称/简拼） */
    private String financeCategoryKeyword;
    /** 查询参数：库房分类关键字（编码/名称/简拼） */
    private String warehouseCategoryKeyword;
    /** 查询参数：是否高值（1=是 2=否） */
    private String isGz;
    /** 查询参数：是否计费（1=是 0=否，耗材档案 is_billing） */
    private String isBilling;
    /** 查询参数：财务分类多选 */
    private Long[] financeCategoryIds;
    /** 查询参数：库房分类多选 */
    private Long[] warehouseCategoryIds;

    /** 查询参数：批次（batch_no，进销存产品汇总等模糊） */
    private String batchNo;
    /** 查询参数：批号（batch_number）模糊 */
    private String batchNumberKeyword;

    /** 进销存产品汇总：是否展示/按单价拆分（1=是） */
    private String showUnitPrice;
    /** 进销存产品汇总：是否展示/按批次(batch_no)拆分（1=是） */
    private String showBatchNo;
    /** 进销存产品汇总：是否展示/按批号(batch_number)拆分（1=是） */
    private String showBatchNumber;
    /** 进销存产品汇总：是否展示/按效期(end_time)拆分（1=是） */
    private String showExpiry;

    /** 列表排序场景：apply=申请页，audit=审核页 */
    private String sortScene;

    /**
     * 列表日期条件维度：bill=按制单日期(bill_date)，audit=按审核日期(audit_date)；为空时与 audit 相同（兼容旧请求）
     */
    private String dateQueryType;

    /** 出库按单导出：勾选的主键 id，逗号分隔；不传则按其它条件导出全部匹配单据 */
    private String exportBillIds;

    private List<FdMaterial> materialList;

    /**
     * 科室申请单id
     */
    private String dApplyId;

    /** 库房申请单主键 UUID7（出库单由库房申请单生成时携带，不落 stk_io_bill 表，仅用于保存后写关联） */
    private String whWarehouseApplyId;

    /** 库房申请单号（冗余，写关联表） */
    private String whWarehouseApplyBillNo;

    /** 科室申购主表 ID（dep_purchase_apply.id） */
    private Long depPurchaseApplyId;

    /** 科室申购单号（冗余） */
    private String depPurchaseApplyBillNo;

    /** 领用人姓名（引用科室申领/库房申请时展示，来自科室申领审核人） */
    private String recipientName;

    /** 整单作废：0否 1是（引用选择窗「全部作废」） */
    private Integer voidWholeFlag;
    private String voidWholeBy;
    private String voidWholeByName;
    private Date voidWholeTime;
    private String voidWholeReason;

    /** 引用配送单入库：配送侧仓库ID快照（varchar） */
    private String deliveryRefWarehouseId;
    /** 引用配送单入库：配送侧仓库名称 */
    private String deliveryRefWarehouseName;
    /** 引用配送单入库：配送侧供应商ID快照 */
    private String deliveryRefSupplierId;
    /** 引用配送单入库：配送侧供应商名称 */
    private String deliveryRefSupplierName;
    /** 引用配送单入库：配送侧申请科室ID快照 */
    private String deliveryRefDeptId;
    /** 引用配送单入库：配送侧申请科室名称 */
    private String deliveryRefDeptName;

    /**
     * 订单ID
     */
    private String dingdanId;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }
    public void setBillNo(String billNo)
    {
        this.billNo = billNo;
    }

    public String getBillNo()
    {
        return billNo;
    }
    public void setRefBillNo(String refBillNo)
    {
        this.refBillNo = refBillNo;
    }

    public String getRefBillNo()
    {
        return refBillNo;
    }
    public void setSupplerId(Long supplerId)
    {
        this.supplerId = supplerId;
    }

    public Long getSupplerId()
    {
        return supplerId;
    }
    public void setBillDate(Date billDate)
    {
        this.billDate = billDate;
    }

    public Date getBillDate()
    {
        return billDate;
    }
    public void setWarehouseId(Long warehouseId)
    {
        this.warehouseId = warehouseId;
    }

    public Long getWarehouseId()
    {
        return warehouseId;
    }

    public Long[] getWarehouseIds()
    {
        return warehouseIds;
    }

    public void setWarehouseIds(Long[] warehouseIds)
    {
        this.warehouseIds = warehouseIds;
    }

    public void setDepartmentId(Long departmentId)
    {
        this.departmentId = departmentId;
    }

    public String getMaterialId() {
        return materialId;
    }

    public void setMaterialId(String materialId) {
        this.materialId = materialId;
    }

    public String getMaterialNameLike() {
        return materialNameLike;
    }

    public void setMaterialNameLike(String materialNameLike) {
        this.materialNameLike = materialNameLike;
    }

    public String getMaterialSpeciLike() {
        return materialSpeciLike;
    }

    public void setMaterialSpeciLike(String materialSpeciLike) {
        this.materialSpeciLike = materialSpeciLike;
    }

    public String getMaterialModelLike() {
        return materialModelLike;
    }

    public void setMaterialModelLike(String materialModelLike) {
        this.materialModelLike = materialModelLike;
    }

    public String getMaterialIsProcure() {
        return materialIsProcure;
    }

    public void setMaterialIsProcure(String materialIsProcure) {
        this.materialIsProcure = materialIsProcure;
    }

    public Long getDepartmentId()
    {
        return departmentId;
    }
    public void setBillStatus(Integer billStatus)
    {
        this.billStatus = billStatus;
    }

    public Integer getBillStatus()
    {
        return billStatus;
    }
    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Long getUserId()
    {
        return userId;
    }
    public void setBillType(Integer billType)
    {
        this.billType = billType;
    }

    public Integer getBillType()
    {
        return billType;
    }
    public void setDelFlag(Integer delFlag)
    {
        this.delFlag = delFlag;
    }

    public Integer getDelFlag()
    {
        return delFlag;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }
    public String getDeleteBy() { return deleteBy; }
    public void setDeleteBy(String deleteBy) { this.deleteBy = deleteBy; }
    public Date getDeleteTime() { return deleteTime; }
    public void setDeleteTime(Date deleteTime) { this.deleteTime = deleteTime; }
    public Integer getDedupFilteredCount() { return dedupFilteredCount; }
    public void setDedupFilteredCount(Integer dedupFilteredCount) { this.dedupFilteredCount = dedupFilteredCount; }

    public String getSettlementType() {
        return settlementType;
    }

    public void setSettlementType(String settlementType) {
        this.settlementType = settlementType;
    }

    public List<StkIoBillEntry> getStkIoBillEntryList()
    {
        return stkIoBillEntryList;
    }

    public void setStkIoBillEntryList(List<StkIoBillEntry> stkIoBillEntryList)
    {
        this.stkIoBillEntryList = stkIoBillEntryList;
    }

    public FdSupplier getSupplier() {
        return supplier;
    }

    public void setSupplier(FdSupplier supplier) {
        this.supplier = supplier;
    }

    public FdDepartment getDepartment() {
        return department;
    }

    public void setDepartment(FdDepartment department) {
        this.department = department;
    }

    public FdWarehouse getWarehouse() {
        return warehouse;
    }

    public void setWarehouse(FdWarehouse warehouse) {
        this.warehouse = warehouse;
    }

    public FdWarehouse getToWarehouse() {
        return toWarehouse;
    }

    public void setToWarehouse(FdWarehouse toWarehouse) {
        this.toWarehouse = toWarehouse;
    }

//    public FdMaterial getMaterial() {
//        return material;
//    }
//
//    public void setMaterial(FdMaterial material) {
//        this.material = material;
//    }

    public SysUser getUser() {
        return user;
    }

    public void setUser(SysUser user) {
        this.user = user;
    }

    public Date getAuditDate() {
        return auditDate;
    }

    public void setAuditDate(Date auditDate) {
        this.auditDate = auditDate;
    }

    public Date getPrintDate() {
        return printDate;
    }

    public void setPrintDate(Date printDate) {
        this.printDate = printDate;
    }

    public String getPrintPerson() {
        return printPerson;
    }

    public void setPrintPerson(String printPerson) {
        this.printPerson = printPerson;
    }

    public Date getBeginDate() {
        return beginDate;
    }

    public void setBeginDate(Date beginDate) {
        this.beginDate = beginDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
    }

    public Date getAuditBeginDate() {
        return auditBeginDate;
    }

    public void setAuditBeginDate(Date auditBeginDate) {
        this.auditBeginDate = auditBeginDate;
    }

    public Date getAuditEndDate() {
        return auditEndDate;
    }

    public void setAuditEndDate(Date auditEndDate) {
        this.auditEndDate = auditEndDate;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public String getSupplierKeyword() {
        return supplierKeyword;
    }

    public void setSupplierKeyword(String supplierKeyword) {
        this.supplierKeyword = supplierKeyword;
    }

    public String getFactoryKeyword() {
        return factoryKeyword;
    }

    public void setFactoryKeyword(String factoryKeyword) {
        this.factoryKeyword = factoryKeyword;
    }

    public Long getQueryFactoryId() {
        return queryFactoryId;
    }

    public void setQueryFactoryId(Long queryFactoryId) {
        this.queryFactoryId = queryFactoryId;
    }

    public String getWarehouseKeyword() {
        return warehouseKeyword;
    }

    public void setWarehouseKeyword(String warehouseKeyword) {
        this.warehouseKeyword = warehouseKeyword;
    }

    public String getDepartmentKeyword() {
        return departmentKeyword;
    }

    public void setDepartmentKeyword(String departmentKeyword) {
        this.departmentKeyword = departmentKeyword;
    }

    public Integer getExcludeZeroNoBiz() {
        return excludeZeroNoBiz;
    }

    public void setExcludeZeroNoBiz(Integer excludeZeroNoBiz) {
        this.excludeZeroNoBiz = excludeZeroNoBiz;
    }

    public String getFinanceCategoryKeyword() {
        return financeCategoryKeyword;
    }

    public void setFinanceCategoryKeyword(String financeCategoryKeyword) {
        this.financeCategoryKeyword = financeCategoryKeyword;
    }

    public String getWarehouseCategoryKeyword() {
        return warehouseCategoryKeyword;
    }

    public void setWarehouseCategoryKeyword(String warehouseCategoryKeyword) {
        this.warehouseCategoryKeyword = warehouseCategoryKeyword;
    }

    public String getIsGz() {
        return isGz;
    }

    public void setIsGz(String isGz) {
        this.isGz = isGz;
    }

    public String getIsBilling() {
        return isBilling;
    }

    public void setIsBilling(String isBilling) {
        this.isBilling = isBilling;
    }

    public Long[] getFinanceCategoryIds() {
        return financeCategoryIds;
    }

    public void setFinanceCategoryIds(Long[] financeCategoryIds) {
        this.financeCategoryIds = financeCategoryIds;
    }

    public Long[] getWarehouseCategoryIds() {
        return warehouseCategoryIds;
    }

    public void setWarehouseCategoryIds(Long[] warehouseCategoryIds) {
        this.warehouseCategoryIds = warehouseCategoryIds;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public String getBatchNumberKeyword() {
        return batchNumberKeyword;
    }

    public void setBatchNumberKeyword(String batchNumberKeyword) {
        this.batchNumberKeyword = batchNumberKeyword;
    }

    public String getShowUnitPrice() {
        return showUnitPrice;
    }

    public void setShowUnitPrice(String showUnitPrice) {
        this.showUnitPrice = showUnitPrice;
    }

    public String getShowBatchNo() {
        return showBatchNo;
    }

    public void setShowBatchNo(String showBatchNo) {
        this.showBatchNo = showBatchNo;
    }

    public String getShowBatchNumber() {
        return showBatchNumber;
    }

    public void setShowBatchNumber(String showBatchNumber) {
        this.showBatchNumber = showBatchNumber;
    }

    public String getShowExpiry() {
        return showExpiry;
    }

    public void setShowExpiry(String showExpiry) {
        this.showExpiry = showExpiry;
    }

    /** MyBatis：是否按单价拆分（进销存产品汇总） */
    public boolean isPsiShowUnitPrice() {
        return isPsiShowFlag(showUnitPrice, "showUnitPrice");
    }

    /** MyBatis：是否按批号拆分 */
    public boolean isPsiShowBatchNumber() {
        return isPsiShowFlag(showBatchNumber, "showBatchNumber");
    }

    /** MyBatis：是否按效期拆分 */
    public boolean isPsiShowExpiry() {
        return isPsiShowFlag(showExpiry, "showExpiry");
    }

    /** MyBatis：是否按批次拆分 */
    public boolean isPsiShowBatchNo() {
        return isPsiShowFlag(showBatchNo, "showBatchNo");
    }

    private boolean isPsiShowFlag(String fieldVal, String paramsKey) {
        if ("1".equals(fieldVal) || "true".equalsIgnoreCase(fieldVal)) {
            return true;
        }
        Map<String, Object> p = getParams();
        if (p != null && p.get(paramsKey) != null) {
            String pv = String.valueOf(p.get(paramsKey));
            return "1".equals(pv) || "true".equalsIgnoreCase(pv);
        }
        return false;
    }

    public String getSortScene() {
        return sortScene;
    }

    public void setSortScene(String sortScene) {
        this.sortScene = sortScene;
    }

    public String getDateQueryType() {
        return dateQueryType;
    }

    public void setDateQueryType(String dateQueryType) {
        this.dateQueryType = dateQueryType;
    }

    public String getExportBillIds() {
        return exportBillIds;
    }

    public void setExportBillIds(String exportBillIds) {
        this.exportBillIds = exportBillIds;
    }

    public List<FdMaterial> getMaterialList() {
        return materialList;
    }

    public void setMaterialList(List<FdMaterial> materialList) {
        this.materialList = materialList;
    }

    public String getDelPerson() {
        return delPerson;
    }

    public void setDelPerson(String delPerson) {
        this.delPerson = delPerson;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public String getInvoiceAmount() {
        return invoiceAmount;
    }

    public void setInvoiceAmount(String invoiceAmount) {
        this.invoiceAmount = invoiceAmount;
    }

    public String getInvoiceTime() {
        return invoiceTime;
    }

    public void setInvoiceTime(String invoiceTime) {
        this.invoiceTime = invoiceTime;
    }

    public Integer getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(Integer reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getReviewBy() {
        return reviewBy;
    }

    public void setReviewBy(String reviewBy) {
        this.reviewBy = reviewBy;
    }

    public String getReviewByName() {
        return reviewByName;
    }

    public void setReviewByName(String reviewByName) {
        this.reviewByName = reviewByName;
    }

    public String getReviewDate() {
        return reviewDate;
    }

    public void setReviewDate(String reviewDate) {
        this.reviewDate = reviewDate;
    }

    public Integer getTransferStatus() {
        return transferStatus;
    }

    public void setTransferStatus(Integer transferStatus) {
        this.transferStatus = transferStatus;
    }

    public String getTransferBy() {
        return transferBy;
    }

    public void setTransferBy(String transferBy) {
        this.transferBy = transferBy;
    }

    public String getTransferByName() {
        return transferByName;
    }

    public void setTransferByName(String transferByName) {
        this.transferByName = transferByName;
    }

    public String getTransferDate() {
        return transferDate;
    }

    public void setTransferDate(String transferDate) {
        this.transferDate = transferDate;
    }

    public Long getProPerson() {
        return proPerson;
    }

    public void setProPerson(Long proPerson) {
        this.proPerson = proPerson;
    }

    public String getReturnReason() {
        return returnReason;
    }

    public void setReturnReason(String returnReason) {
        this.returnReason = returnReason;
    }

    public Integer getIsMonthInit() {
        return isMonthInit;
    }

    public void setIsMonthInit(Integer isMonthInit) {
        this.isMonthInit = isMonthInit;
    }

    public Integer getReceiptConfirmStatus() {
        return receiptConfirmStatus;
    }

    public void setReceiptConfirmStatus(Integer receiptConfirmStatus) {
        this.receiptConfirmStatus = receiptConfirmStatus;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("billNo", getBillNo())
            .append("refBillNo", getRefBillNo())
            .append("supplerId", getSupplerId())
            .append("billDate", getBillDate())
            .append("warehouseId", getWarehouseId())
            .append("departmentId", getDepartmentId())
            .append("billStatus", getBillStatus())
            .append("userId", getUserId())
            .append("billType", getBillType())
            .append("delFlag", getDelFlag())
            .append("tenantId", getTenantId())
            .append("settlementType", getSettlementType())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .append("auditBy", getAuditBy())
                .append("auditDate", getAuditDate())
                .append("remark", getRemark())
            .append("stkIoBillEntryList", getStkIoBillEntryList())
            .append("supplier", getSupplier())
//            .append("material", getMaterial())
            .append("warehouse", getWarehouse())
            .append("department", getDepartment())
            .append("user", getUser())
            .append("auditDate", getAuditDate())
            .append("beginDate", getBeginDate())
            .append("ennDate", getEndDate())
            .append("materialName", getMaterialName())
            .append("warehouseName", getWarehouseName())
            .append("supplierKeyword", getSupplierKeyword())
            .append("factoryKeyword", getFactoryKeyword())
            .append("batchNo", getBatchNo())
            .append("batchNumberKeyword", getBatchNumberKeyword())
            .append("excludeZeroNoBiz", getExcludeZeroNoBiz())
            .append("sortScene", getSortScene())
            .append("dateQueryType", getDateQueryType())
            .append("materialList", getMaterialList())
            .append("delPerson", getDelPerson())
            .append("telephone", getTelephone())
            .append("totalAmount", getTotalAmount())
            .append("invoiceNumber", getInvoiceNumber())
            .append("invoiceAmount", getInvoiceAmount())
            .append("invoiceTime", getInvoiceTime())
            .append("reviewStatus", getReviewStatus())
            .append("reviewBy", getReviewBy())
            .append("reviewByName", getReviewByName())
            .append("reviewDate", getReviewDate())
                .append("proPerson", getProPerson())
                .append("returnReason", getReturnReason())
                .append("isMonthInit", getIsMonthInit())
                .append("receiptConfirmStatus", getReceiptConfirmStatus())
                .append("createrName", getCreaterName())
                .append("auditPersonName", getAuditPersonName())
                .append("creater", getCreater())
                .append("auditPerson", getAuditPerson())
            .append("dedupFilteredCount", getDedupFilteredCount())
            .toString();
    }

    public SysUser getAuditPerson() {
        return auditPerson;
    }

    public void setAuditPerson(SysUser auditPerson) {
        this.auditPerson = auditPerson;
    }


    public String getAuditPersonName() {
        return auditPersonName;
    }

    public void setAuditPersonName(String auditPersonName) {
        this.auditPersonName = auditPersonName;
    }

    public SysUser getCreater() {
        return creater;
    }

    public void setCreater(SysUser creater) {
        this.creater = creater;
    }


    public String getCreaterName() {
        return createrName;
    }

    public void setCreaterName(String createrName) {
        this.createrName = createrName;
    }

    public String getUpdateByUserName() {
        return updateByUserName;
    }

    public void setUpdateByUserName(String updateByUserName) {
        this.updateByUserName = updateByUserName;
    }

    public String getUpdateByNickName() {
        return updateByNickName;
    }

    public void setUpdateByNickName(String updateByNickName) {
        this.updateByNickName = updateByNickName;
    }

    public String getDApplyId() {
        return dApplyId;
    }

    public void setDApplyId(String dApplyId) {
        this.dApplyId = dApplyId;
    }

    public String getWhWarehouseApplyId() {
        return whWarehouseApplyId;
    }

    public void setWhWarehouseApplyId(String whWarehouseApplyId) {
        this.whWarehouseApplyId = whWarehouseApplyId;
    }

    public String getWhWarehouseApplyBillNo() {
        return whWarehouseApplyBillNo;
    }

    public void setWhWarehouseApplyBillNo(String whWarehouseApplyBillNo) {
        this.whWarehouseApplyBillNo = whWarehouseApplyBillNo;
    }

    public Long getDepPurchaseApplyId() {
        return depPurchaseApplyId;
    }

    public void setDepPurchaseApplyId(Long depPurchaseApplyId) {
        this.depPurchaseApplyId = depPurchaseApplyId;
    }

    public String getDepPurchaseApplyBillNo() {
        return depPurchaseApplyBillNo;
    }

    public void setDepPurchaseApplyBillNo(String depPurchaseApplyBillNo) {
        this.depPurchaseApplyBillNo = depPurchaseApplyBillNo;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public Integer getVoidWholeFlag() {
        return voidWholeFlag;
    }

    public void setVoidWholeFlag(Integer voidWholeFlag) {
        this.voidWholeFlag = voidWholeFlag;
    }

    public String getVoidWholeBy() {
        return voidWholeBy;
    }

    public void setVoidWholeBy(String voidWholeBy) {
        this.voidWholeBy = voidWholeBy;
    }

    public String getVoidWholeByName() {
        return voidWholeByName;
    }

    public void setVoidWholeByName(String voidWholeByName) {
        this.voidWholeByName = voidWholeByName;
    }

    public Date getVoidWholeTime() {
        return voidWholeTime;
    }

    public void setVoidWholeTime(Date voidWholeTime) {
        this.voidWholeTime = voidWholeTime;
    }

    public String getVoidWholeReason() {
        return voidWholeReason;
    }

    public void setVoidWholeReason(String voidWholeReason) {
        this.voidWholeReason = voidWholeReason;
    }

    public String getDeliveryRefWarehouseId()
    {
        return deliveryRefWarehouseId;
    }

    public void setDeliveryRefWarehouseId(String deliveryRefWarehouseId)
    {
        this.deliveryRefWarehouseId = deliveryRefWarehouseId;
    }

    public String getDeliveryRefWarehouseName()
    {
        return deliveryRefWarehouseName;
    }

    public void setDeliveryRefWarehouseName(String deliveryRefWarehouseName)
    {
        this.deliveryRefWarehouseName = deliveryRefWarehouseName;
    }

    public String getDeliveryRefSupplierId()
    {
        return deliveryRefSupplierId;
    }

    public void setDeliveryRefSupplierId(String deliveryRefSupplierId)
    {
        this.deliveryRefSupplierId = deliveryRefSupplierId;
    }

    public String getDeliveryRefSupplierName()
    {
        return deliveryRefSupplierName;
    }

    public void setDeliveryRefSupplierName(String deliveryRefSupplierName)
    {
        this.deliveryRefSupplierName = deliveryRefSupplierName;
    }

    public String getDeliveryRefDeptId()
    {
        return deliveryRefDeptId;
    }

    public void setDeliveryRefDeptId(String deliveryRefDeptId)
    {
        this.deliveryRefDeptId = deliveryRefDeptId;
    }

    public String getDeliveryRefDeptName()
    {
        return deliveryRefDeptName;
    }

    public void setDeliveryRefDeptName(String deliveryRefDeptName)
    {
        this.deliveryRefDeptName = deliveryRefDeptName;
    }

    public String getDingdanId() {
        return dingdanId;
    }

    public void setDingdanId(String dingdanId) {
        this.dingdanId = dingdanId;
    }

    public String getWarehouseCategoryId() {
        return warehouseCategoryId;
    }

    public void setWarehouseCategoryId(String warehouseCategoryId) {
        this.warehouseCategoryId = warehouseCategoryId;
    }

    public FdWarehouseCategory getWarehouseCategory() {
        return warehouseCategory;
    }

    public void setWarehouseCategory(FdWarehouseCategory warehouseCategory) {
        this.warehouseCategory = warehouseCategory;
    }

    public List<HcDocBillRef> getDocRefList() {
        return docRefList;
    }

    public void setDocRefList(List<HcDocBillRef> docRefList) {
        this.docRefList = docRefList;
    }

    public String getDocRefStatus() {
        return docRefStatus;
    }

    public void setDocRefStatus(String docRefStatus) {
        this.docRefStatus = docRefStatus;
    }

    public String getHisPushStatus() {
        return hisPushStatus;
    }

    public void setHisPushStatus(String hisPushStatus) {
        this.hisPushStatus = hisPushStatus;
    }

    public String getHisPushMsg() {
        return hisPushMsg;
    }

    public void setHisPushMsg(String hisPushMsg) {
        this.hisPushMsg = hisPushMsg;
    }

    public Date getHisPushTime() {
        return hisPushTime;
    }

    public void setHisPushTime(Date hisPushTime) {
        this.hisPushTime = hisPushTime;
    }

    public String getHisInStockStatus() {
        return hisInStockStatus;
    }

    public void setHisInStockStatus(String hisInStockStatus) {
        this.hisInStockStatus = hisInStockStatus;
    }

    public String getHisStorageDeptId() {
        return hisStorageDeptId;
    }

    public void setHisStorageDeptId(String hisStorageDeptId) {
        this.hisStorageDeptId = hisStorageDeptId;
    }

    public String getHisPharmacyDeptId() {
        return hisPharmacyDeptId;
    }

    public void setHisPharmacyDeptId(String hisPharmacyDeptId) {
        this.hisPharmacyDeptId = hisPharmacyDeptId;
    }

    public String getHisSpdMainId() {
        return hisSpdMainId;
    }

    public void setHisSpdMainId(String hisSpdMainId) {
        this.hisSpdMainId = hisSpdMainId;
    }

    public String getHisSaveCorrelationFlag() {
        return hisSaveCorrelationFlag;
    }

    public void setHisSaveCorrelationFlag(String hisSaveCorrelationFlag) {
        this.hisSaveCorrelationFlag = hisSaveCorrelationFlag;
    }

    public String getHisIsReturnToSupplier() {
        return hisIsReturnToSupplier;
    }

    public void setHisIsReturnToSupplier(String hisIsReturnToSupplier) {
        this.hisIsReturnToSupplier = hisIsReturnToSupplier;
    }

    public String getHisTraceId() {
        return hisTraceId;
    }

    public void setHisTraceId(String hisTraceId) {
        this.hisTraceId = hisTraceId;
    }
}
