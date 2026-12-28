package com.spd.warehouse.domain;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.spd.foundation.domain.FdMaterial;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.spd.common.annotation.Excel;
import com.spd.common.core.domain.BaseEntity;

/**
 * 出入库明细对象 stk_io_bill_entry
 *
 * @author spd
 * @date 2023-12-17
 */
public class StkIoBillEntry extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 父类ID */
    @Excel(name = "父类ID")
    private Long parenId;

    /** 出入库单号（冗余主表，便于明细直接展示/筛选） */
    @Excel(name = "单号")
    private String billNo;

    /** 商品ID */
    @Excel(name = "商品ID")
    private Long commodityId;

    /** 耗材ID */
    @Excel(name = "耗材ID")
    private Long materialId;

    /** 产品名称（快照，与保存时耗材档案一致） */
    @Excel(name = "产品名称")
    private String materialName;

    /** 规格（快照） */
    @Excel(name = "规格")
    private String materialSpeci;

    /** 型号（快照） */
    @Excel(name = "型号")
    private String materialModel;

    /** 生产厂家ID（快照，fd_factory.factory_id） */
    private Long materialFactoryId;

    /** 单价 */
    @Excel(name = "单价")
    private BigDecimal unitPrice;

    /** 数量 */
    @Excel(name = "数量")
    private BigDecimal qty;

    /** 价格 */
    @Excel(name = "价格")
    private BigDecimal price;

    /** 金额 */
    @Excel(name = "金额")
    private BigDecimal amt;

    /** 批次号 */
    @Excel(name = "批次号")
    private String batchNo;

    /** 批号 */
    @Excel(name = "批号")
    private String batchNumber;

    /** 生产日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "生产日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date beginTime;

    /** 有效期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "有效期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date endTime;

    /** 删除标识（0 正常 1 删除；新建对象默认 0，避免未赋值时批量插入写 NULL） */
    private Integer delFlag = 0;

    /** 耗材对象 */
    private FdMaterial material;

    /** 仓库ID（用于科室退库锁定可退库仓库） */
    private Long warehouseId;

    /** 查询参数：仓库名称 */
    private String warehouseName;

    /** 查询参数：结算类型 */
    private String settlementType;

    /**
     * 遗留字段：出库审核后曾与 {@link #depInventoryId} 同步；历史数据曾写入仓库库存 id。
     * 新逻辑请使用 {@link #stkInventoryId}、{@link #depInventoryId}。
     */
    private Long kcNo;

    /** 仓库库存明细主键 {@code stk_inventory.id}（入库审核反写、出库申领来源仓、出库审核来源仓等） */
    private Long stkInventoryId;

    /** 科室库存明细主键 {@code stk_dep_inventory.id}（出库审核反写、收货确认、退库锁定等） */
    private Long depInventoryId;

    /** HIS 明细对照键 memo */
    private String hisMemo;
    private String hisSpdDetailId;
    private String hisPharmacyStockId;
    private String hisStorageStockId;
    private String hisStockQueryId;
    /** 进价(推送) */
    private BigDecimal buyPrice;
    /** 零售价(推送) */
    private BigDecimal retailPrice;
    /** 明细发票号 */
    private String invoiceCode;
    private String hisPushStatus;
    private String hisPushMsg;
    private String hisDrugId;
    private String hisDrugSpecPackingId;

    /** 高值耗材主条码 */
    @Excel(name = "高值耗材主条码")
    private String mainBarcode;
    /** 高值耗材辅条码 */
    @Excel(name = "高值耗材辅条码")
    private String subBarcode;
    /** 供应商ID（出退库单明细内的供应商id） */
    @Excel(name = "供应商ID")
    private String supplerId;

    /** 租户ID(同sb_customer.customer_id) */
    private String tenantId;
    /** 删除者 */
    private String deleteBy;
    /** 删除时间 */
    private Date deleteTime;

    /** 作为源单明细时已被下游引用的累计数量（查询聚合，不落库） */
    private BigDecimal srcRefedQty;
    /** 作为源单明细时尚可引用数量（不落库） */
    private BigDecimal srcRefableQty;

    /** 入库源单行：已被出库引用且目标出库单已审核的数量（RK_TO_CK，不落库） */
    private BigDecimal srcOutboundAuditedRefQty;
    /** 入库源单行：已被出库引用但目标出库单未审核的数量（不落库） */
    private BigDecimal srcOutboundPendingRefQty;
    /** 入库源单行：按出库通道尚可引用数量（不落库） */
    private BigDecimal srcOutboundRefableQty;
    /** 入库/退库源单行：已被退货引用且目标退货单已审核的数量（RK_TO_TH 或 TK_TO_TH，不落库） */
    private BigDecimal srcReturnAuditedRefQty;
    /** 入库/退库源单行：已被退货引用但目标退货单未审核的数量（不落库） */
    private BigDecimal srcReturnPendingRefQty;
    /** 入库/退库源单行：按退货通道尚可引用数量（不落库） */
    private BigDecimal srcReturnRefableQty;
    /** 关联仓库库存行当前数量 stk_inventory.qty（不落库） */
    private BigDecimal linkedStkQty;

    /** 库房申请单明细 ID（UUID，不落库；保存出库单后写入 wh_wh_apply_ck_entry_ref） */
    private String whApplyEntryId;

    /** 科室申购明细ID（引用科室申购出库时回填） */
    private Long depPurApplyEntryId;

    /** 结算明细：来源入/出库单 ID */
    private Long sourceBillId;
    /** 结算明细：来源入/出库明细 ID */
    private Long sourceEntryId;
    /** 来源明细结算占用：0未结 1已占用未审 2已结算 */
    private Integer settleStatus;
    /** 占用本行的结算单 ID */
    private Long settleBillId;
    /** 占用本行的结算单号 */
    private String settleBillNo;
    /** 已结算数量（本期整行结清；拆结预留） */
    private BigDecimal settledQty;

    /** 配送单拆分行签名（与接口 LIST 分组键一致，用于按行累计已引用数量） */
    private String deliveryLineSign;

    /** 该行在配送接口快照中的可入总量上限（引用配送单时写入，保存时参与校验） */
    private BigDecimal deliveryLineQtyCap;

    /** 定数包条码（低值出库/退库/退货行） */
    private String fixedPackageBarcode;

    /** 仓库ID快照（varchar，与表头或库存行一致） */
    private String warehouseIdStr;
    /** 供应商ID快照（varchar） */
    private String supplierIdStr;
    /** 科室ID快照（varchar） */
    private String departmentIdStr;

    /** 明细作废状态：0正常 1已作废（行级，与表头 void_whole 配合） */
    private Integer lineVoidStatus;
    /** 累计作废数量（可引量 = qty - lineVoidQty - 通道占用） */
    private BigDecimal lineVoidQty;
    /** 明细作废人 user_id */
    private String lineVoidBy;
    /** 明细作废人 user_name */
    private String lineVoidByName;
    /** 明细作废时间 */
    private Date lineVoidTime;
    /** 明细作废原因 */
    private String lineVoidReason;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }
    public void setParenId(Long parenId)
    {
        this.parenId = parenId;
    }

    public Long getParenId()
    {
        return parenId;
    }

    public String getBillNo()
    {
        return billNo;
    }

    public void setBillNo(String billNo)
    {
        this.billNo = billNo;
    }

    public void setCommodityId(Long commodityId)
    {
        this.commodityId = commodityId;
    }

    public Long getCommodityId()
    {
        return commodityId;
    }
    public void setMaterialId(Long materialId)
    {
        this.materialId = materialId;
    }

    public Long getMaterialId()
    {
        return materialId;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public String getMaterialSpeci() {
        return materialSpeci;
    }

    public void setMaterialSpeci(String materialSpeci) {
        this.materialSpeci = materialSpeci;
    }

    public String getMaterialModel() {
        return materialModel;
    }

    public void setMaterialModel(String materialModel) {
        this.materialModel = materialModel;
    }

    public Long getMaterialFactoryId() {
        return materialFactoryId;
    }

    public void setMaterialFactoryId(Long materialFactoryId) {
        this.materialFactoryId = materialFactoryId;
    }

    public void setUnitPrice(BigDecimal unitPrice)
    {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getUnitPrice()
    {
        return unitPrice;
    }
    public void setQty(BigDecimal qty)
    {
        this.qty = qty;
    }

    public BigDecimal getQty()
    {
        return qty;
    }
    public void setPrice(BigDecimal price)
    {
        this.price = price;
    }

    public BigDecimal getPrice()
    {
        return price;
    }
    public void setAmt(BigDecimal amt)
    {
        this.amt = amt;
    }

    public BigDecimal getAmt()
    {
        return amt;
    }
    public void setBatchNo(String batchNo)
    {
        this.batchNo = batchNo;
    }

    public String getBatchNo()
    {
        return batchNo;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public Date getBeginTime() {
        return beginTime;
    }

    public void setBeginTime(Date beginTime) {
        this.beginTime = beginTime;
    }

    public Date getEndTime() {
        return endTime;
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime;
    }

    public Integer getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(Integer delFlag) {
        this.delFlag = delFlag;
    }

    public FdMaterial getMaterial() {
        return material;
    }

    public void setMaterial(FdMaterial material) {
        this.material = material;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public String getSettlementType() {
        return settlementType;
    }

    public void setSettlementType(String settlementType) {
        this.settlementType = settlementType;
    }

    public Long getKcNo() {
        return kcNo;
    }

    public void setKcNo(Long kcNo) {
        this.kcNo = kcNo;
    }

    public Long getStkInventoryId() {
        return stkInventoryId;
    }

    public void setStkInventoryId(Long stkInventoryId) {
        this.stkInventoryId = stkInventoryId;
    }

    public Long getDepInventoryId() {
        return depInventoryId;
    }

    public void setDepInventoryId(Long depInventoryId) {
        this.depInventoryId = depInventoryId;
    }

    /**
     * 出库/退货/调拨等：用于定位仓库库存行。优先 {@link #stkInventoryId}，否则兼容旧数据 {@link #kcNo}（仅当未维护科室库存主键时）。
     */
    public Long resolveStkInventoryKeyForWarehouseOps() {
        if (stkInventoryId != null) {
            return stkInventoryId;
        }
        if (depInventoryId != null) {
            return null;
        }
        return kcNo;
    }

    /**
     * 退库/出库收货确认：用于定位科室库存行。优先 {@link #depInventoryId}，否则兼容旧数据 {@link #kcNo}。
     */
    public Long resolveDepInventoryKeyForDepOps() {
        if (depInventoryId != null) {
            return depInventoryId;
        }
        return kcNo;
    }

    public String getMainBarcode() { return mainBarcode; }
    public void setMainBarcode(String mainBarcode) { this.mainBarcode = mainBarcode; }
    public String getSubBarcode() { return subBarcode; }
    public void setSubBarcode(String subBarcode) { this.subBarcode = subBarcode; }
    public String getSupplerId() { return supplerId; }
    public void setSupplerId(String supplerId) { this.supplerId = supplerId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getDeleteBy() { return deleteBy; }
    public void setDeleteBy(String deleteBy) { this.deleteBy = deleteBy; }
    public Date getDeleteTime() { return deleteTime; }
    public void setDeleteTime(Date deleteTime) { this.deleteTime = deleteTime; }

    public BigDecimal getSrcRefedQty() {
        return srcRefedQty;
    }

    public void setSrcRefedQty(BigDecimal srcRefedQty) {
        this.srcRefedQty = srcRefedQty;
    }

    public BigDecimal getSrcRefableQty() {
        return srcRefableQty;
    }

    public void setSrcRefableQty(BigDecimal srcRefableQty) {
        this.srcRefableQty = srcRefableQty;
    }

    public BigDecimal getSrcOutboundAuditedRefQty() {
        return srcOutboundAuditedRefQty;
    }

    public void setSrcOutboundAuditedRefQty(BigDecimal srcOutboundAuditedRefQty) {
        this.srcOutboundAuditedRefQty = srcOutboundAuditedRefQty;
    }

    public BigDecimal getSrcOutboundPendingRefQty() {
        return srcOutboundPendingRefQty;
    }

    public void setSrcOutboundPendingRefQty(BigDecimal srcOutboundPendingRefQty) {
        this.srcOutboundPendingRefQty = srcOutboundPendingRefQty;
    }

    public BigDecimal getSrcOutboundRefableQty() {
        return srcOutboundRefableQty;
    }

    public void setSrcOutboundRefableQty(BigDecimal srcOutboundRefableQty) {
        this.srcOutboundRefableQty = srcOutboundRefableQty;
    }

    public BigDecimal getSrcReturnAuditedRefQty() {
        return srcReturnAuditedRefQty;
    }

    public void setSrcReturnAuditedRefQty(BigDecimal srcReturnAuditedRefQty) {
        this.srcReturnAuditedRefQty = srcReturnAuditedRefQty;
    }

    public BigDecimal getSrcReturnPendingRefQty() {
        return srcReturnPendingRefQty;
    }

    public void setSrcReturnPendingRefQty(BigDecimal srcReturnPendingRefQty) {
        this.srcReturnPendingRefQty = srcReturnPendingRefQty;
    }

    public BigDecimal getSrcReturnRefableQty() {
        return srcReturnRefableQty;
    }

    public void setSrcReturnRefableQty(BigDecimal srcReturnRefableQty) {
        this.srcReturnRefableQty = srcReturnRefableQty;
    }

    public BigDecimal getLinkedStkQty() {
        return linkedStkQty;
    }

    public void setLinkedStkQty(BigDecimal linkedStkQty) {
        this.linkedStkQty = linkedStkQty;
    }

    public String getWhApplyEntryId() {
        return whApplyEntryId;
    }

    public void setWhApplyEntryId(String whApplyEntryId) {
        this.whApplyEntryId = whApplyEntryId;
    }

    public Long getDepPurApplyEntryId() {
        return depPurApplyEntryId;
    }

    public void setDepPurApplyEntryId(Long depPurApplyEntryId) {
        this.depPurApplyEntryId = depPurApplyEntryId;
    }

    public Long getSourceBillId() { return sourceBillId; }
    public void setSourceBillId(Long sourceBillId) { this.sourceBillId = sourceBillId; }
    public Long getSourceEntryId() { return sourceEntryId; }
    public void setSourceEntryId(Long sourceEntryId) { this.sourceEntryId = sourceEntryId; }
    public Integer getSettleStatus() { return settleStatus; }
    public void setSettleStatus(Integer settleStatus) { this.settleStatus = settleStatus; }
    public Long getSettleBillId() { return settleBillId; }
    public void setSettleBillId(Long settleBillId) { this.settleBillId = settleBillId; }
    public String getSettleBillNo() { return settleBillNo; }
    public void setSettleBillNo(String settleBillNo) { this.settleBillNo = settleBillNo; }
    public BigDecimal getSettledQty() { return settledQty; }
    public void setSettledQty(BigDecimal settledQty) { this.settledQty = settledQty; }

    public String getDeliveryLineSign() {
        return deliveryLineSign;
    }

    public void setDeliveryLineSign(String deliveryLineSign) {
        this.deliveryLineSign = deliveryLineSign;
    }

    public BigDecimal getDeliveryLineQtyCap() {
        return deliveryLineQtyCap;
    }

    public void setDeliveryLineQtyCap(BigDecimal deliveryLineQtyCap) {
        this.deliveryLineQtyCap = deliveryLineQtyCap;
    }

    public String getFixedPackageBarcode() {
        return fixedPackageBarcode;
    }

    public void setFixedPackageBarcode(String fixedPackageBarcode) {
        this.fixedPackageBarcode = fixedPackageBarcode;
    }

    public String getWarehouseIdStr() {
        return warehouseIdStr;
    }

    public void setWarehouseIdStr(String warehouseIdStr) {
        this.warehouseIdStr = warehouseIdStr;
    }

    public String getSupplierIdStr() {
        return supplierIdStr;
    }

    public void setSupplierIdStr(String supplierIdStr) {
        this.supplierIdStr = supplierIdStr;
    }

    public String getDepartmentIdStr() {
        return departmentIdStr;
    }

    public void setDepartmentIdStr(String departmentIdStr) {
        this.departmentIdStr = departmentIdStr;
    }

    public String getHisMemo() { return hisMemo; }
    public void setHisMemo(String hisMemo) { this.hisMemo = hisMemo; }
    public String getHisSpdDetailId() { return hisSpdDetailId; }
    public void setHisSpdDetailId(String hisSpdDetailId) { this.hisSpdDetailId = hisSpdDetailId; }
    public String getHisPharmacyStockId() { return hisPharmacyStockId; }
    public void setHisPharmacyStockId(String hisPharmacyStockId) { this.hisPharmacyStockId = hisPharmacyStockId; }
    public String getHisStorageStockId() { return hisStorageStockId; }
    public void setHisStorageStockId(String hisStorageStockId) { this.hisStorageStockId = hisStorageStockId; }
    public String getHisStockQueryId() { return hisStockQueryId; }
    public void setHisStockQueryId(String hisStockQueryId) { this.hisStockQueryId = hisStockQueryId; }
    public BigDecimal getBuyPrice() { return buyPrice; }
    public void setBuyPrice(BigDecimal buyPrice) { this.buyPrice = buyPrice; }
    public BigDecimal getRetailPrice() { return retailPrice; }
    public void setRetailPrice(BigDecimal retailPrice) { this.retailPrice = retailPrice; }
    public String getInvoiceCode() { return invoiceCode; }
    public void setInvoiceCode(String invoiceCode) { this.invoiceCode = invoiceCode; }
    public String getHisPushStatus() { return hisPushStatus; }
    public void setHisPushStatus(String hisPushStatus) { this.hisPushStatus = hisPushStatus; }
    public String getHisPushMsg() { return hisPushMsg; }
    public void setHisPushMsg(String hisPushMsg) { this.hisPushMsg = hisPushMsg; }
    public String getHisDrugId() { return hisDrugId; }
    public void setHisDrugId(String hisDrugId) { this.hisDrugId = hisDrugId; }
    public String getHisDrugSpecPackingId() { return hisDrugSpecPackingId; }
    public void setHisDrugSpecPackingId(String hisDrugSpecPackingId) { this.hisDrugSpecPackingId = hisDrugSpecPackingId; }

    public Integer getLineVoidStatus() { return lineVoidStatus; }
    public void setLineVoidStatus(Integer lineVoidStatus) { this.lineVoidStatus = lineVoidStatus; }
    public BigDecimal getLineVoidQty() { return lineVoidQty; }
    public void setLineVoidQty(BigDecimal lineVoidQty) { this.lineVoidQty = lineVoidQty; }
    public String getLineVoidBy() { return lineVoidBy; }
    public void setLineVoidBy(String lineVoidBy) { this.lineVoidBy = lineVoidBy; }
    public String getLineVoidByName() { return lineVoidByName; }
    public void setLineVoidByName(String lineVoidByName) { this.lineVoidByName = lineVoidByName; }
    public Date getLineVoidTime() { return lineVoidTime; }
    public void setLineVoidTime(Date lineVoidTime) { this.lineVoidTime = lineVoidTime; }
    public String getLineVoidReason() { return lineVoidReason; }
    public void setLineVoidReason(String lineVoidReason) { this.lineVoidReason = lineVoidReason; }

    /** 行有效数量（扣作废后），供可引量计算 */
    public BigDecimal effectiveQtyAfterVoid() {
        BigDecimal q = qty != null ? qty : BigDecimal.ZERO;
        BigDecimal v = lineVoidQty != null ? lineVoidQty : BigDecimal.ZERO;
        BigDecimal left = q.subtract(v);
        return left.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : left;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("parenId", getParenId())
            .append("billNo", getBillNo())
            .append("commodityId", getCommodityId())
            .append("materialId", getMaterialId())
            .append("materialName", getMaterialName())
            .append("materialSpeci", getMaterialSpeci())
            .append("materialModel", getMaterialModel())
            .append("materialFactoryId", getMaterialFactoryId())
            .append("unitPrice", getUnitPrice())
            .append("qty", getQty())
            .append("price", getPrice())
            .append("amt", getAmt())
            .append("batchNo", getBatchNo())
            .append("remark", getRemark())
            .append("batchNumber", getBatchNumber())
            .append("beginTime", getBeginTime())
            .append("endTime", getEndTime())
            .append("delFlag", getDelFlag())
            .append("material", getMaterial())
            .append("kcNo", getKcNo())
            .append("stkInventoryId", getStkInventoryId())
            .append("depInventoryId", getDepInventoryId())
            .append("deliveryLineSign", getDeliveryLineSign())
            .append("deliveryLineQtyCap", getDeliveryLineQtyCap())
            .append("fixedPackageBarcode", getFixedPackageBarcode())
            .toString();
    }
}
