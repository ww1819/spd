package com.spd.foundation.dto;

import java.math.BigDecimal;
import java.util.Date;
import com.spd.common.annotation.Excel;

/**
 * 耗材档案「新增导入」Excel 行。
 * 对齐「医疗物资耗材基础字典导入模板V2.1」（表头在第 3 行，titleNum=2）。
 */
public class MaterialImportAddDto
{
    @Excel(name = "1产品编码（如不填写系统自动生成）", sort = 1,
        nameAliases = { "产品编码", "耗材编码", "产品编码（如不填写系统自动生成）" })
    private String code;

    @Excel(name = "2产品名称", sort = 2, nameAliases = { "产品名称", "名称*", "名称", "耗材名称" })
    private String name;

    @Excel(name = "3规格", sort = 3, nameAliases = { "规格" })
    private String speci;

    @Excel(name = "4型号", sort = 4, nameAliases = { "型号" })
    private String model;

    @Excel(name = "5单位", sort = 5, nameAliases = { "单位", "单位名称" })
    private String unitName;

    /** 内部用，无 @Excel：不出现在预览/模板列（V2.1 无此列） */
    private Long unitId;

    @Excel(name = "6单价", sort = 6, nameAliases = { "单价", "价格" })
    private BigDecimal price;

    @Excel(name = "7包装规格", sort = 7, nameAliases = { "包装规格" })
    private String packageSpeci;

    @Excel(name = "8存储条件（检验试剂）", sort = 8,
        nameAliases = { "存储条件", "储存方式", "存储条件（检验试剂）" })
    private String isWay;

    @Excel(name = "9库房分类编码", sort = 9, nameAliases = { "库房分类编码" })
    private String warehouseCategoryCode;

    @Excel(name = "10财务分类编码", sort = 10, nameAliases = { "财务分类编码" })
    private String financeCategoryCode;

    @Excel(name = "11生产厂家", sort = 11, nameAliases = { "生产厂家", "生产厂家名称" })
    private String factoryName;

    /** 内部用，无 @Excel：不出现在预览/模板列（V2.1 无此列） */
    private Long factoryId;

    @Excel(name = "12供应商（名称与系统中供应商名称一致否则无法导入）", sort = 12,
        nameAliases = { "供应商", "供应商名称" })
    private String supplierName;

    @Excel(name = "13医疗器械注册证名称", sort = 13, nameAliases = { "注册证名称", "医疗器械注册证名称" })
    private String registerName;

    @Excel(name = "14医疗器械注册证号", sort = 14, nameAliases = { "注册证号", "医疗器械注册证号", "注册证件号" })
    private String registerNo;

    @Excel(name = "15注册证效期（2021-01-01）", sort = 15, dateFormat = "yyyy-MM-dd",
        nameAliases = { "注册证效期", "注册证有效期", "有效期" })
    private Date periodDate;

    @Excel(name = "16中标价格", sort = 16, nameAliases = { "中标价格" })
    private BigDecimal successfulPrice;

    @Excel(name = "17中标编号", sort = 17, nameAliases = { "中标编号", "中标号" })
    private String successfulNo;

    @Excel(name = "18品牌", sort = 18, nameAliases = { "品牌" })
    private String brand;

    @Excel(name = "19产地", sort = 19, nameAliases = { "产地", " 产地" })
    private String producer;

    @Excel(name = "20UDI条码", sort = 20, nameAliases = { "UDI条码", "UDI码", "UDI" })
    private String udiNo;

    @Excel(name = "21医保名称", sort = 21, nameAliases = { "医保名称" })
    private String medicalName;

    @Excel(name = "22医保编码", sort = 22, nameAliases = { "医保编码", "医保代码" })
    private String medicalNo;

    @Excel(name = "23阳光采购平台编码", sort = 23, nameAliases = { "阳光采购平台编码", "阳采编码" })
    private String sunshineCode;

    @Excel(name = "24阳采平台规格型号编码", sort = 24, nameAliases = { "阳采平台规格型号编码" })
    private String sunshineSpecCode;

    @Excel(name = "25带量标识（是/否）", sort = 25, nameAliases = { "带量标识", "带量采购" })
    private String isProcure;

    @Excel(name = "26仓库编码（维护仓库定数监测）", sort = 26,
        nameAliases = { "仓库编码", "仓库编码（维护仓库定数监测）" })
    private String warehouseCode;

    @Excel(name = "27高值标识（低值填0高值填1）", sort = 27, nameAliases = { "高值标识", "是否高值" })
    private String isGz;

    @Excel(name = "28跟台标识", sort = 28, nameAliases = { "跟台标识", "是否跟台" })
    private String isFollow;

    @Excel(name = "29临购耗材标识", sort = 29, nameAliases = { "临购耗材标识" })
    private String isTemporaryPurchase;

    @Excel(name = "30计费  (是/否;默认否)", sort = 30,
        nameAliases = { "计费", "30计费 (是/否;默认否)", "是否计费" })
    private String isBilling;

    @Excel(name = "31 18种监控标识", sort = 31, nameAliases = { "18种监控标识", "重点监测" })
    private String isMonitor;

    @Excel(name = "32HIS收费编码", sort = 32, nameAliases = { "HIS收费编码" })
    private String hisChargeItemCode;

    @Excel(name = "33HIS收费名称", sort = 33, nameAliases = { "HIS收费名称" })
    private String hisChargeItemName;

    @Excel(name = "34HIS收费规格", sort = 34, nameAliases = { "HIS收费规格" })
    private String hisChargeItemSpeci;

    @Excel(name = "35HIS收费价格", sort = 35, nameAliases = { "HIS收费价格" })
    private BigDecimal hisChargeItemPrice;

    @Excel(name = "36HIS系统财务分类编码", sort = 36,
        nameAliases = { "HIS系统财务分类编码", "HIS系统财务分类ID" })
    private String financeHisId;

    @Excel(name = "37HIS系统供应商编码", sort = 37,
        nameAliases = { "HIS系统供应商编码", "HIS系统供应商ID" })
    private String supplierHisId;

    @Excel(name = "38HIS系统生产厂家编码", sort = 38,
        nameAliases = { "HIS系统生产厂家编码", "HIS系统生产厂家ID" })
    private String factoryHisId;

    /**
     * 兼容旧模板「HIS系统ID」列；仅导入映射、不进预览。
     * V2.1 模板无此列。
     */
    @Excel(name = "HIS系统ID", sort = 39, type = Excel.Type.IMPORT, isExport = false)
    private String hisId;

    /** 以下为解析结果，不进预览表头 */
    private Long resolvedSupplierId;
    private Long resolvedUnitId;
    private Long resolvedFactoryId;
    private Long resolvedFinanceCategoryId;
    private Long resolvedWarehouseCategoryId;
    private Long resolvedDefaultWarehouseId;

    @Excel(name = "数据校验结果", width = 18, sort = 99999)
    private String validationResult;

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getSpeci()
    {
        return speci;
    }

    public void setSpeci(String speci)
    {
        this.speci = speci;
    }

    public String getModel()
    {
        return model;
    }

    public void setModel(String model)
    {
        this.model = model;
    }

    public String getUnitName()
    {
        return unitName;
    }

    public void setUnitName(String unitName)
    {
        this.unitName = unitName;
    }

    public Long getUnitId()
    {
        return unitId;
    }

    public void setUnitId(Long unitId)
    {
        this.unitId = unitId;
    }

    public BigDecimal getPrice()
    {
        return price;
    }

    public void setPrice(BigDecimal price)
    {
        this.price = price;
    }

    public String getPackageSpeci()
    {
        return packageSpeci;
    }

    public void setPackageSpeci(String packageSpeci)
    {
        this.packageSpeci = packageSpeci;
    }

    public String getIsWay()
    {
        return isWay;
    }

    public void setIsWay(String isWay)
    {
        this.isWay = isWay;
    }

    public String getWarehouseCategoryCode()
    {
        return warehouseCategoryCode;
    }

    public void setWarehouseCategoryCode(String warehouseCategoryCode)
    {
        this.warehouseCategoryCode = warehouseCategoryCode;
    }

    public String getFinanceCategoryCode()
    {
        return financeCategoryCode;
    }

    public void setFinanceCategoryCode(String financeCategoryCode)
    {
        this.financeCategoryCode = financeCategoryCode;
    }

    public String getFactoryName()
    {
        return factoryName;
    }

    public void setFactoryName(String factoryName)
    {
        this.factoryName = factoryName;
    }

    public Long getFactoryId()
    {
        return factoryId;
    }

    public void setFactoryId(Long factoryId)
    {
        this.factoryId = factoryId;
    }

    public String getSupplierName()
    {
        return supplierName;
    }

    public void setSupplierName(String supplierName)
    {
        this.supplierName = supplierName;
    }

    public String getRegisterName()
    {
        return registerName;
    }

    public void setRegisterName(String registerName)
    {
        this.registerName = registerName;
    }

    public String getRegisterNo()
    {
        return registerNo;
    }

    public void setRegisterNo(String registerNo)
    {
        this.registerNo = registerNo;
    }

    public Date getPeriodDate()
    {
        return periodDate;
    }

    public void setPeriodDate(Date periodDate)
    {
        this.periodDate = periodDate;
    }

    public BigDecimal getSuccessfulPrice()
    {
        return successfulPrice;
    }

    public void setSuccessfulPrice(BigDecimal successfulPrice)
    {
        this.successfulPrice = successfulPrice;
    }

    public String getSuccessfulNo()
    {
        return successfulNo;
    }

    public void setSuccessfulNo(String successfulNo)
    {
        this.successfulNo = successfulNo;
    }

    public String getBrand()
    {
        return brand;
    }

    public void setBrand(String brand)
    {
        this.brand = brand;
    }

    public String getProducer()
    {
        return producer;
    }

    public void setProducer(String producer)
    {
        this.producer = producer;
    }

    public String getUdiNo()
    {
        return udiNo;
    }

    public void setUdiNo(String udiNo)
    {
        this.udiNo = udiNo;
    }

    public String getMedicalName()
    {
        return medicalName;
    }

    public void setMedicalName(String medicalName)
    {
        this.medicalName = medicalName;
    }

    public String getMedicalNo()
    {
        return medicalNo;
    }

    public void setMedicalNo(String medicalNo)
    {
        this.medicalNo = medicalNo;
    }

    public String getSunshineCode()
    {
        return sunshineCode;
    }

    public void setSunshineCode(String sunshineCode)
    {
        this.sunshineCode = sunshineCode;
    }

    public String getSunshineSpecCode()
    {
        return sunshineSpecCode;
    }

    public void setSunshineSpecCode(String sunshineSpecCode)
    {
        this.sunshineSpecCode = sunshineSpecCode;
    }

    public String getIsProcure()
    {
        return isProcure;
    }

    public void setIsProcure(String isProcure)
    {
        this.isProcure = isProcure;
    }

    public String getWarehouseCode()
    {
        return warehouseCode;
    }

    public void setWarehouseCode(String warehouseCode)
    {
        this.warehouseCode = warehouseCode;
    }

    public String getIsGz()
    {
        return isGz;
    }

    public void setIsGz(String isGz)
    {
        this.isGz = isGz;
    }

    public String getIsFollow()
    {
        return isFollow;
    }

    public void setIsFollow(String isFollow)
    {
        this.isFollow = isFollow;
    }

    public String getIsTemporaryPurchase()
    {
        return isTemporaryPurchase;
    }

    public void setIsTemporaryPurchase(String isTemporaryPurchase)
    {
        this.isTemporaryPurchase = isTemporaryPurchase;
    }

    public String getIsBilling()
    {
        return isBilling;
    }

    public void setIsBilling(String isBilling)
    {
        this.isBilling = isBilling;
    }

    public String getIsMonitor()
    {
        return isMonitor;
    }

    public void setIsMonitor(String isMonitor)
    {
        this.isMonitor = isMonitor;
    }

    public String getHisChargeItemCode()
    {
        return hisChargeItemCode;
    }

    public void setHisChargeItemCode(String hisChargeItemCode)
    {
        this.hisChargeItemCode = hisChargeItemCode;
    }

    public String getHisChargeItemName()
    {
        return hisChargeItemName;
    }

    public void setHisChargeItemName(String hisChargeItemName)
    {
        this.hisChargeItemName = hisChargeItemName;
    }

    public String getHisChargeItemSpeci()
    {
        return hisChargeItemSpeci;
    }

    public void setHisChargeItemSpeci(String hisChargeItemSpeci)
    {
        this.hisChargeItemSpeci = hisChargeItemSpeci;
    }

    public BigDecimal getHisChargeItemPrice()
    {
        return hisChargeItemPrice;
    }

    public void setHisChargeItemPrice(BigDecimal hisChargeItemPrice)
    {
        this.hisChargeItemPrice = hisChargeItemPrice;
    }

    public String getFinanceHisId()
    {
        return financeHisId;
    }

    public void setFinanceHisId(String financeHisId)
    {
        this.financeHisId = financeHisId;
    }

    public String getSupplierHisId()
    {
        return supplierHisId;
    }

    public void setSupplierHisId(String supplierHisId)
    {
        this.supplierHisId = supplierHisId;
    }

    public String getFactoryHisId()
    {
        return factoryHisId;
    }

    public void setFactoryHisId(String factoryHisId)
    {
        this.factoryHisId = factoryHisId;
    }

    public String getHisId()
    {
        return hisId;
    }

    public void setHisId(String hisId)
    {
        this.hisId = hisId;
    }

    public Long getResolvedSupplierId()
    {
        return resolvedSupplierId;
    }

    public void setResolvedSupplierId(Long resolvedSupplierId)
    {
        this.resolvedSupplierId = resolvedSupplierId;
    }

    public Long getResolvedUnitId()
    {
        return resolvedUnitId;
    }

    public void setResolvedUnitId(Long resolvedUnitId)
    {
        this.resolvedUnitId = resolvedUnitId;
    }

    public Long getResolvedFactoryId()
    {
        return resolvedFactoryId;
    }

    public void setResolvedFactoryId(Long resolvedFactoryId)
    {
        this.resolvedFactoryId = resolvedFactoryId;
    }

    public Long getResolvedFinanceCategoryId()
    {
        return resolvedFinanceCategoryId;
    }

    public void setResolvedFinanceCategoryId(Long resolvedFinanceCategoryId)
    {
        this.resolvedFinanceCategoryId = resolvedFinanceCategoryId;
    }

    public Long getResolvedWarehouseCategoryId()
    {
        return resolvedWarehouseCategoryId;
    }

    public void setResolvedWarehouseCategoryId(Long resolvedWarehouseCategoryId)
    {
        this.resolvedWarehouseCategoryId = resolvedWarehouseCategoryId;
    }

    public Long getResolvedDefaultWarehouseId()
    {
        return resolvedDefaultWarehouseId;
    }

    public void setResolvedDefaultWarehouseId(Long resolvedDefaultWarehouseId)
    {
        this.resolvedDefaultWarehouseId = resolvedDefaultWarehouseId;
    }

    public String getValidationResult()
    {
        return validationResult;
    }

    public void setValidationResult(String validationResult)
    {
        this.validationResult = validationResult;
    }
}
