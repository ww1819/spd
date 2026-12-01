package com.spd.gz.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.spd.common.annotation.Excel;
import com.spd.common.core.domain.BaseEntity;
import com.spd.foundation.domain.FdMaterial;

/**
 * 高值退货明细对象 gz_refund_goods_entry
 * 
 * @author spd
 * @date 2024-06-11
 */
public class GzRefundGoodsEntry extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 父类ID */
    @Excel(name = "父类ID")
    private Long parenId;

    /** 耗材ID */
    @Excel(name = "耗材ID")
    private Long materialId;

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

    /** 院内码 */
    @Excel(name = "院内码")
    private String inHospitalCode;

    /** 主条码 */
    @Excel(name = "主条码")
    private String masterBarcode;

    /** 辅条码 */
    @Excel(name = "辅条码")
    private String secondaryBarcode;

    /** 生产日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "生产日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date beginTime;

    /** 有效期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "有效期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date endTime;

    /** 删除标识 */
    private Integer delFlag;

    /** 租户ID */
    private String tenantId;
    /** 供应商ID */
    private Long supplierId;
    /** 仓库ID */
    private Long warehouseId;
    /** 科室ID（备货退库明细冗余，与 gz_refund_stock_entry 语义一致） */
    private Long departmentId;
    /** 单号冗余 */
    private String billNo;

    /** 引用备货验收（退货 TH） */
    private String refSrcAcceptanceId;
    private String refSrcAcceptanceNo;
    private String refSrcOrderEntryId;
    private String refSrcBarcodeLineId;
    /** 引用备货出库（退库 TK） */
    private String refSrcShipmentId;
    private String refSrcShipmentNo;
    private String refSrcShipmentEntryId;
    /** 引用备货退库（退货 TH，非表字段） */
    private String refSrcRefundStockId;
    private String refSrcRefundStockNo;
    private String refSrcRefundStockEntryId;

    /** 展示字段（非表字段，详情/列表回显） */
    private String materialName;
    private String speci;
    private String model;
    private String factoryName;
    private String supplierName;
    private String udiNo;
    /** 展示用耗材（不落库） */
    private FdMaterial material;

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
    public void setMaterialId(Long materialId) 
    {
        this.materialId = materialId;
    }

    public Long getMaterialId() 
    {
        return materialId;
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
    public void setBatchNumber(String batchNumber) 
    {
        this.batchNumber = batchNumber;
    }

    public String getBatchNumber()
    {
        return batchNumber;
    }
    public void setInHospitalCode(String inHospitalCode)
    {
        this.inHospitalCode = inHospitalCode;
    }

    public String getInHospitalCode()
    {
        return inHospitalCode;
    }
    public void setMasterBarcode(String masterBarcode)
    {
        this.masterBarcode = masterBarcode;
    }

    public String getMasterBarcode()
    {
        return masterBarcode;
    }
    public void setSecondaryBarcode(String secondaryBarcode)
    {
        this.secondaryBarcode = secondaryBarcode;
    }

    public String getSecondaryBarcode()
    {
        return secondaryBarcode;
    }
    public void setBeginTime(Date beginTime)
    {
        this.beginTime = beginTime;
    }

    public Date getBeginTime() 
    {
        return beginTime;
    }
    public void setEndTime(Date endTime)
    {
        this.endTime = endTime;
    }

    public Date getEndTime()
    {
        return endTime;
    }
    public void setDelFlag(Integer delFlag) 
    {
        this.delFlag = delFlag;
    }

    public Integer getDelFlag() 
    {
        return delFlag;
    }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
    public String getBillNo() { return billNo; }
    public void setBillNo(String billNo) { this.billNo = billNo; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }

    public String getRefSrcAcceptanceId() { return refSrcAcceptanceId; }
    public void setRefSrcAcceptanceId(String refSrcAcceptanceId) { this.refSrcAcceptanceId = refSrcAcceptanceId; }
    public String getRefSrcAcceptanceNo() { return refSrcAcceptanceNo; }
    public void setRefSrcAcceptanceNo(String refSrcAcceptanceNo) { this.refSrcAcceptanceNo = refSrcAcceptanceNo; }
    public String getRefSrcOrderEntryId() { return refSrcOrderEntryId; }
    public void setRefSrcOrderEntryId(String refSrcOrderEntryId) { this.refSrcOrderEntryId = refSrcOrderEntryId; }
    public String getRefSrcBarcodeLineId() { return refSrcBarcodeLineId; }
    public void setRefSrcBarcodeLineId(String refSrcBarcodeLineId) { this.refSrcBarcodeLineId = refSrcBarcodeLineId; }
    public String getRefSrcShipmentId() { return refSrcShipmentId; }
    public void setRefSrcShipmentId(String refSrcShipmentId) { this.refSrcShipmentId = refSrcShipmentId; }
    public String getRefSrcShipmentNo() { return refSrcShipmentNo; }
    public void setRefSrcShipmentNo(String refSrcShipmentNo) { this.refSrcShipmentNo = refSrcShipmentNo; }
    public String getRefSrcShipmentEntryId() { return refSrcShipmentEntryId; }
    public void setRefSrcShipmentEntryId(String refSrcShipmentEntryId) { this.refSrcShipmentEntryId = refSrcShipmentEntryId; }
    public String getRefSrcRefundStockId() { return refSrcRefundStockId; }
    public void setRefSrcRefundStockId(String refSrcRefundStockId) { this.refSrcRefundStockId = refSrcRefundStockId; }
    public String getRefSrcRefundStockNo() { return refSrcRefundStockNo; }
    public void setRefSrcRefundStockNo(String refSrcRefundStockNo) { this.refSrcRefundStockNo = refSrcRefundStockNo; }
    public String getRefSrcRefundStockEntryId() { return refSrcRefundStockEntryId; }
    public void setRefSrcRefundStockEntryId(String refSrcRefundStockEntryId) { this.refSrcRefundStockEntryId = refSrcRefundStockEntryId; }

    public String getMaterialName() { return materialName; }
    public void setMaterialName(String materialName) { this.materialName = materialName; }
    public String getSpeci() { return speci; }
    public void setSpeci(String speci) { this.speci = speci; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getFactoryName() { return factoryName; }
    public void setFactoryName(String factoryName) { this.factoryName = factoryName; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public String getUdiNo() { return udiNo; }
    public void setUdiNo(String udiNo) { this.udiNo = udiNo; }
    public FdMaterial getMaterial() { return material; }
    public void setMaterial(FdMaterial material) { this.material = material; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("parenId", getParenId())
            .append("materialId", getMaterialId())
            .append("qty", getQty())
            .append("price", getPrice())
            .append("amt", getAmt())
            .append("batchNo", getBatchNo())
            .append("batchNumber", getBatchNumber())
            .append("masterBarcode", getMasterBarcode())
            .append("secondaryBarcode", getSecondaryBarcode())
            .append("inHospitalCode", getInHospitalCode())
            .append("beginTime", getBeginTime())
            .append("endTime", getEndTime())
            .append("delFlag", getDelFlag())
            .append("supplierId", getSupplierId())
            .append("warehouseId", getWarehouseId())
            .append("departmentId", getDepartmentId())
            .append("billNo", getBillNo())
            .append("remark", getRemark())
            .toString();
    }
}
