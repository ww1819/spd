package com.spd.gz.domain;

import java.util.List;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.spd.foundation.domain.FdMaterial;
import com.spd.foundation.domain.FdSupplier;
import com.spd.foundation.domain.FdWarehouse;
import com.spd.foundation.domain.FdDepartment;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.spd.common.annotation.Excel;
import com.spd.common.core.domain.BaseEntity;

/**
 * 高值入库对象 gz_order
 *
 * @author spd
 * @date 2024-06-11
 */
public class GzOrder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 入库单号 */
    @Excel(name = "入库单号")
    private String orderNo;

    /** 供应商ID */
    @Excel(name = "供应商ID")
    private Long supplerId;

    /** 入库日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "入库日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date orderDate;

    /** 仓库ID */
    @Excel(name = "仓库ID")
    private Long warehouseId;

    /** 科室ID */
    @Excel(name = "科室ID")
    private Long departmentId;

    /** 申请科室ID（备货验收） */
    private Long applyDepartmentId;

    /** 出库引用状态：0未引用 1部分引用 2全部引用（仅 order_type=101） */
    private Integer shipmentRefStatus;

    /** 退货引用状态：0未引用 1部分 2全部（备货验收被退货引用，与出库引用分通道） */
    private Integer thRefStatus;

    /** 引用窗：当前仓库可引条码数（查询用，非表字段） */
    private Integer refAvailableCount;

    /** 引用窗：出库仓库ID（查询用，非表字段） */
    private Long refWarehouseId;

    /** 单据状态 */
    @Excel(name = "单据状态")
    private Integer orderStatus;

    /** 入库类型 */
    @Excel(name = "入库类型")
    private Integer orderType;

    /** 删除标识 */
    private Integer delFlag;

    /** 租户ID(同sb_customer.customer_id) */
    private String tenantId;

    /** 审核日期 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "审核日期", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date auditDate;

    /** 是否跟台标识 */
    @Excel(name = "是否跟台标识", readConverterExp = "1=是,2=否")
    private String isFollowFlag;

    /** 开始日期（用于查询） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private String beginDate;

    /** 结束日期（用于查询） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private String endDate;

    /** 时间筛选字段：createTime/auditDate */
    private String timeField;

    /** 总金额 */
    private java.math.BigDecimal totalAmt;

    /** 仓库名称（展示字段，不落库） */
    private String warehouseName;

    /** 供应商名称（展示字段，不落库） */
    private String supplierName;

    /** 高值退货明细信息 */
    private List<GzOrderEntry> gzOrderEntryList;

    /** 供应商对象 */
    private FdSupplier supplier;

    /** 仓库对象 */
    private FdWarehouse warehouse;

    /** 科室对象 */
    private FdDepartment department;

    /** 申请科室（展示） */
    private FdDepartment applyDepartment;

    private List<FdMaterial> materialList;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }
    public void setOrderNo(String orderNo)
    {
        this.orderNo = orderNo;
    }

    public String getOrderNo()
    {
        return orderNo;
    }
    public void setSupplerId(Long supplerId)
    {
        this.supplerId = supplerId;
    }

    public Long getSupplerId()
    {
        return supplerId;
    }
    public void setOrderDate(Date orderDate)
    {
        this.orderDate = orderDate;
    }

    public Date getOrderDate()
    {
        return orderDate;
    }
    public void setWarehouseId(Long warehouseId)
    {
        this.warehouseId = warehouseId;
    }

    public Long getWarehouseId()
    {
        return warehouseId;
    }
    public void setDepartmentId(Long departmentId)
    {
        this.departmentId = departmentId;
    }

    public Long getDepartmentId()
    {
        return departmentId;
    }

    public Long getApplyDepartmentId()
    {
        return applyDepartmentId;
    }

    public void setApplyDepartmentId(Long applyDepartmentId)
    {
        this.applyDepartmentId = applyDepartmentId;
    }

    public Integer getShipmentRefStatus()
    {
        return shipmentRefStatus;
    }

    public void setShipmentRefStatus(Integer shipmentRefStatus)
    {
        this.shipmentRefStatus = shipmentRefStatus;
    }

    public Integer getThRefStatus()
    {
        return thRefStatus;
    }

    public void setThRefStatus(Integer thRefStatus)
    {
        this.thRefStatus = thRefStatus;
    }

    public Integer getRefAvailableCount()
    {
        return refAvailableCount;
    }

    public void setRefAvailableCount(Integer refAvailableCount)
    {
        this.refAvailableCount = refAvailableCount;
    }

    public Long getRefWarehouseId()
    {
        return refWarehouseId;
    }

    public void setRefWarehouseId(Long refWarehouseId)
    {
        this.refWarehouseId = refWarehouseId;
    }

    public FdDepartment getApplyDepartment()
    {
        return applyDepartment;
    }

    public void setApplyDepartment(FdDepartment applyDepartment)
    {
        this.applyDepartment = applyDepartment;
    }

    public void setOrderStatus(Integer orderStatus)
    {
        this.orderStatus = orderStatus;
    }

    public Integer getOrderStatus()
    {
        return orderStatus;
    }
    public void setOrderType(Integer orderType)
    {
        this.orderType = orderType;
    }

    public Integer getOrderType()
    {
        return orderType;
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

    public void setAuditDate(Date auditDate)
    {
        this.auditDate = auditDate;
    }

    public Date getAuditDate()
    {
        return auditDate;
    }
    public void setIsFollowFlag(String isFollowFlag)
    {
        this.isFollowFlag = isFollowFlag;
    }

    public String getIsFollowFlag()
    {
        return isFollowFlag;
    }

    public List<GzOrderEntry> getGzOrderEntryList()
    {
        return gzOrderEntryList;
    }

    public void setGzRefundGoodsEntryList(List<GzOrderEntry> gzOrderEntryList)
    {
        this.gzOrderEntryList = gzOrderEntryList;
    }

    public FdSupplier getSupplier() {
        return supplier;
    }

    public void setSupplier(FdSupplier supplier) {
        this.supplier = supplier;
    }

    public FdWarehouse getWarehouse() {
        return warehouse;
    }

    public void setWarehouse(FdWarehouse warehouse) {
        this.warehouse = warehouse;
    }

    public String getWarehouseName() {
        if (warehouseName != null && !warehouseName.isEmpty()) {
            return warehouseName;
        }
        return warehouse != null ? warehouse.getName() : null;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public String getSupplierName() {
        if (supplierName != null && !supplierName.isEmpty()) {
            return supplierName;
        }
        return supplier != null ? supplier.getName() : null;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public FdDepartment getDepartment() {
        return department;
    }

    public void setDepartment(FdDepartment department) {
        this.department = department;
    }

    public List<FdMaterial> getMaterialList() {
        return materialList;
    }

    public void setMaterialList(List<FdMaterial> materialList) {
        this.materialList = materialList;
    }

    public String getBeginDate() {
        return beginDate;
    }

    public void setBeginDate(String beginDate) {
        this.beginDate = beginDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public java.math.BigDecimal getTotalAmt() {
        return totalAmt;
    }

    public void setTotalAmt(java.math.BigDecimal totalAmt) {
        this.totalAmt = totalAmt;
    }

    public String getTimeField() {
        return timeField;
    }

    public void setTimeField(String timeField) {
        this.timeField = timeField;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("orderNo", getOrderNo())
            .append("supplerId", getSupplerId())
            .append("orderDate", getOrderDate())
            .append("warehouseId", getWarehouseId())
            .append("departmentId", getDepartmentId())
            .append("orderStatus", getOrderStatus())
            .append("orderType", getOrderType())
            .append("delFlag", getDelFlag())
            .append("auditDate", getAuditDate())
            .append("isFollowFlag", getIsFollowFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .append("gzOrderEntryList", getGzOrderEntryList())
            .append("supplier", getSupplier())
            .append("warehouse", getWarehouse())
            .append("materialList", getMaterialList())
            .append("timeField", getTimeField())
            .toString();
    }
}
