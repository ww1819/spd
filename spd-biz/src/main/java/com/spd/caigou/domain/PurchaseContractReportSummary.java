package com.spd.caigou.domain;

import com.spd.common.annotation.Excel;

import java.math.BigDecimal;

/**
 * 合同报表汇总导出行（按供应商）
 */
public class PurchaseContractReportSummary {
    @Excel(name = "序号", cellType = Excel.ColumnType.NUMERIC)
    private Integer index;
    @Excel(name = "供应商")
    private String supplierName;
    @Excel(name = "合同金额")
    private BigDecimal contractAmt;

    public Integer getIndex() { return index; }
    public void setIndex(Integer index) { this.index = index; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public BigDecimal getContractAmt() { return contractAmt; }
    public void setContractAmt(BigDecimal contractAmt) { this.contractAmt = contractAmt; }
}
