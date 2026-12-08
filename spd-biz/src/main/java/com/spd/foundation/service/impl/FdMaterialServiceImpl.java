package com.spd.foundation.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.alibaba.fastjson2.JSON;
import com.spd.common.annotation.DataSource;
import com.spd.common.enums.DataSourceType;
import com.spd.common.enums.TenantEnum;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.DateUtils;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.PinyinUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.bean.BeanValidators;
import com.spd.common.utils.uuid.UUID7;
import com.spd.foundation.domain.FdFocus18;
import com.spd.foundation.domain.FdFactory;
import com.spd.foundation.domain.FdFinanceCategory;
import com.spd.foundation.domain.FdMaterialChangeLog;
import com.spd.foundation.domain.FdMaterialHisChargeBind;
import com.spd.foundation.domain.FdMaterialImport;
import com.spd.foundation.domain.FdMaterialStatusLog;
import com.spd.foundation.domain.FdSupplier;
import com.spd.foundation.domain.FdUnit;
import com.spd.foundation.domain.FdLocation;
import com.spd.foundation.domain.FdWarehouse;
import com.spd.foundation.domain.FdWarehouseCategory;
import com.spd.foundation.vo.MaterialTimelineVo;
import org.springframework.transaction.annotation.Transactional;
import com.spd.foundation.mapper.FdFactoryMapper;
import com.spd.foundation.mapper.FdFinanceCategoryMapper;
import com.spd.foundation.mapper.FdMaterialChangeLogMapper;
import com.spd.foundation.mapper.FdMaterialHisChargeBindMapper;
import com.spd.foundation.mapper.FdMaterialImportMapper;
import com.spd.foundation.mapper.FdMaterialStatusLogMapper;
import com.spd.foundation.mapper.FdSupplierMapper;
import com.spd.foundation.mapper.FdWarehouseCategoryMapper;
import com.spd.foundation.mapper.FdWarehouseMapper;
import com.spd.warehouse.mapper.StkIoBillMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.spd.foundation.mapper.FdMaterialMapper;
import com.spd.foundation.mapper.FoundationArchiveDeleteGuardMapper;
import com.spd.foundation.mapper.FdUnitMapper;
import com.spd.foundation.domain.FdMaterial;
import com.spd.foundation.dto.MaterialBatchUpdateDto;
import com.spd.foundation.dto.MaterialImportAddDto;
import com.spd.foundation.dto.MaterialImportUpdateDto;
import com.spd.foundation.service.IFdFocus18Service;
import com.spd.foundation.service.IFdMaterialService;
import com.spd.foundation.service.IFdFactoryService;
import com.spd.common.utils.poi.ExcelUtil;
import com.spd.common.utils.poi.ImportRowErrorCollector;
import com.spd.foundation.service.IFdUnitService;
import com.spd.foundation.service.IFdLocationService;
import com.spd.foundation.support.MaterialImportTaskStore;
import com.spd.his.mapper.HisChargeItemMirrorMapper;
import com.spd.his.mapper.HisPatientChargeMirrorUnifiedMapper;
import com.spd.his.support.HisMirrorValueLevelSupport;

import javax.validation.Validator;

/**
 * 耗材产品Service业务层处理
 *
 * @author spd
 * @date 2023-12-23
 */
@Service
public class FdMaterialServiceImpl implements IFdMaterialService
{
    private static final String HS_THIRD_CUSTOMER_ID = TenantEnum.HS_003.getCustomerId();
    /** 枣强县中医院：产品档案修改暂仅允许财务分类、生产厂家、供应商、单价 */
    private static final String ZQ_TCM_CUSTOMER_ID = TenantEnum.ZQ_TCM.getCustomerId();
    private static final String HS_PREFIX_GZ = "GZ";
    private static final String HS_PREFIX_DZ = "DZ";
    private static final String HS_PREFIX_SJ = "SJ";
    /** 产品档案批量修改：每批 ID 数量（单条 UPDATE … IN） */
    private static final int MATERIAL_BATCH_PATCH_CHUNK = 500;
    /** 启用/停用流水批量插入每批条数 */
    private static final int MATERIAL_STATUS_LOG_CHUNK = 200;
    /** 批量查已存在编码 / HIS ID 每批条数 */
    private static final int MATERIAL_IMPORT_EXIST_CHECK_CHUNK = 500;
    /** 确认导入默认每块条数（非空行）；配合批量 INSERT 提速 */
    private static final int MATERIAL_IMPORT_CHUNK_SIZE = 1000;
    /** 单次批量 INSERT 上限（与分块同量级，减少往返） */
    private static final int MATERIAL_IMPORT_BATCH_INSERT_SIZE = 1000;
    /** 与 fd_material 列宽对齐（2026-12-08 扩容后） */
    private static final int MATERIAL_LEN_NAME = 255;
    private static final int MATERIAL_LEN_SPECI = 500;
    private static final int MATERIAL_LEN_MODEL = 255;
    private static final int MATERIAL_LEN_PACKAGE_SPECI = 255;
    private static final int MATERIAL_LEN_REGISTER_NAME = 255;
    private static final int MATERIAL_LEN_MEDICAL_NAME = 255;
    private static final int MATERIAL_LEN_BRAND = 150;

    @Autowired
    private FdMaterialMapper fdMaterialMapper;

    @Autowired
    private MaterialImportTaskStore materialImportTaskStore;

    @Autowired
    private FoundationArchiveDeleteGuardMapper foundationArchiveDeleteGuardMapper;

    @Autowired
    private StkIoBillMapper stkIoBillMapper;

    @Autowired
    protected Validator validator;

    @Autowired
    private FdMaterialImportMapper fdMaterialImportMapper;

    @Autowired
    private FdSupplierMapper fdSupplierMapper;

    @Autowired
    private FdFactoryMapper fdFactoryMapper;

    @Autowired
    private IFdFactoryService fdFactoryService;

    @Autowired
    private FdWarehouseCategoryMapper fdWarehouseCategoryMapper;

    @Autowired
    private FdWarehouseMapper fdWarehouseMapper;

    @Autowired
    private FdFinanceCategoryMapper fdFinanceCategoryMapper;

    @Autowired
    private IFdUnitService fdUnitService;

    @Autowired
    private FdUnitMapper fdUnitMapper;

    @Autowired
    private IFdLocationService fdLocationService;

    @Autowired
    private FdMaterialStatusLogMapper fdMaterialStatusLogMapper;

    @Autowired
    private FdMaterialChangeLogMapper fdMaterialChangeLogMapper;

    @Autowired
    private FdMaterialHisChargeBindMapper fdMaterialHisChargeBindMapper;

    @Autowired
    private HisChargeItemMirrorMapper hisChargeItemMirrorMapper;

    @Autowired
    private HisPatientChargeMirrorUnifiedMapper hisPatientChargeMirrorUnifiedMapper;

    @Autowired
    @Qualifier("threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Autowired
    private IFdFocus18Service fdFocus18Service;

    private static final Logger log = LoggerFactory.getLogger(FdMaterialServiceImpl.class);

    /** 新增：仅耗材名称必填 */
    private void validateMaterialForInsert(FdMaterial m)
    {
        if (m == null)
        {
            throw new ServiceException("参数不能为空");
        }
        if (StringUtils.isEmpty(StringUtils.trim(m.getName())))
        {
            throw new ServiceException("耗材名称不能为空");
        }
        if (m.getStoreroomId() == null)
        {
            throw new ServiceException("新增产品档案必须选择库房分类");
        }
        if (m.getFinanceCategoryId() == null)
        {
            throw new ServiceException("新增产品档案必须选择财务分类");
        }
        normalizeIsWay(m);
    }

    /** 修改：仅耗材名称必填 */
    private void validateMaterialForUpdate(FdMaterial m)
    {
        if (m == null || m.getId() == null)
        {
            throw new ServiceException("参数无效");
        }
        if (StringUtils.isEmpty(StringUtils.trim(m.getName())))
        {
            throw new ServiceException("耗材名称不能为空");
        }
        normalizeIsWay(m);
    }

    /**
     * 储存方式：支持自由文本（库字段 varchar(100)）。
     * 短别名「常温」「冷链」仍归一为历史码值 1/2，便于列表字典翻译。
     */
    private void normalizeIsWay(FdMaterial m)
    {
        if (m == null || StringUtils.isEmpty(m.getIsWay()))
        {
            return;
        }
        String v = m.getIsWay().trim();
        if ("常温".equals(v))
        {
            v = "1";
        }
        else if ("冷链".equals(v))
        {
            v = "2";
        }
        if (v.length() > 100)
        {
            throw new ServiceException("储存方式过长（最多100个字符）");
        }
        m.setIsWay(v);
    }

    /** UDI 维护：去除中英文括号，便于与扫码/库存检索一致 */
    private void sanitizeUdiNo(FdMaterial m)
    {
        if (m == null || m.getUdiNo() == null)
        {
            return;
        }
        String s = m.getUdiNo()
                .replace("（", "")
                .replace("）", "")
                .replace("(", "")
                .replace(")", "")
                .trim();
        m.setUdiNo(s.isEmpty() ? null : s);
    }

    /** 产品档案字段中文名（用于变更记录） */
    private static final Map<String, String> MATERIAL_FIELD_LABELS = new LinkedHashMap<>();
    static {
        MATERIAL_FIELD_LABELS.put("code", "耗材编码");
        MATERIAL_FIELD_LABELS.put("name", "耗材名称");
        MATERIAL_FIELD_LABELS.put("referredName", "名称简码");
        MATERIAL_FIELD_LABELS.put("supplierId", "供应商");
        MATERIAL_FIELD_LABELS.put("speci", "规格");
        MATERIAL_FIELD_LABELS.put("model", "型号");
        MATERIAL_FIELD_LABELS.put("price", "价格");
        MATERIAL_FIELD_LABELS.put("useName", "通用名称");
        MATERIAL_FIELD_LABELS.put("factoryId", "生产厂家");
        MATERIAL_FIELD_LABELS.put("storeroomId", "库房分类");
        MATERIAL_FIELD_LABELS.put("financeCategoryId", "财务分类");
        MATERIAL_FIELD_LABELS.put("unitId", "单位");
        MATERIAL_FIELD_LABELS.put("registerName", "注册证名称");
        MATERIAL_FIELD_LABELS.put("registerNo", "注册证件号");
        MATERIAL_FIELD_LABELS.put("medicalName", "医保名称");
        MATERIAL_FIELD_LABELS.put("medicalNo", "医保编码");
        MATERIAL_FIELD_LABELS.put("periodDate", "有效期");
        MATERIAL_FIELD_LABELS.put("successfulType", "招标类别");
        MATERIAL_FIELD_LABELS.put("successfulNo", "中标号");
        MATERIAL_FIELD_LABELS.put("successfulPrice", "中标价格");
        MATERIAL_FIELD_LABELS.put("salePrice", "销售价");
        MATERIAL_FIELD_LABELS.put("packageSpeci", "包装规格");
        MATERIAL_FIELD_LABELS.put("producer", "产地");
        MATERIAL_FIELD_LABELS.put("materialLevel", "耗材级别");
        MATERIAL_FIELD_LABELS.put("registerLevel", "注册证级别");
        MATERIAL_FIELD_LABELS.put("riskLevel", "风险级别");
        MATERIAL_FIELD_LABELS.put("firstaidLevel", "急救类型");
        MATERIAL_FIELD_LABELS.put("doctorLevel", "医用级别");
        MATERIAL_FIELD_LABELS.put("brand", "品牌");
        MATERIAL_FIELD_LABELS.put("useto", "用途");
        MATERIAL_FIELD_LABELS.put("quality", "材质");
        MATERIAL_FIELD_LABELS.put("function", "功能");
        MATERIAL_FIELD_LABELS.put("isWay", "储存方式");
        MATERIAL_FIELD_LABELS.put("udiNo", "UDI码");
        MATERIAL_FIELD_LABELS.put("permitNo", "许可证编号");
        MATERIAL_FIELD_LABELS.put("countryNo", "国家编码");
        MATERIAL_FIELD_LABELS.put("countryName", "国家医保名称");
        MATERIAL_FIELD_LABELS.put("description", "商品说明");
        MATERIAL_FIELD_LABELS.put("isUse", "使用状态");
        MATERIAL_FIELD_LABELS.put("isProcure", "带量采购");
        MATERIAL_FIELD_LABELS.put("jcTypeId", "集采类型");
        MATERIAL_FIELD_LABELS.put("isMonitor", "重点监测");
        MATERIAL_FIELD_LABELS.put("isGz", "是否高值");
        MATERIAL_FIELD_LABELS.put("isFollow", "是否跟台");
        MATERIAL_FIELD_LABELS.put("isBilling", "是否计费");
        MATERIAL_FIELD_LABELS.put("isTemporaryPurchase", "是否临购");
        MATERIAL_FIELD_LABELS.put("isServiceFee", "是否服务费");
        MATERIAL_FIELD_LABELS.put("isSunshineProcurement", "是否阳采");
        MATERIAL_FIELD_LABELS.put("locationId", "货位");
        MATERIAL_FIELD_LABELS.put("hisId", "第三方系统产品档案ID");
        MATERIAL_FIELD_LABELS.put("selectionReason", "入选原因");
        MATERIAL_FIELD_LABELS.put("focus18Category", "18类-耗材类别");
        MATERIAL_FIELD_LABELS.put("focus18ClassCode", "18类-耗材分类代码");
        MATERIAL_FIELD_LABELS.put("focus18Level1", "18类-一级分类");
        MATERIAL_FIELD_LABELS.put("focus18Level2", "18类-二级分类");
        MATERIAL_FIELD_LABELS.put("focus18Level3", "18类-三级分类");
        MATERIAL_FIELD_LABELS.put("focus18GenericCode", "18类-通用名代码");
        MATERIAL_FIELD_LABELS.put("focus18MedicalGenericName", "18类-医保通用名");
        MATERIAL_FIELD_LABELS.put("focus18MaterialCode", "18类-材质代码");
        MATERIAL_FIELD_LABELS.put("focus18Material", "18类-材质");
        MATERIAL_FIELD_LABELS.put("focus18FeatureCode", "18类-特征代码");
        MATERIAL_FIELD_LABELS.put("focus18FeatureParam", "18类-特征参数");
    }

    /**
     * 查询耗材产品
     *
     * @param id 耗材产品主键
     * @return 耗材产品
     */
    @Override
    public FdMaterial selectFdMaterialById(Long id)
    {
        FdMaterial m = fdMaterialMapper.selectFdMaterialById(id);
        if (m != null) {
            SecurityUtils.ensureTenantAccess(m.getTenantId());
        }
        return m;
    }

    @Override
    public FdMaterial getByMainBarcode(String mainBarcode) {
        if (StringUtils.isEmpty(mainBarcode)) {
            return null;
        }
        return fdMaterialMapper.selectFdMaterialByMainBarcode(mainBarcode.trim());
    }

    /**
     * 查询耗材产品列表
     *
     * @param fdMaterial 耗材产品
     * @return 耗材产品
     */
    @Override
    @DataSource(DataSourceType.MASTER)
    public List<FdMaterial> selectFdMaterialList(FdMaterial fdMaterial)
    {
        if (fdMaterial != null && StringUtils.isEmpty(fdMaterial.getTenantId())) {
            String tid = SecurityUtils.requiredScopedTenantIdForSql();
            if (StringUtils.isNotEmpty(tid)) {
                fdMaterial.setTenantId(tid);
            }
        }
        normalizeMaterialListNameFilters(fdMaterial);
        return fdMaterialMapper.selectFdMaterialList(fdMaterial);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public long countFdMaterialList(FdMaterial fdMaterial)
    {
        if (fdMaterial != null && StringUtils.isEmpty(fdMaterial.getTenantId())) {
            String tid = SecurityUtils.requiredScopedTenantIdForSql();
            if (StringUtils.isNotEmpty(tid)) {
                fdMaterial.setTenantId(tid);
            }
        }
        normalizeMaterialListNameFilters(fdMaterial);
        return fdMaterialMapper.countFdMaterialList(fdMaterial != null ? fdMaterial : new FdMaterial());
    }

    /**
     * 列表名称条件规范化：中文/混合走 name；纯字母走 nameSearch（简码首尾包含模糊），并转义 LIKE 通配符。
     * 兼容旧前端/缓存包只传 name=xsy：纯字母 name 自动升为 nameSearch，避免走名称分支后条件形同未筛选或刷屏。
     */
    private void normalizeMaterialListNameFilters(FdMaterial fdMaterial)
    {
        if (fdMaterial == null)
        {
            return;
        }
        String nName = com.spd.common.utils.MaterialSearchKeywordUtils.normalize(fdMaterial.getName());
        String nSearch = com.spd.common.utils.MaterialSearchKeywordUtils.normalize(fdMaterial.getNameSearch());

        // 纯字母 name → nameSearch（兼容只传 name=xsy）
        if (com.spd.common.utils.MaterialSearchKeywordUtils.isLetterOnly(nName) && StringUtils.isEmpty(nSearch))
        {
            nSearch = nName.toUpperCase();
            nName = null;
        }
        // 中文 name 与 nameSearch 同时存在：丢弃 nameSearch，避免「稀释液」误扩到简码含 XSY
        // 若 name 也是纯字母且同时带了 nameSearch：以字母简码为准
        if (StringUtils.isNotEmpty(nName) && StringUtils.isNotEmpty(nSearch))
        {
            if (com.spd.common.utils.MaterialSearchKeywordUtils.isLetterOnly(nName))
            {
                nSearch = nName.toUpperCase();
                nName = null;
            }
            else
            {
                nSearch = null;
            }
        }

        if (StringUtils.isEmpty(nName))
        {
            fdMaterial.setName(null);
        }
        else
        {
            fdMaterial.setName(com.spd.common.utils.MaterialSearchKeywordUtils.escapeLike(nName));
        }
        if (StringUtils.isEmpty(nSearch))
        {
            fdMaterial.setNameSearch(null);
        }
        else
        {
            fdMaterial.setNameSearch(com.spd.common.utils.MaterialSearchKeywordUtils.escapeLike(nSearch.toUpperCase()));
        }
    }

    /**
     * 新增耗材产品
     *
     * @param fdMaterial 耗材产品
     * @return 结果
     */
    @Override
    public int insertFdMaterial(FdMaterial fdMaterial)
    {
        sanitizeUdiNo(fdMaterial);
        validateMaterialForInsert(fdMaterial);
        if (StringUtils.isEmpty(fdMaterial.getTenantId())) {
            String tid = SecurityUtils.requiredScopedTenantIdForSql();
            if (StringUtils.isNotEmpty(tid)) {
                fdMaterial.setTenantId(tid);
            }
        }
        validateHsThirdHighValueRule(fdMaterial.getTenantId(), fdMaterial.getFinanceCategoryId(), fdMaterial.getIsGz());
        applyHsThirdMaterialRulesOnInsert(fdMaterial);
        // 未手工维护编码：仅在落库前生成（校验失败/取消保存不会占号）
        if (StringUtils.isEmpty(StringUtils.trim(fdMaterial.getCode())))
        {
            fdMaterial.setCode(generateMaterialCode());
        }
        applyFocus18FromMedicalNo(fdMaterial);
        if (StringUtils.isNotEmpty(fdMaterial.getCode()))
        {
            FdMaterial exist = fdMaterialMapper.selectFdMaterialByTenantAndCode(fdMaterial.getTenantId(), fdMaterial.getCode());
            if (exist != null)
            {
                throw new ServiceException("耗材编码已存在：" + fdMaterial.getCode());
            }
        }
        fdMaterial.setCreateTime(DateUtils.getNowDate());
        if (StringUtils.isEmpty(fdMaterial.getCreateBy()) && StringUtils.isNotEmpty(SecurityUtils.getUserIdStr())) {
            fdMaterial.setCreateBy(SecurityUtils.getUserIdStr());
            fdMaterial.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        }
        // 高低值以收费项手工维护为准：新增档案不静默回写收费项标志
        return fdMaterialMapper.insertFdMaterial(fdMaterial);
    }

    /**
     * 医保编码前 15 位匹配 18 类重点耗材「耗材分类代码」，命中则回填产品上的 18 类字段。
     */
    private void applyFocus18FromMedicalNo(FdMaterial m)
    {
        if (m == null || StringUtils.isEmpty(m.getMedicalNo()))
        {
            return;
        }
        FdFocus18 hit = fdFocus18Service.matchByMedicalNo(m.getMedicalNo());
        if (hit == null)
        {
            return;
        }
        m.setFocus18Category(hit.getCategory());
        m.setFocus18ClassCode(hit.getClassCode());
        m.setFocus18Level1(hit.getLevel1());
        m.setFocus18Level2(hit.getLevel2());
        m.setFocus18Level3(hit.getLevel3());
        m.setFocus18GenericCode(hit.getGenericCode());
        m.setFocus18MedicalGenericName(hit.getMedicalGenericName());
        m.setFocus18MaterialCode(hit.getMaterialCode());
        m.setFocus18Material(hit.getMaterial());
        m.setFocus18FeatureCode(hit.getFeatureCode());
        m.setFocus18FeatureParam(hit.getFeatureParam());
    }

    /**
     * 衡水市第三人民医院：新增产品档案时必须选择库房分类，且特定分类使用前缀编码规则。
     */
    private void applyHsThirdMaterialRulesOnInsert(FdMaterial m)
    {
        if (m == null || !HS_THIRD_CUSTOMER_ID.equals(m.getTenantId()))
        {
            return;
        }
        if (m.getStoreroomId() == null)
        {
            throw new ServiceException("新增产品档案必须选择库房分类");
        }
        FdWarehouseCategory wc = fdWarehouseCategoryMapper.selectFdWarehouseCategoryByWarehouseCategoryId(m.getStoreroomId());
        if (wc == null)
        {
            throw new ServiceException("库房分类不存在或无权限访问");
        }
        String prefix = resolveHsCodePrefix(wc.getWarehouseCategoryName());
        String manualCode = StringUtils.trim(m.getCode());
        // 手工维护了编码：校验分类前缀规则后保留，唯一性由 insert 统一校验
        if (StringUtils.isNotEmpty(manualCode))
        {
            if (StringUtils.isNotEmpty(prefix) && !manualCode.toUpperCase().matches("^" + prefix + "\\d{5}$"))
            {
                throw new ServiceException("当前库房分类编码规则为：" + prefix + "+5位数字（如 " + prefix + "00001）");
            }
            m.setCode(manualCode);
            return;
        }
        // 未手工维护：按分类前缀自动生成；未命中特殊分类时回退通用6位编码
        if (StringUtils.isEmpty(prefix))
        {
            m.setCode(generateMaterialCode());
            return;
        }
        m.setCode(generateHsCodeByPrefix(prefix, m.getTenantId()));
    }

    private String resolveHsCodePrefix(String warehouseCategoryName)
    {
        if (StringUtils.isEmpty(warehouseCategoryName))
        {
            return null;
        }
        String n = warehouseCategoryName.trim();
        if (n.contains("高值耗材"))
        {
            return HS_PREFIX_GZ;
        }
        if (n.contains("低值耗材"))
        {
            return HS_PREFIX_DZ;
        }
        if (n.contains("检验试剂"))
        {
            return HS_PREFIX_SJ;
        }
        return null;
    }

    /**
     * 新增导入空编码：按租户规则生成，并避开库内已有 + 本批已分配编码。
     */
    private String allocateUniqueCodeForImportAdd(FdMaterial seed, String tenantId, Set<String> allocatedCodes)
    {
        FdMaterial probe = new FdMaterial();
        probe.setTenantId(tenantId);
        probe.setStoreroomId(seed != null ? seed.getStoreroomId() : null);
        probe.setCode(null);
        applyHsThirdMaterialRulesOnInsert(probe);
        if (StringUtils.isEmpty(StringUtils.trim(probe.getCode())))
        {
            probe.setCode(generateMaterialCode());
        }
        String code = StringUtils.trim(probe.getCode());
        for (int i = 0; i < 100; i++)
        {
            if (StringUtils.isNotEmpty(code)
                && (allocatedCodes == null || !allocatedCodes.contains(code))
                && fdMaterialMapper.selectFdMaterialByTenantAndCode(tenantId, code) == null)
            {
                return code;
            }
            if (code != null && code.matches("^(GZ|DZ|SJ)\\d{5}$"))
            {
                String pfx = code.substring(0, 2);
                int num = Integer.parseInt(code.substring(2)) + 1;
                if (num > 99999)
                {
                    throw new ServiceException("编码已达上限，无法继续生成：" + pfx);
                }
                code = pfx + String.format("%05d", num);
            }
            else if (code != null && code.matches("^\\d{6}$"))
            {
                int num = Integer.parseInt(code) + 1;
                if (num > 999999)
                {
                    num = 100000;
                }
                code = String.format("%06d", num);
            }
            else
            {
                probe.setCode(null);
                applyHsThirdMaterialRulesOnInsert(probe);
                code = StringUtils.isEmpty(StringUtils.trim(probe.getCode()))
                    ? generateMaterialCode()
                    : StringUtils.trim(probe.getCode());
            }
        }
        throw new ServiceException("自动生成产品编码失败，请稍后重试");
    }

    private String generateHsCodeByPrefix(String prefix, String tenantId)
    {
        // 禁止走列表查询：易受 PageHelper 分页污染，且默认排除停用，会导致 max 偏小后从 00001 起连续撞号
        com.github.pagehelper.PageHelper.clearPage();
        Integer maxObj = fdMaterialMapper.selectMaxHsPrefixCodeNum(tenantId, prefix);
        int max = maxObj == null ? 0 : maxObj.intValue();
        int next = max + 1;
        if (next > 99999)
        {
            throw new ServiceException("编码已达上限，无法继续生成：" + prefix);
        }
        String candidate = prefix + String.format("%05d", next);
        // 并发/空洞时少量避让；正常路径 max+1 即空闲
        for (int i = 0; i < 50; i++)
        {
            if (fdMaterialMapper.selectFdMaterialByTenantAndCode(tenantId, candidate) == null)
            {
                return candidate;
            }
            next++;
            if (next > 99999)
            {
                throw new ServiceException("编码已达上限，无法继续生成：" + prefix);
            }
            candidate = prefix + String.format("%05d", next);
        }
        throw new ServiceException("自动生成耗材编码失败，请稍后重试");
    }

    @Override
    public String previewNextMaterialCode(Long storeroomId)
    {
        String tenantId = SecurityUtils.requiredScopedTenantIdForSql();
        if (HS_THIRD_CUSTOMER_ID.equals(tenantId))
        {
            if (storeroomId == null)
            {
                throw new ServiceException("请先选择库房分类后再生成产品编码");
            }
            FdWarehouseCategory wc = fdWarehouseCategoryMapper.selectFdWarehouseCategoryByWarehouseCategoryId(storeroomId);
            if (wc == null)
            {
                throw new ServiceException("库房分类不存在或无权限访问");
            }
            String prefix = resolveHsCodePrefix(wc.getWarehouseCategoryName());
            if (StringUtils.isNotEmpty(prefix))
            {
                return generateHsCodeByPrefix(prefix, tenantId);
            }
        }
        return generateMaterialCode();
    }

    /**
     * 修改耗材产品（含启用/停用原因写入状态记录、字段变更写入变更记录）
     *
     * @param fdMaterial 耗材产品（可带 statusChangeReason 表示启用/停用原因）
     * @return 结果
     */
    @Override
    public int updateFdMaterial(FdMaterial fdMaterial)
    {
        FdMaterial oldMaterial = fdMaterial != null && fdMaterial.getId() != null
            ? fdMaterialMapper.selectFdMaterialById(fdMaterial.getId())
            : null;
        if (oldMaterial != null)
        {
            applyZqTcmLimitedMaterialUpdate(fdMaterial, oldMaterial);
        }
        sanitizeUdiNo(fdMaterial);
        validateMaterialForUpdate(fdMaterial);
        applyFocus18FromMedicalNo(fdMaterial);
        Date now = DateUtils.getNowDate();
        fdMaterial.setUpdateTime(now);
        String operator = SecurityUtils.getUserIdStr();
        if (operator == null) {
            operator = fdMaterial.getUpdateBy() != null ? fdMaterial.getUpdateBy() : "";
        }
        if (oldMaterial != null) {
            Long effectiveFinanceCategoryId = fdMaterial.getFinanceCategoryId() != null ? fdMaterial.getFinanceCategoryId() : oldMaterial.getFinanceCategoryId();
            String effectiveIsGz = StringUtils.isNotEmpty(fdMaterial.getIsGz()) ? fdMaterial.getIsGz() : oldMaterial.getIsGz();
            validateHsThirdHighValueRule(oldMaterial.getTenantId(), effectiveFinanceCategoryId, effectiveIsGz);
            // 使用状态变更：记录启用/停用流水
            if (fdMaterial.getIsUse() != null && !fdMaterial.getIsUse().equals(oldMaterial.getIsUse())
                    && StringUtils.isNotEmpty(fdMaterial.getStatusChangeReason())) {
                FdMaterialStatusLog statusLog = new FdMaterialStatusLog();
                statusLog.setId(UUID7.generateUUID7());
                statusLog.setMaterialId(fdMaterial.getId());
                statusLog.setAction("1".equals(fdMaterial.getIsUse()) ? "enable" : "disable");
                statusLog.setActionTime(now);
                statusLog.setOperator(operator);
                statusLog.setReason(fdMaterial.getStatusChangeReason());
                fdMaterialStatusLogMapper.insert(statusLog);
            }
            // 字段变更记录
            saveChangeLogs(fdMaterial.getId(), oldMaterial, fdMaterial, now, operator);
        }
        int rows = fdMaterialMapper.updateFdMaterial(fdMaterial);
        // 高低值以收费项手工维护为准：档案保存不再静默回写 his_charge_item_mirror.value_level
        return rows;
    }

    /**
     * 显式「档案同步到收费项」工具：按收费编码汇总档案 is_gz 后写收费项，并仅刷新 PENDING 统一镜像。
     * 档案日常增改/绑定不再调用（避免覆盖手工标志）。
     */
    private void syncHisChargeItemValueLevelFromMaterial(FdMaterial before, FdMaterial after)
    {
        if (after == null)
        {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(after.getTenantId())
            ? after.getTenantId()
            : (before != null ? before.getTenantId() : null);
        if (!HS_THIRD_CUSTOMER_ID.equals(tenantId))
        {
            return;
        }
        String afterCid = StringUtils.trimToNull(after.getHisChargeItemId());
        String beforeCid = before != null ? StringUtils.trimToNull(before.getHisChargeItemId()) : null;
        if (StringUtils.isNotEmpty(afterCid))
        {
            refreshChargeItemValueLevelByMaterials(tenantId, afterCid, after.getId());
        }
        if (StringUtils.isNotEmpty(beforeCid) && !beforeCid.equals(afterCid))
        {
            refreshChargeItemValueLevelByMaterials(tenantId, beforeCid, after.getId());
        }
    }

    /** 按收费编码查库汇总 is_gz 后写镜像（仅显式同步接口；统一计费只刷 PENDING） */
    private void refreshChargeItemValueLevelByMaterials(String tenantId, String chargeItemId, Long materialIdForLog)
    {
        String cid = StringUtils.trimToNull(chargeItemId);
        if (StringUtils.isEmpty(tenantId) || cid == null)
        {
            return;
        }
        String valueLevel = HisMirrorValueLevelSupport.resolveFromMaterial(fdMaterialMapper, tenantId, cid);
        try
        {
            hisChargeItemMirrorMapper.updateValueLevel(tenantId, cid, valueLevel);
            HisMirrorValueLevelSupport.invalidateChargeItemLevelCache(tenantId, cid);
            scheduleRefreshUnifiedValueLevel(tenantId, cid, valueLevel);
        }
        catch (Exception e)
        {
            log.warn("同步收费项目高低值失败 materialId={} chargeItemId={} err={}",
                materialIdForLog, cid, e.toString());
        }
    }

    private void scheduleRefreshUnifiedValueLevel(String tenantId, String chargeItemId, String valueLevel)
    {
        String cid = StringUtils.trimToNull(chargeItemId);
        if (StringUtils.isEmpty(tenantId) || cid == null || StringUtils.isEmpty(valueLevel))
        {
            return;
        }
        Map<String, String> one = new LinkedHashMap<>();
        one.put(cid, valueLevel);
        scheduleRefreshUnifiedValueLevels(tenantId, one);
    }

    @Override
    public int recalcPendingUnifiedValueLevels(String tenantId)
    {
        if (StringUtils.isEmpty(tenantId))
        {
            return 0;
        }
        return hisPatientChargeMirrorUnifiedMapper.refreshAllValueLevelsForTenant(tenantId);
    }

    @Override
    public int refreshPendingUnifiedValueLevelNow(String tenantId, String chargeItemId, String valueLevel)
    {
        String cid = StringUtils.trimToNull(chargeItemId);
        String level = StringUtils.trimToNull(valueLevel);
        if (StringUtils.isEmpty(tenantId) || cid == null || level == null)
        {
            return 0;
        }
        return hisPatientChargeMirrorUnifiedMapper.refreshValueLevelByChargeItemId(tenantId, cid, level);
    }

    /**
     * 异步按收费编码刷新统一计费镜像 value_level（仅 PENDING；请求内不刷大表）。
     */
    @Override
    public void scheduleRefreshUnifiedValueLevels(String tenantId, Map<String, String> chargeItemToLevel)
    {
        if (StringUtils.isEmpty(tenantId) || chargeItemToLevel == null || chargeItemToLevel.isEmpty())
        {
            return;
        }
        final Map<String, String> snapshot = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : chargeItemToLevel.entrySet())
        {
            if (e == null)
            {
                continue;
            }
            String cid = StringUtils.trimToNull(e.getKey());
            String level = StringUtils.trimToNull(e.getValue());
            if (cid == null || level == null)
            {
                continue;
            }
            snapshot.put(cid, level);
        }
        if (snapshot.isEmpty())
        {
            return;
        }
        // 仅刷 PENDING_CONSUME（mapper 内限制）；已核销/已退费冻结
        Runnable task = () -> {
            for (Map.Entry<String, String> e : snapshot.entrySet())
            {
                try
                {
                    int n = hisPatientChargeMirrorUnifiedMapper.refreshValueLevelByChargeItemId(
                        tenantId, e.getKey(), e.getValue());
                    if (n <= 0)
                    {
                        log.info("异步刷新计费镜像高低值：无待核销匹配行 tenantId={} chargeItemId={} valueLevel={}",
                            tenantId, e.getKey(), e.getValue());
                    }
                }
                catch (Exception ex)
                {
                    log.warn("异步刷新计费镜像高低值失败 tenantId={} chargeItemId={} err={}",
                        tenantId, e.getKey(), ex.toString());
                }
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive())
        {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization()
            {
                @Override
                public void afterCommit()
                {
                    threadPoolTaskExecutor.execute(task);
                }
            });
            return;
        }
        threadPoolTaskExecutor.execute(task);
    }

    @Override
    public int bindMaterialHisChargeItem(Long materialId, String chargeItemId)
    {
        if (materialId == null)
        {
            throw new ServiceException("耗材产品ID不能为空");
        }
        String cid = StringUtils.trimToNull(chargeItemId);
        if (cid == null)
        {
            throw new ServiceException("chargeItemId 不能为空");
        }
        FdMaterial material = fdMaterialMapper.selectFdMaterialById(materialId);
        if (material == null)
        {
            throw new ServiceException("耗材产品不存在");
        }
        SecurityUtils.ensureTenantAccess(material.getTenantId());
        if (!HS_THIRD_CUSTOMER_ID.equals(material.getTenantId()))
        {
            throw new ServiceException("当前租户未启用 HIS 收费项目对照");
        }
        // 只写对照字段；高低值不因绑定静默改写（手工维护收费项为准）
        String operator = SecurityUtils.getUserIdStr();
        String oldCid = StringUtils.trimToNull(material.getHisChargeItemId());
        int rows = fdMaterialMapper.bindHisChargeItemIdByMaterialId(materialId, cid, operator);
        if (rows > 0)
        {
            recordMaterialHisChargeBindChange(material.getTenantId(), materialId, oldCid, cid, operator);
        }
        return rows;
    }

    @Override
    public int clearMaterialHisChargeItem(Long materialId)
    {
        if (materialId == null)
        {
            throw new ServiceException("耗材产品ID不能为空");
        }
        FdMaterial material = fdMaterialMapper.selectFdMaterialById(materialId);
        if (material == null)
        {
            throw new ServiceException("耗材产品不存在");
        }
        SecurityUtils.ensureTenantAccess(material.getTenantId());
        String oldChargeItemId = StringUtils.trimToNull(material.getHisChargeItemId());
        String operator = SecurityUtils.getUserIdStr();
        int rows = fdMaterialMapper.clearHisChargeItemIdByMaterialId(materialId, operator);
        if (rows > 0 && oldChargeItemId != null)
        {
            recordMaterialHisChargeBindChange(material.getTenantId(), materialId, oldChargeItemId, null, operator);
        }
        // 解绑后按剩余对照档案重算该收费编码高低值，避免统一镜像仍停在高值/低值旧值
        if (rows > 0 && HS_THIRD_CUSTOMER_ID.equals(material.getTenantId()) && oldChargeItemId != null)
        {
            refreshChargeItemValueLevelByMaterials(material.getTenantId(), oldChargeItemId, materialId);
        }
        return rows;
    }

    @Override
    public List<FdMaterialHisChargeBind> listMaterialHisChargeBinds(Long materialId, String chargeItemId,
        Boolean currentOnly, String materialKeyword, String chargeKeyword)
    {
        String tenantId = SecurityUtils.getCustomerId();
        return fdMaterialHisChargeBindMapper.selectList(tenantId, materialId,
            StringUtils.trimToNull(chargeItemId), currentOnly,
            StringUtils.trimToNull(materialKeyword), StringUtils.trimToNull(chargeKeyword));
    }

    /** 绑定/解绑写履历：结束开放行后，新收费项非空则开新开放行 */
    private void recordMaterialHisChargeBindChange(String tenantId, Long materialId, String oldChargeItemId,
        String newChargeItemId, String operator)
    {
        if (StringUtils.isEmpty(tenantId) || materialId == null)
        {
            return;
        }
        String oldCid = StringUtils.trimToNull(oldChargeItemId);
        String newCid = StringUtils.trimToNull(newChargeItemId);
        if (oldCid != null && oldCid.equals(newCid))
        {
            return;
        }
        Date now = DateUtils.getNowDate();
        fdMaterialHisChargeBindMapper.closeOpenByMaterialId(tenantId, materialId, now, operator);
        if (newCid == null)
        {
            return;
        }
        FdMaterialHisChargeBind row = new FdMaterialHisChargeBind();
        row.setId(UUID7.generateUUID7());
        row.setTenantId(tenantId);
        row.setMaterialId(materialId);
        row.setChargeItemId(newCid);
        row.setEffectiveFrom(now);
        row.setEffectiveTo(null);
        row.setBindBy(operator);
        row.setCreateTime(now);
        row.setUpdateTime(now);
        fdMaterialHisChargeBindMapper.insert(row);
    }

    private static boolean isZqTcmTenant(String tenantId)
    {
        return ZQ_TCM_CUSTOMER_ID.equals(tenantId);
    }

    /**
     * 枣强县中医院：修改产品档案时仅应用财务分类、生产厂家、供应商、单价，其余字段保持库内原值。
     */
    private void applyZqTcmLimitedMaterialUpdate(FdMaterial incoming, FdMaterial old)
    {
        if (incoming == null || old == null || !isZqTcmTenant(old.getTenantId()))
        {
            return;
        }
        Long id = incoming.getId();
        Long financeCategoryId = incoming.getFinanceCategoryId();
        Long factoryId = incoming.getFactoryId();
        Long supplierId = incoming.getSupplierId();
        java.math.BigDecimal price = incoming.getPrice();
        BeanUtils.copyProperties(old, incoming);
        incoming.setId(id);
        incoming.setFinanceCategoryId(financeCategoryId);
        incoming.setFactoryId(factoryId);
        incoming.setSupplierId(supplierId);
        incoming.setPrice(price);
    }

    private void assertZqTcmMaterialBulkUpdateAllowed()
    {
        if (isZqTcmTenant(SecurityUtils.getCustomerId()))
        {
            throw new ServiceException("枣强县中医院暂仅支持逐条修改产品档案的财务分类、生产厂家、供应商与单价");
        }
    }

    /**
     * 衡水三院：财务分类为高值耗材时，必须勾选高值标志。
     */
    private void validateHsThirdHighValueRule(String tenantId, Long financeCategoryId, String isGz)
    {
        if (!HS_THIRD_CUSTOMER_ID.equals(tenantId) || financeCategoryId == null)
        {
            return;
        }
        FdFinanceCategory fc = fdFinanceCategoryMapper.selectFdFinanceCategoryByFinanceCategoryId(financeCategoryId);
        if (fc == null || StringUtils.isEmpty(fc.getFinanceCategoryName()))
        {
            return;
        }
        if (fc.getFinanceCategoryName().contains("高值耗材") && !"1".equals(String.valueOf(isGz)))
        {
            throw new ServiceException("财务分类为高值耗材时，必须勾选高值标志");
        }
    }

    /**
     * 产品档案停用：更新为停用并记录停用时间、停用人、停用原因
     */
    @Override
    public void disableMaterial(Long materialId, String reason) {
        if (materialId == null) {
            throw new ServiceException("产品档案ID不能为空");
        }
        FdMaterial material = fdMaterialMapper.selectFdMaterialById(materialId);
        if (material == null) {
            throw new ServiceException("产品档案不存在");
        }
        material.setIsUse("2");
        material.setUpdateTime(DateUtils.getNowDate());
        material.setUpdateBy(SecurityUtils.getUserIdStr());
            material.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        fdMaterialMapper.updateFdMaterial(material);
        FdMaterialStatusLog logRecord = new FdMaterialStatusLog();
        logRecord.setId(UUID7.generateUUID7());
        logRecord.setMaterialId(materialId);
        logRecord.setAction("disable");
        logRecord.setActionTime(DateUtils.getNowDate());
        logRecord.setOperator(SecurityUtils.getUserIdStr());
        logRecord.setReason(reason);
        fdMaterialStatusLogMapper.insert(logRecord);
    }

    /**
     * 产品档案启用：更新为启用并记录启用时间、启用人、启用原因
     */
    @Override
    public void enableMaterial(Long materialId, String reason) {
        if (materialId == null) {
            throw new ServiceException("产品档案ID不能为空");
        }
        FdMaterial material = fdMaterialMapper.selectFdMaterialById(materialId);
        if (material == null) {
            throw new ServiceException("产品档案不存在");
        }
        material.setIsUse("1");
        material.setUpdateTime(DateUtils.getNowDate());
        material.setUpdateBy(SecurityUtils.getUserIdStr());
            material.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        fdMaterialMapper.updateFdMaterial(material);
        FdMaterialStatusLog logRecord = new FdMaterialStatusLog();
        logRecord.setId(UUID7.generateUUID7());
        logRecord.setMaterialId(materialId);
        logRecord.setAction("enable");
        logRecord.setActionTime(DateUtils.getNowDate());
        logRecord.setOperator(SecurityUtils.getUserIdStr());
        logRecord.setReason(reason);
        fdMaterialStatusLogMapper.insert(logRecord);
    }

    @Override
    public List<FdMaterialStatusLog> listStatusLogByMaterialId(Long materialId) {
        if (materialId == null) {
            return new ArrayList<>();
        }
        return fdMaterialStatusLogMapper.selectByMaterialId(materialId);
    }

    @Override
    public List<FdMaterialChangeLog> listChangeLogByMaterialId(Long materialId) {
        if (materialId == null) {
            return new ArrayList<>();
        }
        return fdMaterialChangeLogMapper.selectByMaterialId(materialId);
    }

    @Override
    public List<MaterialTimelineVo> getMaterialTimeline(Long materialId) {
        if (materialId == null) {
            return new ArrayList<>();
        }
        List<MaterialTimelineVo> list = new ArrayList<>();
        for (FdMaterialStatusLog s : fdMaterialStatusLogMapper.selectByMaterialId(materialId)) {
            MaterialTimelineVo vo = new MaterialTimelineVo();
            vo.setEventTime(s.getActionTime());
            vo.setType(s.getAction());
            vo.setOperator(s.getOperator());
            vo.setTitle("enable".equals(s.getAction()) ? "启用" : "停用");
            vo.setDescription(StringUtils.isNotEmpty(s.getReason()) ? s.getReason() : "");
            list.add(vo);
        }
        List<FdMaterialChangeLog> changeLogs = fdMaterialChangeLogMapper.selectByMaterialId(materialId);
        Map<String, List<FdMaterialChangeLog>> byTime = changeLogs.stream()
                .collect(Collectors.groupingBy(c -> (c.getChangeTime() != null ? c.getChangeTime().getTime() : 0) + "_" + (c.getOperator() != null ? c.getOperator() : "")));
        for (List<FdMaterialChangeLog> group : byTime.values()) {
            if (group.isEmpty()) continue;
            FdMaterialChangeLog first = group.get(0);
            MaterialTimelineVo vo = new MaterialTimelineVo();
            vo.setEventTime(first.getChangeTime());
            vo.setType("change");
            vo.setOperator(first.getOperator());
            String fields = group.stream()
                    .map(FdMaterialChangeLog::getFieldLabel)
                    .filter(StringUtils::isNotEmpty)
                    .distinct()
                    .collect(Collectors.joining("、"));
            vo.setTitle("字段变更");
            vo.setDescription(fields.isEmpty() ? "若干字段" : fields);
            list.add(vo);
        }
        list.sort(Comparator.comparing(MaterialTimelineVo::getEventTime, Comparator.nullsLast(Comparator.reverseOrder())));
        return list;
    }

    @Override
    public List<Map<String, Object>> listInboundSuppliers(Long materialId) {
        if (materialId == null) {
            return new ArrayList<>();
        }
        return stkIoBillMapper.selectMaterialInboundSuppliers(materialId);
    }

    @Override
    public List<Map<String, Object>> listInboundRecords(Long materialId, Long supplierId, Long warehouseId,
                                                        String auditBeginTime, String auditEndTime, String orderMode) {
        if (materialId == null) {
            return new ArrayList<>();
        }
        String mode = StringUtils.isNotEmpty(orderMode) ? orderMode.trim() : "AUDIT_DESC";
        return stkIoBillMapper.selectMaterialInboundRecords(materialId, supplierId, warehouseId, auditBeginTime, auditEndTime, mode);
    }

    /**
     * 比较新旧档案，将变更写入 fd_material_change_log
     */
    private void saveChangeLogs(Long materialId, FdMaterial oldM, FdMaterial newM, Date changeTime, String operator) {
        List<FdMaterialChangeLog> logs = new ArrayList<>();
        for (Map.Entry<String, String> entry : MATERIAL_FIELD_LABELS.entrySet()) {
            String fieldName = entry.getKey();
            String fieldLabel = entry.getValue();
            String oldVal = getFieldValue(oldM, fieldName);
            String newVal = getFieldValue(newM, fieldName);
            if (oldVal == null && newVal == null) {
                continue;
            }
            if (oldVal == null) {
                oldVal = "";
            }
            if (newVal == null) {
                newVal = "";
            }
            if (!oldVal.equals(newVal)) {
                FdMaterialChangeLog changeLog = new FdMaterialChangeLog();
                changeLog.setId(UUID7.generateUUID7());
                changeLog.setMaterialId(materialId);
                changeLog.setChangeTime(changeTime);
                changeLog.setOperator(operator);
            changeLog.setOperatorName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                changeLog.setFieldName(fieldName);
                changeLog.setFieldLabel(fieldLabel);
                changeLog.setOldValue(oldVal.length() > 500 ? oldVal.substring(0, 500) + "..." : oldVal);
                changeLog.setNewValue(newVal.length() > 500 ? newVal.substring(0, 500) + "..." : newVal);
                logs.add(changeLog);
            }
        }
        for (FdMaterialChangeLog logEntry : logs) {
            fdMaterialChangeLogMapper.insert(logEntry);
        }
    }

    private String getFieldValue(FdMaterial m, String fieldName) {
        if (m == null) {
            return null;
        }
        switch (fieldName) {
            case "code": return m.getCode();
            case "name": return m.getName();
            case "referredName": return m.getReferredName();
            case "supplierId": return m.getSupplierId() != null ? String.valueOf(m.getSupplierId()) : null;
            case "speci": return m.getSpeci();
            case "model": return m.getModel();
            case "price": return m.getPrice() != null ? m.getPrice().toPlainString() : null;
            case "useName": return m.getUseName();
            case "factoryId": return m.getFactoryId() != null ? String.valueOf(m.getFactoryId()) : null;
            case "storeroomId": return m.getStoreroomId() != null ? String.valueOf(m.getStoreroomId()) : null;
            case "financeCategoryId": return m.getFinanceCategoryId() != null ? String.valueOf(m.getFinanceCategoryId()) : null;
            case "unitId": return m.getUnitId() != null ? String.valueOf(m.getUnitId()) : null;
            case "registerName": return m.getRegisterName();
            case "registerNo": return m.getRegisterNo();
            case "medicalName": return m.getMedicalName();
            case "medicalNo": return m.getMedicalNo();
            case "periodDate": return m.getPeriodDate() != null ? DateUtils.dateTime(m.getPeriodDate()) : null;
            case "successfulType": return m.getSuccessfulType();
            case "successfulNo": return m.getSuccessfulNo();
            case "successfulPrice": return m.getSuccessfulPrice() != null ? m.getSuccessfulPrice().toPlainString() : null;
            case "salePrice": return m.getSalePrice() != null ? m.getSalePrice().toPlainString() : null;
            case "packageSpeci": return m.getPackageSpeci();
            case "producer": return m.getProducer();
            case "materialLevel": return m.getMaterialLevel();
            case "registerLevel": return m.getRegisterLevel();
            case "riskLevel": return m.getRiskLevel();
            case "firstaidLevel": return m.getFirstaidLevel();
            case "doctorLevel": return m.getDoctorLevel();
            case "brand": return m.getBrand();
            case "useto": return m.getUseto();
            case "quality": return m.getQuality();
            case "function": return m.getFunction();
            case "isWay": return m.getIsWay();
            case "udiNo": return m.getUdiNo();
            case "permitNo": return m.getPermitNo();
            case "countryNo": return m.getCountryNo();
            case "countryName": return m.getCountryName();
            case "description": return m.getDescription();
            case "isUse": return m.getIsUse();
            case "isProcure": return m.getIsProcure();
            case "jcTypeId": return m.getJcTypeId() == null ? null : String.valueOf(m.getJcTypeId());
            case "isMonitor": return m.getIsMonitor();
            case "isGz": return m.getIsGz();
            case "isFollow": return m.getIsFollow();
            case "locationId": return m.getLocationId() != null ? String.valueOf(m.getLocationId()) : null;
            case "hisId": return m.getHisId();
            case "selectionReason": return m.getSelectionReason();
            case "focus18Category": return m.getFocus18Category();
            case "focus18ClassCode": return m.getFocus18ClassCode();
            case "focus18Level1": return m.getFocus18Level1();
            case "focus18Level2": return m.getFocus18Level2();
            case "focus18Level3": return m.getFocus18Level3();
            case "focus18GenericCode": return m.getFocus18GenericCode();
            case "focus18MedicalGenericName": return m.getFocus18MedicalGenericName();
            case "focus18MaterialCode": return m.getFocus18MaterialCode();
            case "focus18Material": return m.getFocus18Material();
            case "focus18FeatureCode": return m.getFocus18FeatureCode();
            case "focus18FeatureParam": return m.getFocus18FeatureParam();
            default: return null;
        }
    }

    /**
     * 批量删除耗材产品
     *
     * @param id 需要删除的耗材产品主键
     * @return 结果
     */
    @Override
    public int deleteFdMaterialByIds(Long id)
    {
        checkMaterialIsWarehouse(id);
        FdMaterial fdMaterial = fdMaterialMapper.selectFdMaterialById(id);
        if(fdMaterial == null){
            throw new ServiceException(String.format("耗材：%s，不存在!", id));
        }
        SecurityUtils.ensureTenantAccess(fdMaterial.getTenantId());
        return fdMaterialMapper.deleteFdMaterialById(id, SecurityUtils.getUserIdStr());
    }

    /**
     * 删除前校验：若耗材已在出入库等业务单据中作为明细出现，则不允许删除（历史单据仍可查看），只能停用。
     *
     * @param id 耗材主键
     */
    private void checkMaterialIsWarehouse(Long id)
    {
        if (foundationArchiveDeleteGuardMapper.countMaterialBusinessUsage(id) > 0)
        {
            throw new ServiceException("该产品已产生业务数据（申领、申购、出入库/退库、批量消耗、高值单据、库存等），不允许删除，请在档案中改为「停用」");
        }
    }

    /**
     * 生成6位数字编码
     * 
     * @return 编码
     */
    private String generateMaterialCode()
    {
        // 查询所有耗材编码，找出最大的6位数字编码
        List<FdMaterial> allMaterials = fdMaterialMapper.selectFdMaterialList(new FdMaterial());
        int maxCode = 99999; // 从100000开始，所以初始值为99999
        
        for (FdMaterial material : allMaterials)
        {
            String code = material.getCode();
            if (StringUtils.isNotEmpty(code) && code.matches("^\\d{6}$"))
            {
                try
                {
                    int codeValue = Integer.parseInt(code);
                    if (codeValue >= 100000 && codeValue <= 999999 && codeValue > maxCode)
                    {
                        maxCode = codeValue;
                    }
                }
                catch (NumberFormatException e)
                {
                    // 忽略非数字编码
                }
            }
        }
        
        int nextCode = maxCode + 1;
        if (nextCode > 999999)
        {
            nextCode = 100000; // 如果超过最大值，从100000重新开始
        }
        
        return String.format("%06d", nextCode);
    }

    @Override
    public String importFdMaterial(List<FdMaterial> fdmaterialList, Boolean isUpdateSupport, String operName)
    {
        if (StringUtils.isNull(fdmaterialList) || fdmaterialList.size() == 0)
        {
            throw new ServiceException("导入用户数据不能为空！");
        }
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        for (FdMaterial fdmaterial : fdmaterialList)
        {
            try
            {
                // 1. 先写入导入中间表，保留原始数据
                saveToImportTable(fdmaterial, operName);

                // 2. 对供应商 / 厂家 / 库房分类 / 财务分类字段做数据清洗
                cleanReferenceFields(fdmaterial);

                // 导入数据必须归属当前登录租户（与科室/供应商等导入一致；不走 insertFdMaterial 时需显式填充）
                String tenantId = SecurityUtils.getCustomerId();
                if (StringUtils.isNotEmpty(tenantId))
                {
                    fdmaterial.setTenantId(tenantId);
                }

                // 如果编码为空或空白，自动生成编码
                if (StringUtils.isEmpty(fdmaterial.getCode()))
                {
                    fdmaterial.setCode(generateMaterialCode());
                }

                // 验证是否存在这个耗材
                FdMaterial u = fdMaterialMapper.selectFdMaterialByCode(fdmaterial.getCode());
                if (StringUtils.isNull(u))
                {
                    BeanValidators.validateWithException(validator, fdmaterial);
                    fdmaterial.setCreateBy(operName);
                    fdMaterialMapper.insertFdMaterial(fdmaterial);
                    successNum++;
                    successMsg.append("<br/>" + successNum + "、耗材名称 " + fdmaterial.getName() + " 导入成功");
                }
                else if (isUpdateSupport)
                {
                    BeanValidators.validateWithException(validator, fdmaterial);
//                    checkUserAllowed(u);
//                    checkUserDataScope(u.getUserId());
//                    user.setUserId(u.getUserId());
//                    user.setUpdateBy(operName);
//                    userMapper.updateUser(user);
                    successNum++;
                    successMsg.append("<br/>" + successNum + "、耗材名称 " + fdmaterial.getName() + " 更新成功");
                }
                else
                {
                    failureNum++;
                    failureMsg.append("<br/>" + failureNum + "、耗材名称 " + fdmaterial.getName() + " 已存在");
                }
            }
            catch (Exception e)
            {
                failureNum++;
                String msg = "<br/>" + failureNum + "、耗材名称 " + fdmaterial.getName() + " 导入失败：";
                failureMsg.append(msg + e.getMessage());
                log.error(msg, e);
            }
        }
        if (failureNum > 0)
        {
            failureMsg.insert(0, "很抱歉，导入失败！共 " + failureNum + " 条数据格式不正确，错误如下：");
            throw new ServiceException(failureMsg.toString());
        }
        else
        {
            successMsg.insert(0, "恭喜您，数据已全部导入成功！共 " + successNum + " 条，数据如下：");
        }
        return successMsg.toString();
    }

    /**
     * 批量更新耗材产品名称简码（referredName）
     */
    @Override
    public void updateReferred(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            FdMaterial material = fdMaterialMapper.selectFdMaterialById(id);
            if (material == null) {
                continue;
            }
            String name = material.getName();
            if (StringUtils.isEmpty(name)) {
                continue;
            }
            material.setReferredName(PinyinUtils.getPinyinInitials(name));
            fdMaterialMapper.updateFdMaterial(material);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateMaterials(MaterialBatchUpdateDto dto) {
        assertZqTcmMaterialBulkUpdateAllowed();
        if (dto == null) {
            throw new ServiceException("请求参数不能为空");
        }
        if (!dto.hasAnyPatchField()) {
            throw new ServiceException("请至少选择一项要修改的内容");
        }
        validateBatchPatchRules(dto);

        List<Long> targetIds = resolveBatchUpdateTargetIds(dto);
        if (targetIds.isEmpty()) {
            throw new ServiceException("当前没有可更新的产品档案");
        }

        Date now = DateUtils.getNowDate();
        String operator = SecurityUtils.getUserIdStr();
        if (operator == null) {
            operator = "";
        }
        int total = 0;
        for (int i = 0; i < targetIds.size(); i += MATERIAL_BATCH_PATCH_CHUNK) {
            int end = Math.min(i + MATERIAL_BATCH_PATCH_CHUNK, targetIds.size());
            List<Long> chunk = targetIds.subList(i, end);
            if (StringUtils.isNotEmpty(dto.getIsUse())) {
                recordBatchIsUseStatusLogs(chunk, dto.getIsUse(), operator, now);
            }
            total += fdMaterialMapper.batchPatchFdMaterialByIds(dto, chunk, operator, now);
        }
        return total;
    }

    private List<Long> resolveBatchUpdateTargetIds(MaterialBatchUpdateDto dto) {
        if (Boolean.TRUE.equals(dto.getUpdateAll())) {
            FdMaterial query = dto.getQueryCriteria();
            if (query == null) {
                throw new ServiceException("查询条件不能为空");
            }
            if (query.getIncludeDisabledInList() == null) {
                query.setIncludeDisabledInList(true);
            }
            List<Long> ids = fdMaterialMapper.selectFdMaterialIdList(query);
            return ids != null ? ids : new ArrayList<>();
        }
        if (dto.getIds() == null || dto.getIds().isEmpty()) {
            throw new ServiceException("请先选择要修改的产品档案");
        }
        List<Long> ids = new ArrayList<>();
        for (Long id : dto.getIds()) {
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    /** 批量修改前：衡水三院高值规则（仅当同时改财务分类与高值标志时校验一次） */
    private void validateBatchPatchRules(MaterialBatchUpdateDto dto) {
        if (dto.getFinanceCategoryId() == null || !StringUtils.isNotEmpty(dto.getIsGz())) {
            return;
        }
        String tenantId = SecurityUtils.getCustomerId();
        validateHsThirdHighValueRule(tenantId, dto.getFinanceCategoryId(), dto.getIsGz());
    }

    /** 批量修改启用状态时写入流水（不写逐条变更日志，避免超时） */
    private void recordBatchIsUseStatusLogs(List<Long> materialIds, String newIsUse, String operator, Date now) {
        if (materialIds == null || materialIds.isEmpty() || !StringUtils.isNotEmpty(newIsUse)) {
            return;
        }
        List<Long> changedIds = fdMaterialMapper.selectIdsForIsUseChangeByIds(materialIds, newIsUse);
        if (changedIds == null || changedIds.isEmpty()) {
            return;
        }
        String tenantId = SecurityUtils.getCustomerId();
        String action = "1".equals(newIsUse) ? "enable" : "disable";
        for (int i = 0; i < changedIds.size(); i += MATERIAL_STATUS_LOG_CHUNK) {
            int end = Math.min(i + MATERIAL_STATUS_LOG_CHUNK, changedIds.size());
            List<FdMaterialStatusLog> logs = new ArrayList<>(end - i);
            for (int j = i; j < end; j++) {
                Long materialId = changedIds.get(j);
                if (materialId == null) {
                    continue;
                }
                FdMaterialStatusLog logRecord = new FdMaterialStatusLog();
                logRecord.setId(UUID7.generateUUID7());
                logRecord.setMaterialId(materialId);
                logRecord.setAction(action);
                logRecord.setActionTime(now);
                logRecord.setOperator(operator);
        logRecord.setOperatorName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                logRecord.setReason("批量修改");
                logRecord.setTenantId(tenantId);
                logs.add(logRecord);
            }
            if (!logs.isEmpty()) {
                fdMaterialStatusLogMapper.batchInsert(logs);
            }
        }
    }

    /**
     * 将导入的原始数据写入中间表（fd_material_import）
     */
    private void saveToImportTable(FdMaterial fdmaterial, String operName) {
        try {
            FdMaterialImport record = new FdMaterialImport();
            record.setId(UUID7.generateUUID7());
            record.setCode(fdmaterial.getCode());
            record.setName(fdmaterial.getName());
            // 这里保存的是“导入时的原始值字符串”，既可以是ID也可以是名称
            record.setSupplierValue(fdmaterial.getSupplierId() != null ? String.valueOf(fdmaterial.getSupplierId()) : null);
            record.setFactoryValue(fdmaterial.getFactoryId() != null ? String.valueOf(fdmaterial.getFactoryId()) : null);
            record.setWarehouseCategoryValue(fdmaterial.getStoreroomId() != null ? String.valueOf(fdmaterial.getStoreroomId()) : null);
            record.setFinanceCategoryValue(fdmaterial.getFinanceCategoryId() != null ? String.valueOf(fdmaterial.getFinanceCategoryId()) : null);
            record.setUnitValue(fdmaterial.getUnitId() != null ? String.valueOf(fdmaterial.getUnitId()) : null);
            record.setLocationValue(fdmaterial.getLocationId() != null ? String.valueOf(fdmaterial.getLocationId()) : null);
            record.setRawData(JSON.toJSONString(fdmaterial));
            record.setImportTime(new Date());
            record.setOperator(operName);
            fdMaterialImportMapper.insertFdMaterialImport(record);
        } catch (Exception e) {
            // 中间表写入失败不影响主流程，只记录日志
            log.error("保存耗材导入中间表失败：{}", fdmaterial.getName(), e);
        }
    }

    /**
     * 对导入数据中的外键（供应商、厂家、库房分类、财务分类、单位、货位）做数据清洗：
     * - 如果是数字，则按ID查询；
     * - 否则按名称精确匹配，找到对应ID后回填到 FdMaterial 对象。
     */
    private void cleanReferenceFields(FdMaterial fdmaterial) {
        // 供应商
        if (fdmaterial.getSupplierId() == null && fdmaterial.getSupplier() != null
                && StringUtils.isNotEmpty(fdmaterial.getSupplier().getName())) {
            Long supplierId = resolveSupplierId(fdmaterial.getSupplier().getName());
            if (supplierId != null) {
                fdmaterial.setSupplierId(supplierId);
            }
        }

        // 厂家
        if (fdmaterial.getFactoryId() == null && fdmaterial.getFdFactory() != null
                && StringUtils.isNotEmpty(fdmaterial.getFdFactory().getFactoryName())) {
            Long factoryId = resolveFactoryId(fdmaterial.getFdFactory().getFactoryName());
            if (factoryId != null) {
                fdmaterial.setFactoryId(factoryId);
            }
        }

        // 库房分类
        if (fdmaterial.getStoreroomId() == null && fdmaterial.getFdWarehouseCategory() != null
                && StringUtils.isNotEmpty(fdmaterial.getFdWarehouseCategory().getWarehouseCategoryName())) {
            Long wid = resolveWarehouseCategoryId(fdmaterial.getFdWarehouseCategory().getWarehouseCategoryName());
            if (wid != null) {
                fdmaterial.setStoreroomId(wid);
            }
        }

        // 财务分类
        if (fdmaterial.getFinanceCategoryId() == null && fdmaterial.getFdFinanceCategory() != null
                && StringUtils.isNotEmpty(fdmaterial.getFdFinanceCategory().getFinanceCategoryName())) {
            Long fid = resolveFinanceCategoryId(fdmaterial.getFdFinanceCategory().getFinanceCategoryName());
            if (fid != null) {
                fdmaterial.setFinanceCategoryId(fid);
            }
        }

        // 单位
        if (fdmaterial.getUnitId() == null && fdmaterial.getFdUnit() != null
                && StringUtils.isNotEmpty(fdmaterial.getFdUnit().getUnitName())) {
            Long uid = resolveUnitId(fdmaterial.getFdUnit().getUnitName());
            if (uid != null) {
                fdmaterial.setUnitId(uid);
            }
        }

        // 货位
        if (fdmaterial.getLocationId() == null && fdmaterial.getFdLocation() != null
                && StringUtils.isNotEmpty(fdmaterial.getFdLocation().getLocationName())) {
            Long lid = resolveLocationId(fdmaterial.getFdLocation().getLocationName());
            if (lid != null) {
                fdmaterial.setLocationId(lid);
            }
        }
    }

    private Long resolveSupplierId(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        // 数字优先按ID解析
        if (value.matches("^\\d+$")) {
            try {
                Long id = Long.parseLong(value);
                FdSupplier sup = fdSupplierMapper.selectFdSupplierById(id);
                if (sup != null) {
                    return id;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        // 按名称精确匹配
        FdSupplier query = new FdSupplier();
        query.setName(value);
        List<FdSupplier> list = fdSupplierMapper.selectFdSupplierList(query);
        if (list != null && !list.isEmpty()) {
            return list.get(0).getId();
        }
        return null;
    }

    private Long resolveFactoryId(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        if (value.matches("^\\d+$")) {
            try {
                Long id = Long.parseLong(value);
                FdFactory fac = fdFactoryMapper.selectFdFactoryByFactoryId(id);
                if (fac != null) {
                    return id;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        FdFactory query = new FdFactory();
        query.setFactoryName(value);
        List<FdFactory> list = fdFactoryMapper.selectFdFactoryList(query);
        if (list != null && !list.isEmpty()) {
            return list.get(0).getFactoryId();
        }
        return null;
    }

    private Long resolveWarehouseCategoryId(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        if (value.matches("^\\d+$")) {
            try {
                Long id = Long.parseLong(value);
                FdWarehouseCategory wc = fdWarehouseCategoryMapper.selectFdWarehouseCategoryByWarehouseCategoryId(id);
                if (wc != null) {
                    return id;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        FdWarehouseCategory query = new FdWarehouseCategory();
        query.setWarehouseCategoryName(value);
        List<FdWarehouseCategory> list = fdWarehouseCategoryMapper.selectFdWarehouseCategoryList(query);
        if (list != null && !list.isEmpty()) {
            return list.get(0).getWarehouseCategoryId();
        }
        return null;
    }

    /** 按库房分类编码解析 ID（须本租户已维护；编码匹配忽略首尾空格） */
    private Long resolveWarehouseCategoryIdByCode(String tenantId, String code)
    {
        String c = StringUtils.trim(code);
        if (StringUtils.isEmpty(c) || StringUtils.isEmpty(tenantId))
        {
            return null;
        }
        FdWarehouseCategory hit = fdWarehouseCategoryMapper.selectFdWarehouseCategoryByCodeAndTenantId(c, tenantId);
        return hit != null ? hit.getWarehouseCategoryId() : null;
    }

    private Long resolveFinanceCategoryId(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        if (value.matches("^\\d+$")) {
            try {
                Long id = Long.parseLong(value);
                FdFinanceCategory fc = fdFinanceCategoryMapper.selectFdFinanceCategoryByFinanceCategoryId(id);
                if (fc != null) {
                    return id;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        FdFinanceCategory query = new FdFinanceCategory();
        query.setFinanceCategoryName(value);
        List<FdFinanceCategory> list = fdFinanceCategoryMapper.selectFdFinanceCategoryList(query);
        if (list != null && !list.isEmpty()) {
            return list.get(0).getFinanceCategoryId();
        }
        return null;
    }

    private Long resolveUnitId(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        if (value.matches("^\\d+$")) {
            try {
                Long id = Long.parseLong(value);
                FdUnit u = fdUnitService.selectFdUnitByUnitId(id);
                if (u != null) {
                    return id;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        FdUnit query = new FdUnit();
        query.setUnitName(value);
        List<FdUnit> list = fdUnitService.selectFdUnitList(query);
        if (list != null && !list.isEmpty()) {
            return list.get(0).getUnitId();
        }
        return null;
    }

    private Long resolveLocationId(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        if (value.matches("^\\d+$")) {
            try {
                Long id = Long.parseLong(value);
                FdLocation l = fdLocationService.selectFdLocationByLocationId(id);
                if (l != null) {
                    return id;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        FdLocation query = new FdLocation();
        query.setLocationName(value);
        List<FdLocation> list = fdLocationService.selectFdLocationList(query);
        if (list != null && !list.isEmpty()) {
            return list.get(0).getLocationId();
        }
        return null;
    }

//    /**
//     * 批量删除耗材产品
//     *
//     * @param ids 需要删除的耗材产品主键
//     * @return 结果
//     */
//    @Override
//    public int deleteFdMaterialByIds(Long[] ids)
//    {
//        return fdMaterialMapper.deleteFdMaterialByIds(ids);
//    }

//    /**
//     * 删除耗材产品信息
//     *
//     * @param id 耗材产品主键
//     * @return 结果
//     */
//    @Override
//    public int deleteFdMaterialById(Long id)
//    {
//        return fdMaterialMapper.deleteFdMaterialById(id);
//    }

    @Override
    public Map<String, Object> validateMaterialImportAdd(List<MaterialImportAddDto> list)
    {
        clearMaterialAddImportValidation(list);
        ImportRowErrorCollector c = new ImportRowErrorCollector();
        String tenantId = SecurityUtils.requiredScopedTenantIdForSql();
        if (StringUtils.isEmpty(tenantId))
        {
            c.addGlobal("无法解析当前租户，请重新登录后重试");
            return buildMaterialAddImportResult(list, c, false);
        }
        if (list == null || list.isEmpty())
        {
            c.addGlobal("导入数据不能为空");
            return buildMaterialAddImportResult(list, c, false);
        }
        Map<String, Integer> hisFirstRow = new LinkedHashMap<>();
        Map<String, Integer> codeFirstRow = new LinkedHashMap<>();
        for (int i = 0; i < list.size(); i++)
        {
            MaterialImportAddDto row = list.get(i);
            int excelRow = materialImportAddExcelRow(i);
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportAddRow(row);
            if (isMaterialImportAddRowBlank(row))
            {
                continue;
            }
            String hid = normalizeHisIdStr(row.getHisId());
            if (StringUtils.isNotEmpty(hid))
            {
                if (hisFirstRow.containsKey(hid))
                {
                    int first = hisFirstRow.get(hid);
                    String msg = "HIS系统ID「" + hid + "」在文件内重复（第" + first + "行与第" + excelRow + "行），整单不允许导入";
                    c.addRow(first, "HIS系统ID", msg);
                    c.addRow(excelRow, "HIS系统ID", msg);
                }
                else
                {
                    hisFirstRow.put(hid, excelRow);
                }
            }
            String codeTrim = StringUtils.isEmpty(row.getCode()) ? "" : row.getCode().trim();
            if (StringUtils.isNotEmpty(codeTrim))
            {
                if (codeFirstRow.containsKey(codeTrim))
                {
                    int first = codeFirstRow.get(codeTrim);
                    String msg = "耗材编码「" + codeTrim + "」在文件内重复（第" + first + "行与第" + excelRow + "行），整单不允许导入";
                    c.addRow(first, COL_ADD_CODE, msg);
                    c.addRow(excelRow, COL_ADD_CODE, msg);
                }
                else
                {
                    codeFirstRow.put(codeTrim, excelRow);
                }
            }
        }
        // 不因前面有错提前返回：继续扫完全部行/列，问题行各自标未通过
        // 一次预加载主数据 + 批量查已存在编码/HIS；编码在本阶段生成并核验，确认导入不再查字典
        MaterialImportAddLookupCache cache = buildMaterialImportAddLookupCache(tenantId, hisFirstRow.keySet(), codeFirstRow.keySet());
        MaterialImportTaskStore.CodeSeq codeSeq = buildImportCodeSeq(tenantId);
        Set<String> allocatedCodes = new HashSet<>(codeFirstRow.keySet());
        for (Map.Entry<String, Integer> e : hisFirstRow.entrySet())
        {
            if (cache.existingHisIds.contains(e.getKey()))
            {
                c.addRow(e.getValue(), "HIS系统ID",
                    "HIS系统ID「" + e.getKey() + "」已在当前租户产品档案中存在，不允许新增导入（整单拒绝）");
            }
        }
        for (Map.Entry<String, Integer> e : codeFirstRow.entrySet())
        {
            if (cache.existingCodes.contains(e.getKey()))
            {
                c.addRow(e.getValue(), COL_ADD_CODE,
                    "耗材编码「" + e.getKey() + "」已在当前租户产品档案中存在，不允许新增导入（整单拒绝）");
            }
        }
        for (int i = 0; i < list.size(); i++)
        {
            MaterialImportAddDto row = list.get(i);
            int excelRow = materialImportAddExcelRow(i);
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportAddRow(row);
            if (isMaterialImportAddRowBlank(row))
            {
                continue;
            }
            if (StringUtils.isEmpty(StringUtils.trim(row.getName())))
            {
                c.addRow(excelRow, COL_ADD_NAME, "产品名称不能为空");
            }
            else
            {
                assertImportFieldMaxLen(c, excelRow, COL_ADD_NAME, row.getName(), MATERIAL_LEN_NAME, "产品名称");
            }
            if (StringUtils.isEmpty(StringUtils.trim(row.getSpeci())))
            {
                c.addRow(excelRow, COL_ADD_SPECI, "规格不能为空");
            }
            else
            {
                assertImportFieldMaxLen(c, excelRow, COL_ADD_SPECI, row.getSpeci(), MATERIAL_LEN_SPECI, "规格");
            }
            assertImportFieldMaxLen(c, excelRow, "4型号", row.getModel(), MATERIAL_LEN_MODEL, "型号");
            assertImportFieldMaxLen(c, excelRow, "7包装规格", row.getPackageSpeci(), MATERIAL_LEN_PACKAGE_SPECI, "包装规格");
            assertImportFieldMaxLen(c, excelRow, "17注册证名称", row.getRegisterName(), MATERIAL_LEN_REGISTER_NAME, "注册证名称");
            assertImportFieldMaxLen(c, excelRow, "20医保名称", row.getMedicalName(), MATERIAL_LEN_MEDICAL_NAME, "医保名称");
            assertImportFieldMaxLen(c, excelRow, "15品牌", row.getBrand(), MATERIAL_LEN_BRAND, "品牌");
            if (row.getPrice() == null)
            {
                c.addRow(excelRow, COL_ADD_PRICE, "单价不能为空");
            }
            String unitNameTrim = StringUtils.trim(row.getUnitName());
            if (StringUtils.isNotEmpty(unitNameTrim))
            {
                Long uid = cache.unitByName.get(unitNameTrim);
                if (uid == null)
                {
                    // 校验阶段建好单位，确认导入不再查/建单位
                    try
                    {
                        uid = resolveOrCreateUnitForMaterialImport(tenantId, unitNameTrim, cache.unitByName);
                    }
                    catch (Exception ex)
                    {
                        c.addRow(excelRow, COL_ADD_UNIT, "单位「" + unitNameTrim + "」创建失败：" + ex.getMessage());
                        uid = null;
                    }
                }
                row.setResolvedUnitId(uid);
            }
            else if (row.getUnitId() != null)
            {
                FdUnit u = cache.unitById.get(row.getUnitId());
                if (u == null)
                {
                    c.addRow(excelRow, COL_ADD_UNIT, "单位ID「" + row.getUnitId() + "」不存在或不属于本租户");
                    row.setResolvedUnitId(null);
                }
                else
                {
                    row.setResolvedUnitId(row.getUnitId());
                }
            }
            else
            {
                c.addRow(excelRow, COL_ADD_UNIT, "单位不能为空");
                row.setResolvedUnitId(null);
            }

            String wcCode = StringUtils.trim(row.getWarehouseCategoryCode());
            if (StringUtils.isEmpty(wcCode))
            {
                c.addRow(excelRow, COL_ADD_WC, "库房分类编码不能为空");
                row.setResolvedWarehouseCategoryId(null);
            }
            else
            {
                Long wcId = cache.wcByCode.get(wcCode);
                if (wcId == null)
                {
                    c.addRow(excelRow, COL_ADD_WC, "库房分类编码「" + wcCode + "」未匹配到本租户库房分类");
                    row.setResolvedWarehouseCategoryId(null);
                }
                else
                {
                    row.setResolvedWarehouseCategoryId(wcId);
                }
            }

            String fcCode = StringUtils.trim(row.getFinanceCategoryCode());
            if (StringUtils.isNotEmpty(fcCode))
            {
                Long fcId = cache.fcByCode.get(fcCode);
                if (fcId == null)
                {
                    c.addRow(excelRow, COL_ADD_FC, "财务分类编码「" + fcCode + "」未匹配到本租户财务分类");
                    row.setResolvedFinanceCategoryId(null);
                }
                else
                {
                    row.setResolvedFinanceCategoryId(fcId);
                }
            }
            else if (StringUtils.isNotEmpty(normalizeHisIdStr(row.getFinanceHisId())))
            {
                String fcHis = normalizeHisIdStr(row.getFinanceHisId());
                Long fcId = cache.fcByHisId.get(fcHis);
                if (fcId == null)
                {
                    c.addRow(excelRow, COL_ADD_FC_HIS, "HIS系统财务分类编码「" + row.getFinanceHisId() + "」未匹配到本租户财务分类");
                    row.setResolvedFinanceCategoryId(null);
                }
                else
                {
                    row.setResolvedFinanceCategoryId(fcId);
                }
            }
            else
            {
                c.addRow(excelRow, COL_ADD_FC, "财务分类编码不能为空");
                row.setResolvedFinanceCategoryId(null);
            }

            if (HS_THIRD_CUSTOMER_ID.equals(tenantId) && row.getResolvedFinanceCategoryId() != null)
            {
                String fcName = cache.fcIdToName.get(row.getResolvedFinanceCategoryId());
                if (StringUtils.isNotEmpty(fcName) && fcName.contains("高值耗材")
                    && !"1".equals(String.valueOf(row.getIsGz())))
                {
                    c.addRow(excelRow, "27高值标识（低值填0高值填1）", "财务分类为高值耗材时，高值标识必须为1");
                }
            }

            String supplierName = StringUtils.trim(row.getSupplierName());
            if (StringUtils.isNotEmpty(supplierName))
            {
                Long sid = cache.supplierByName.get(supplierName);
                if (sid == null)
                {
                    c.addRow(excelRow, COL_ADD_SUPPLIER, "供应商「" + supplierName + "」未匹配到本租户供应商（名称须完全一致）");
                    row.setResolvedSupplierId(null);
                }
                else
                {
                    row.setResolvedSupplierId(sid);
                }
            }
            else if (StringUtils.isNotEmpty(normalizeHisIdStr(row.getSupplierHisId())))
            {
                String sHis = normalizeHisIdStr(row.getSupplierHisId());
                Long sid = cache.supplierByHisId.get(sHis);
                if (sid == null)
                {
                    c.addRow(excelRow, COL_ADD_SUPPLIER_HIS, "HIS系统供应商编码「" + row.getSupplierHisId() + "」未匹配到本租户供应商");
                    row.setResolvedSupplierId(null);
                }
                else
                {
                    row.setResolvedSupplierId(sid);
                }
            }
            else
            {
                c.addRow(excelRow, COL_ADD_SUPPLIER, "供应商不能为空");
                row.setResolvedSupplierId(null);
            }

            String factoryName = StringUtils.trim(row.getFactoryName());
            if (StringUtils.isNotEmpty(factoryName))
            {
                Long fid = cache.factoryByName.get(factoryName);
                if (fid == null)
                {
                    c.addRow(excelRow, COL_ADD_FACTORY, "生产厂家「" + factoryName + "」未匹配到本租户生产厂家（请先在系统维护）");
                    row.setResolvedFactoryId(null);
                }
                else
                {
                    row.setResolvedFactoryId(fid);
                }
            }
            else if (StringUtils.isNotEmpty(normalizeHisIdStr(row.getFactoryHisId())))
            {
                String fHis = normalizeHisIdStr(row.getFactoryHisId());
                Long fid = cache.factoryByHisId.get(fHis);
                if (fid == null)
                {
                    c.addRow(excelRow, COL_ADD_FACTORY_HIS, "HIS系统生产厂家编码「" + row.getFactoryHisId() + "」未匹配到本租户生产厂家");
                    row.setResolvedFactoryId(null);
                }
                else
                {
                    row.setResolvedFactoryId(fid);
                }
            }
            else if (row.getFactoryId() != null)
            {
                if (!cache.factoryIdSet.contains(row.getFactoryId()))
                {
                    c.addRow(excelRow, COL_ADD_FACTORY, "生产厂家ID「" + row.getFactoryId() + "」不存在或不属于本租户");
                    row.setResolvedFactoryId(null);
                }
                else
                {
                    row.setResolvedFactoryId(row.getFactoryId());
                }
            }
            else
            {
                c.addRow(excelRow, COL_ADD_FACTORY, "生产厂家不能为空");
                row.setResolvedFactoryId(null);
            }

            String whCode = StringUtils.trim(row.getWarehouseCode());
            if (StringUtils.isNotEmpty(whCode))
            {
                Long wid = cache.warehouseByCode.get(whCode);
                if (wid == null)
                {
                    c.addRow(excelRow, COL_ADD_WH, "仓库编码「" + whCode + "」未匹配到本租户仓库");
                    row.setResolvedDefaultWarehouseId(null);
                }
                else
                {
                    row.setResolvedDefaultWarehouseId(wid);
                }
            }
            else
            {
                row.setResolvedDefaultWarehouseId(null);
            }

            // 解析阶段生成/核验产品编码（确认导入只读 row.code，不再查库房分类）
            String codeTrim = StringUtils.trim(row.getCode());
            String prefix = row.getResolvedWarehouseCategoryId() == null
                ? null : cache.wcIdToPrefix.get(row.getResolvedWarehouseCategoryId());
            if (StringUtils.isEmpty(codeTrim))
            {
                if (row.getResolvedWarehouseCategoryId() != null)
                {
                    try
                    {
                        String gen = nextValidatedImportCode(tenantId, prefix, codeSeq, allocatedCodes, cache.existingCodes);
                        row.setCode(gen);
                    }
                    catch (ServiceException ex)
                    {
                        c.addRow(excelRow, COL_ADD_CODE, ex.getMessage());
                    }
                }
            }
            else if (HS_THIRD_CUSTOMER_ID.equals(tenantId) && StringUtils.isNotEmpty(prefix)
                && !codeTrim.toUpperCase().matches("^" + prefix + "\\d{5}$"))
            {
                c.addRow(excelRow, COL_ADD_CODE,
                    "当前库房分类编码规则为：" + prefix + "+5位数字（如 " + prefix + "00001），当前值「" + codeTrim + "」");
            }
        }
        boolean valid = c.getAllErrors().isEmpty();
        fillMaterialAddImportValidation(list, c, valid);
        return buildMaterialAddImportResult(list, c, valid);
    }

    /** 校验阶段按库房分类前缀生成编码，并避开库内 + 本批已占用 */
    private String nextValidatedImportCode(String tenantId, String prefix, MaterialImportTaskStore.CodeSeq seq,
        Set<String> allocated, Set<String> existingCodes)
    {
        if (seq == null)
        {
            throw new ServiceException("编码序号未初始化");
        }
        if (!HS_THIRD_CUSTOMER_ID.equals(tenantId))
        {
            prefix = null;
        }
        for (int i = 0; i < 500; i++)
        {
            String candidate;
            if (HS_PREFIX_GZ.equals(prefix))
            {
                if (seq.gzNext > 99999)
                {
                    throw new ServiceException("编码已达上限，无法继续生成：GZ");
                }
                candidate = HS_PREFIX_GZ + String.format("%05d", seq.gzNext++);
            }
            else if (HS_PREFIX_DZ.equals(prefix))
            {
                if (seq.dzNext > 99999)
                {
                    throw new ServiceException("编码已达上限，无法继续生成：DZ");
                }
                candidate = HS_PREFIX_DZ + String.format("%05d", seq.dzNext++);
            }
            else if (HS_PREFIX_SJ.equals(prefix))
            {
                if (seq.sjNext > 99999)
                {
                    throw new ServiceException("编码已达上限，无法继续生成：SJ");
                }
                candidate = HS_PREFIX_SJ + String.format("%05d", seq.sjNext++);
            }
            else
            {
                if (seq.plainNext > 999999)
                {
                    throw new ServiceException("编码已达上限，无法继续生成");
                }
                candidate = String.format("%06d", seq.plainNext++);
            }
            if ((allocated == null || !allocated.contains(candidate))
                && (existingCodes == null || !existingCodes.contains(candidate)))
            {
                if (allocated != null)
                {
                    allocated.add(candidate);
                }
                return candidate;
            }
        }
        throw new ServiceException("自动生成产品编码失败，请稍后重试");
    }

    /** 新增导入校验：主数据/已存在编码本地缓存 */
    private static final class MaterialImportAddLookupCache
    {
        private final Map<String, Long> unitByName = new HashMap<>();
        private final Map<Long, FdUnit> unitById = new HashMap<>();
        private final Map<String, Long> wcByCode = new HashMap<>();
        /** 库房分类 ID → 衡水编码前缀 GZ/DZ/SJ（解析阶段生成编码用） */
        private final Map<Long, String> wcIdToPrefix = new HashMap<>();
        private final Map<String, Long> fcByCode = new HashMap<>();
        private final Map<String, Long> fcByHisId = new HashMap<>();
        private final Map<Long, String> fcIdToName = new HashMap<>();
        private final Map<String, Long> supplierByName = new HashMap<>();
        private final Map<String, Long> supplierByHisId = new HashMap<>();
        private final Map<String, Long> factoryByName = new HashMap<>();
        private final Map<String, Long> factoryByHisId = new HashMap<>();
        private final Set<Long> factoryIdSet = new HashSet<>();
        private final Map<String, Long> warehouseByCode = new HashMap<>();
        private final Set<String> existingCodes = new HashSet<>();
        private final Set<String> existingHisIds = new HashSet<>();
    }

    private MaterialImportAddLookupCache buildMaterialImportAddLookupCache(String tenantId, Set<String> hisIds, Set<String> codes)
    {
        MaterialImportAddLookupCache cache = new MaterialImportAddLookupCache();
        List<FdUnit> units = fdUnitMapper.selectFdUnitList(new FdUnit());
        if (units != null)
        {
            for (FdUnit u : units)
            {
                if (u == null || u.getUnitId() == null)
                {
                    continue;
                }
                cache.unitById.put(u.getUnitId(), u);
                String un = StringUtils.trim(u.getUnitName());
                if (StringUtils.isNotEmpty(un) && !cache.unitByName.containsKey(un))
                {
                    cache.unitByName.put(un, u.getUnitId());
                }
            }
        }
        List<FdWarehouseCategory> wcs = fdWarehouseCategoryMapper.selectFdWarehouseCategoryList(new FdWarehouseCategory());
        if (wcs != null)
        {
            for (FdWarehouseCategory wc : wcs)
            {
                if (wc == null || wc.getWarehouseCategoryId() == null)
                {
                    continue;
                }
                Long wcId = wc.getWarehouseCategoryId();
                String code = StringUtils.trim(wc.getWarehouseCategoryCode());
                if (StringUtils.isNotEmpty(code) && !cache.wcByCode.containsKey(code))
                {
                    cache.wcByCode.put(code, wcId);
                }
                if (!cache.wcIdToPrefix.containsKey(wcId))
                {
                    cache.wcIdToPrefix.put(wcId, resolveHsCodePrefix(wc.getWarehouseCategoryName()));
                }
            }
        }
        List<FdFinanceCategory> fcs = fdFinanceCategoryMapper.selectFdFinanceCategoryList(new FdFinanceCategory());
        if (fcs != null)
        {
            for (FdFinanceCategory fc : fcs)
            {
                if (fc == null || fc.getFinanceCategoryId() == null)
                {
                    continue;
                }
                Long fcId = fc.getFinanceCategoryId();
                String code = StringUtils.trim(fc.getFinanceCategoryCode());
                if (StringUtils.isNotEmpty(code) && !cache.fcByCode.containsKey(code))
                {
                    cache.fcByCode.put(code, fcId);
                }
                String his = normalizeHisIdStr(fc.getHisId());
                if (StringUtils.isNotEmpty(his) && !cache.fcByHisId.containsKey(his))
                {
                    cache.fcByHisId.put(his, fcId);
                }
                if (StringUtils.isNotEmpty(fc.getFinanceCategoryName()))
                {
                    cache.fcIdToName.put(fcId, fc.getFinanceCategoryName());
                }
            }
        }
        List<FdSupplier> suppliers = fdSupplierMapper.selectFdSupplierList(new FdSupplier());
        if (suppliers != null)
        {
            for (FdSupplier s : suppliers)
            {
                if (s == null || s.getId() == null)
                {
                    continue;
                }
                String name = StringUtils.trim(s.getName());
                if (StringUtils.isNotEmpty(name) && !cache.supplierByName.containsKey(name))
                {
                    cache.supplierByName.put(name, s.getId());
                }
                String his = normalizeHisIdStr(s.getHisId());
                if (StringUtils.isNotEmpty(his) && !cache.supplierByHisId.containsKey(his))
                {
                    cache.supplierByHisId.put(his, s.getId());
                }
            }
        }
        List<FdFactory> factories = fdFactoryMapper.selectFdFactoryList(new FdFactory());
        if (factories != null)
        {
            for (FdFactory f : factories)
            {
                if (f == null || f.getFactoryId() == null)
                {
                    continue;
                }
                cache.factoryIdSet.add(f.getFactoryId());
                String name = StringUtils.trim(f.getFactoryName());
                if (StringUtils.isNotEmpty(name) && !cache.factoryByName.containsKey(name))
                {
                    cache.factoryByName.put(name, f.getFactoryId());
                }
                String his = normalizeHisIdStr(f.getHisId());
                if (StringUtils.isNotEmpty(his) && !cache.factoryByHisId.containsKey(his))
                {
                    cache.factoryByHisId.put(his, f.getFactoryId());
                }
            }
        }
        List<FdWarehouse> warehouses = fdWarehouseMapper.selectFdWarehouseList(new FdWarehouse());
        if (warehouses != null)
        {
            for (FdWarehouse w : warehouses)
            {
                if (w == null || w.getId() == null)
                {
                    continue;
                }
                String code = StringUtils.trim(w.getCode());
                if (StringUtils.isNotEmpty(code) && !cache.warehouseByCode.containsKey(code))
                {
                    cache.warehouseByCode.put(code, w.getId());
                }
            }
        }
        if (codes != null && !codes.isEmpty())
        {
            List<String> codeList = new ArrayList<>(codes);
            for (int i = 0; i < codeList.size(); i += MATERIAL_IMPORT_EXIST_CHECK_CHUNK)
            {
                List<String> chunk = codeList.subList(i, Math.min(i + MATERIAL_IMPORT_EXIST_CHECK_CHUNK, codeList.size()));
                List<String> found = fdMaterialMapper.selectExistingCodesByTenant(tenantId, chunk);
                if (found != null)
                {
                    cache.existingCodes.addAll(found);
                }
            }
        }
        if (hisIds != null && !hisIds.isEmpty())
        {
            List<String> hisList = new ArrayList<>(hisIds);
            for (int i = 0; i < hisList.size(); i += MATERIAL_IMPORT_EXIST_CHECK_CHUNK)
            {
                List<String> chunk = hisList.subList(i, Math.min(i + MATERIAL_IMPORT_EXIST_CHECK_CHUNK, hisList.size()));
                List<String> found = fdMaterialMapper.selectExistingHisIdsByTenant(tenantId, chunk);
                if (found != null)
                {
                    cache.existingHisIds.addAll(found);
                }
            }
        }
        return cache;
    }

    private static final String MSG_TEMPLATE_DAMAGED_NO_ID = "未识别到档案ID，模板文件损坏，请重新下载后再导入";
    private static final String MSG_TEMPLATE_DAMAGED_BAD_ID = "档案ID不存在于系统内，模板文件损坏，请重新下载后再导入";
    private static final String MSG_CODE_NOT_UPDATED = "更新导入不会变更产品档案编码";

    /** 新增导入预览表头（与 V2.1 模板一致，用于失败列定位） */
    private static final String COL_ADD_CODE = "1产品编码（如不填写系统自动生成）";
    private static final String COL_ADD_NAME = "2产品名称";
    private static final String COL_ADD_SPECI = "3规格";
    private static final String COL_ADD_UNIT = "5单位";
    private static final String COL_ADD_PRICE = "6单价";
    private static final String COL_ADD_WC = "9库房分类编码";
    private static final String COL_ADD_FC = "10财务分类编码";
    private static final String COL_ADD_FACTORY = "11生产厂家";
    private static final String COL_ADD_SUPPLIER = "12供应商（名称与系统中供应商名称一致否则无法导入）";
    private static final String COL_ADD_WH = "26仓库编码（维护仓库定数监测）";
    private static final String COL_ADD_FC_HIS = "36HIS系统财务分类编码";
    private static final String COL_ADD_SUPPLIER_HIS = "37HIS系统供应商编码";
    private static final String COL_ADD_FACTORY_HIS = "38HIS系统生产厂家编码";

    @Override
    public Map<String, Object> validateMaterialImportUpdate(List<MaterialImportUpdateDto> list)
    {
        assertZqTcmMaterialBulkUpdateAllowed();
        clearMaterialUpdateImportValidation(list);
        ImportRowErrorCollector c = new ImportRowErrorCollector();
        List<String> warnings = new ArrayList<>();
        Set<String> missingFactories = new LinkedHashSet<>();
        String tenantId = SecurityUtils.requiredScopedTenantIdForSql();
        if (StringUtils.isEmpty(tenantId))
        {
            c.addGlobal("无法解析当前租户，请重新登录后重试");
            return buildMaterialUpdateImportResult(list, c, false, missingFactories, warnings);
        }
        if (list == null || list.isEmpty())
        {
            c.addGlobal("导入数据不能为空");
            return buildMaterialUpdateImportResult(list, c, false, missingFactories, warnings);
        }
        Map<String, FdFactory> factoryByName = new HashMap<>();
        boolean hasIdError = false;
        for (int i = 0; i < list.size(); i++)
        {
            MaterialImportUpdateDto row = list.get(i);
            int excelRow = i + 2;
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportUpdateRow(row);
            if (isMaterialImportUpdateRowBlank(row))
            {
                continue;
            }
            Long archiveId = row.resolveArchiveId();
            if (archiveId == null)
            {
                hasIdError = true;
                c.addRow(excelRow, MSG_TEMPLATE_DAMAGED_NO_ID);
                continue;
            }
            FdMaterial exist = fdMaterialMapper.selectFdMaterialById(archiveId);
            if (exist == null || !tenantId.equals(exist.getTenantId()))
            {
                hasIdError = true;
                c.addRow(excelRow, MSG_TEMPLATE_DAMAGED_BAD_ID);
                continue;
            }
            if (StringUtils.isEmpty(row.getName()))
            {
                c.addRow(excelRow, "耗材名称不能为空");
            }
            String excelCode = row.getCode();
            String dbCode = exist.getCode() == null ? null : exist.getCode().trim();
            if (StringUtils.isNotEmpty(excelCode) && StringUtils.isNotEmpty(dbCode) && !excelCode.equals(dbCode))
            {
                warnings.add("第" + excelRow + "行：" + MSG_CODE_NOT_UPDATED + "（系统编码 " + dbCode + "）");
            }
            if (StringUtils.isNotEmpty(row.getUnitName()))
            {
                /* 导入时自动新建，校验不拦截 */
            }
            else if (row.getUnitId() != null)
            {
                FdUnit u = fdUnitService.selectFdUnitByUnitId(row.getUnitId());
                if (u == null || !tenantId.equals(u.getTenantId()))
                {
                    c.addRow(excelRow, "单位ID「" + row.getUnitId() + "」不存在或不属于本租户");
                }
            }
            if (StringUtils.isNotEmpty(row.getFactoryName()) && !hasIdError)
            {
                FdFactory fac = factoryByName.get(row.getFactoryName());
                if (fac == null && !factoryByName.containsKey(row.getFactoryName()))
                {
                    fac = fdFactoryMapper.selectFdFactoryByTenantAndName(tenantId, row.getFactoryName());
                    factoryByName.put(row.getFactoryName(), fac);
                }
                if (fac == null)
                {
                    missingFactories.add(row.getFactoryName());
                }
            }
        }
        if (hasIdError)
        {
            missingFactories.clear();
        }
        boolean valid = c.getAllErrors().isEmpty() && missingFactories.isEmpty();
        fillMaterialUpdateImportValidation(list, c, valid, tenantId, missingFactories);
        return buildMaterialUpdateImportResult(list, c, valid, missingFactories, warnings);
    }

    @Override
    public List<MaterialImportUpdateDto> buildMaterialImportUpdateTemplate(FdMaterial query)
    {
        com.github.pagehelper.PageHelper.clearPage();
        if (query == null)
        {
            query = new FdMaterial();
        }
        query.setIncludeDisabledInList(true);
        List<FdMaterial> list = selectFdMaterialList(query);
        List<MaterialImportUpdateDto> rows = new ArrayList<>();
        if (list == null)
        {
            return rows;
        }
        for (FdMaterial m : list)
        {
            if (m == null || m.getId() == null)
            {
                continue;
            }
            MaterialImportUpdateDto row = new MaterialImportUpdateDto();
            row.setArchiveId(String.valueOf(m.getId()));
            row.setCode(m.getCode());
            row.setName(m.getName());
            row.setSpeci(m.getSpeci());
            row.setModel(m.getModel());
            if (m.getFdUnit() != null)
            {
                row.setUnitName(m.getFdUnit().getUnitName());
            }
            row.setPrice(m.getPrice());
            if (m.getFdFactory() != null)
            {
                row.setFactoryName(m.getFdFactory().getFactoryName());
            }
            row.setRegisterNo(m.getRegisterNo());
            row.setMedicalNo(m.getMedicalNo());
            row.setBrand(m.getBrand());
            row.setUdiNo(m.getUdiNo());
            row.setRegisterName(m.getRegisterName());
            row.setPeriodDate(m.getPeriodDate());
            row.setPackageSpeci(m.getPackageSpeci());
            row.setMinPackageQty(m.getMinPackageQty());
            row.setProducer(m.getProducer());
            row.setUseName(m.getUseName());
            row.setQuality(m.getQuality());
            row.setPermitNo(m.getPermitNo());
            row.setSunshineCode(m.getSunshineCode());
            rows.add(row);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createFactoriesForMaterialImport(List<String> names)
    {
        assertZqTcmMaterialBulkUpdateAllowed();
        String tenantId = SecurityUtils.requiredScopedTenantIdForSql();
        if (StringUtils.isEmpty(tenantId))
        {
            throw new ServiceException("无法解析当前租户，请重新登录后重试");
        }
        if (names == null || names.isEmpty())
        {
            throw new ServiceException("请勾选要创建的生产厂家");
        }
        int created = 0;
        int skipped = 0;
        List<String> createdNames = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String raw : names)
        {
            String name = StringUtils.sanitizeImportCell(raw);
            if (name == null || !seen.add(name))
            {
                continue;
            }
            FdFactory exist = fdFactoryMapper.selectFdFactoryByTenantAndName(tenantId, name);
            if (exist != null)
            {
                skipped++;
                continue;
            }
            try
            {
                FdFactory neu = new FdFactory();
                neu.setTenantId(tenantId);
                neu.setFactoryName(name);
                neu.setDelFlag(0);
                if (TenantEnum.HS_003 != TenantEnum.fromCustomerId(SecurityUtils.getCustomerId()))
                {
                    neu.setHisId(null);
                }
                fdFactoryService.insertFdFactory(neu);
                created++;
                createdNames.add(name);
            }
            catch (Exception e)
            {
                errors.add("「" + name + "」：" + e.getMessage());
            }
        }
        if (created == 0 && skipped == 0)
        {
            throw new ServiceException(errors.isEmpty() ? "没有可创建的生产厂家" : String.join("；", errors));
        }
        if (!errors.isEmpty() && created == 0)
        {
            throw new ServiceException(String.join("；", errors));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("created", created);
        result.put("skipped", skipped);
        result.put("createdNames", createdNames);
        result.put("errors", errors);
        StringBuilder msg = new StringBuilder();
        msg.append("已创建 ").append(created).append(" 个生产厂家");
        if (skipped > 0)
        {
            msg.append("，").append(skipped).append(" 个已存在已跳过");
        }
        if (!errors.isEmpty())
        {
            msg.append("。未成功：").append(String.join("；", errors));
        }
        result.put("msg", msg.toString());
        return result;
    }

    @Override
    public String importMaterialImportAdd(List<MaterialImportAddDto> list, String operName, boolean confirm)
    {
        if (!confirm)
        {
            throw new ServiceException("请先完成校验并在确认后再导入");
        }
        Map<String, Object> prep = prepareMaterialImportAddTask(list, operName);
        String taskId = String.valueOf(prep.get("taskId"));
        try
        {
            Map<String, Object> last = null;
            for (int guard = 0; guard < 100000; guard++)
            {
                last = importMaterialImportAddChunk(taskId, MATERIAL_IMPORT_CHUNK_SIZE);
                if (Boolean.TRUE.equals(last.get("finished")))
                {
                    break;
                }
            }
            int ok = last != null && last.get("imported") != null
                ? ((Number) last.get("imported")).intValue() : 0;
            return "耗材档案新增导入完成，共 " + ok + " 条";
        }
        finally
        {
            materialImportTaskStore.remove(taskId);
        }
    }

    @Override
    public Map<String, Object> prepareMaterialImportAddTask(List<MaterialImportAddDto> list, String operName)
    {
        if (list == null || list.isEmpty())
        {
            throw new ServiceException("导入数据不能为空");
        }
        String tenantId = SecurityUtils.requiredScopedTenantIdForSql();
        if (StringUtils.isEmpty(tenantId))
        {
            throw new ServiceException("无法解析当前租户，请重新登录后重试");
        }
        // 确认导入会重新读 Excel：必须再跑校验以写回 resolved* 与自动生成编码；通过后落库不再查字典
        Map<String, Object> v = validateMaterialImportAdd(list);
        if (!Boolean.TRUE.equals(v.get("valid")))
        {
            throw new ServiceException("库房分类等主数据未解析成功或校验未通过，请确认编码已在系统维护后重新「校验解析」");
        }
        int dataRows = 0;
        for (MaterialImportAddDto row : list)
        {
            if (row == null)
            {
                continue;
            }
            if (!isMaterialImportAddRowBlank(row))
            {
                if (StringUtils.isEmpty(StringUtils.trim(row.getCode()))
                    || row.getResolvedWarehouseCategoryId() == null
                    || row.getResolvedFactoryId() == null
                    || row.getResolvedSupplierId() == null
                    || row.getResolvedUnitId() == null
                    || row.getResolvedFinanceCategoryId() == null)
                {
                    throw new ServiceException("校验通过但主数据/编码未写回，请重新「校验解析」后再确认导入");
                }
                dataRows++;
            }
        }
        if (dataRows <= 0)
        {
            throw new ServiceException("没有可导入的有效明细行");
        }
        String taskId = materialImportTaskStore.putAdd(list, operName, tenantId, new HashSet<>(),
            new LinkedHashMap<>(), null, dataRows);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("taskId", taskId);
        out.put("total", dataRows);
        out.put("imported", 0);
        out.put("remaining", dataRows);
        out.put("finished", Boolean.FALSE);
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importMaterialImportAddChunk(String taskId, int limit)
    {
        MaterialImportTaskStore.AddTask task = materialImportTaskStore.getAdd(taskId);
        if (task == null || task.list == null)
        {
            throw new ServiceException("导入任务不存在或已过期，请重新确认导入");
        }
        int chunk = limit > 0 ? limit : MATERIAL_IMPORT_CHUNK_SIZE;
        int i = Math.max(0, task.nextOffset);
        int processed = 0;
        List<FdMaterial> batch = new ArrayList<>(Math.min(chunk, 256));
        Date now = DateUtils.getNowDate();
        String createByName = com.spd.common.utils.SecurityUtils.getUsernameSafe();
        // 校验已通过：此处只映射字段 + 批量 INSERT，不再查库房分类/厂家/编码
        while (i < task.list.size() && processed < chunk)
        {
            MaterialImportAddDto row = task.list.get(i);
            i++;
            if (row == null || isMaterialImportAddRowBlank(row))
            {
                continue;
            }
            batch.add(buildMaterialForImportAddFast(row, task, now, createByName));
            processed++;
            task.imported++;
        }
        task.nextOffset = i;
        flushMaterialImportAddBatch(batch);
        boolean finished = task.nextOffset >= task.list.size() || task.imported >= task.dataRows;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("taskId", taskId);
        out.put("total", task.dataRows);
        out.put("imported", task.imported);
        out.put("remaining", Math.max(0, task.dataRows - task.imported));
        out.put("finished", finished);
        if (finished)
        {
            markMaterialAddImportSuccess(task.list);
            out.put("msg", "耗材档案新增导入完成，共 " + task.imported + " 条");
            materialImportTaskStore.remove(taskId);
        }
        return out;
    }

    private void flushMaterialImportAddBatch(List<FdMaterial> batch)
    {
        if (batch == null || batch.isEmpty())
        {
            return;
        }
        for (int from = 0; from < batch.size(); from += MATERIAL_IMPORT_BATCH_INSERT_SIZE)
        {
            int to = Math.min(from + MATERIAL_IMPORT_BATCH_INSERT_SIZE, batch.size());
            try
            {
                fdMaterialMapper.batchInsertFdMaterialForImport(batch.subList(from, to));
            }
            catch (Exception ex)
            {
                String tip = extractMysqlDataTruncationTip(ex);
                if (StringUtils.isNotEmpty(tip))
                {
                    throw new ServiceException(tip);
                }
                throw ex;
            }
        }
    }

    /** 把 MySQL Data truncation 转成可读提示（含列名与批内行号） */
    private static String extractMysqlDataTruncationTip(Throwable ex)
    {
        Throwable t = ex;
        while (t != null)
        {
            String msg = t.getMessage();
            if (msg != null && msg.contains("Data truncation") && msg.contains("Data too long for column"))
            {
                // Data too long for column 'speci' at row 154
                int colFrom = msg.indexOf("column '");
                int colTo = colFrom >= 0 ? msg.indexOf("'", colFrom + 8) : -1;
                String col = (colFrom >= 0 && colTo > colFrom) ? msg.substring(colFrom + 8, colTo) : "未知列";
                String label = "speci".equals(col) ? "规格(speci)"
                    : "model".equals(col) ? "型号(model)"
                    : "name".equals(col) ? "产品名称(name)"
                    : "package_speci".equals(col) ? "包装规格(package_speci)"
                    : col;
                int rowFrom = msg.indexOf("at row ");
                String rowHint = rowFrom >= 0 ? msg.substring(rowFrom) : "";
                return "字段超长无法写入：" + label + "（" + rowHint + "）。请缩短该字段后重新校验导入。";
            }
            t = t.getCause();
        }
        return null;
    }

    private static void assertImportFieldMaxLen(ImportRowErrorCollector c, int excelRow, String col,
        String value, int maxLen, String label)
    {
        if (c == null || StringUtils.isEmpty(value) || maxLen <= 0)
        {
            return;
        }
        String v = value.trim();
        if (v.length() <= maxLen)
        {
            return;
        }
        c.addRow(excelRow, col, label + "长度不能超过" + maxLen + "个字符（当前" + v.length() + "）");
    }

    /** 确认导入专用：仅用校验阶段写回的编码与 resolved*，不做字典查询 */
    private FdMaterial buildMaterialForImportAddFast(MaterialImportAddDto row, MaterialImportTaskStore.AddTask task,
        Date now, String createByName)
    {
        String code = StringUtils.trim(row.getCode());
        if (StringUtils.isEmpty(code))
        {
            throw new ServiceException("导入数据缺少产品编码，请重新校验解析后再导入");
        }
        if (row.getResolvedWarehouseCategoryId() == null || row.getResolvedFactoryId() == null
            || row.getResolvedSupplierId() == null || row.getResolvedUnitId() == null
            || row.getResolvedFinanceCategoryId() == null)
        {
            throw new ServiceException("导入数据主数据未解析完整，请重新校验解析后再导入");
        }
        FdMaterial m = new FdMaterial();
        m.setTenantId(task.tenantId);
        String hisRow = normalizeHisIdStr(row.getHisId());
        m.setHisId(StringUtils.isEmpty(hisRow) ? null : hisRow);
        m.setCode(code);
        m.setName(StringUtils.trim(row.getName()));
        m.setSpeci(trimToNull(row.getSpeci()));
        m.setModel(trimToNull(row.getModel()));
        m.setPrice(row.getPrice());
        m.setPackageSpeci(trimToNull(row.getPackageSpeci()));
        m.setIsWay(trimToNull(row.getIsWay()));
        m.setRegisterName(trimToNull(row.getRegisterName()));
        m.setRegisterNo(trimToNull(row.getRegisterNo()));
        m.setPeriodDate(row.getPeriodDate());
        m.setSuccessfulPrice(row.getSuccessfulPrice());
        m.setSuccessfulNo(trimToNull(row.getSuccessfulNo()));
        m.setBrand(trimToNull(row.getBrand()));
        m.setProducer(trimToNull(row.getProducer()));
        m.setUdiNo(trimToNull(row.getUdiNo()));
        m.setMedicalName(trimToNull(row.getMedicalName()));
        m.setMedicalNo(trimToNull(row.getMedicalNo()));
        m.setSunshineCode(trimToNull(row.getSunshineCode()));
        m.setIsProcure(trimToNull(row.getIsProcure()));
        m.setIsGz(trimToNull(row.getIsGz()));
        m.setIsFollow(trimToNull(row.getIsFollow()));
        m.setIsTemporaryPurchase(trimToNull(row.getIsTemporaryPurchase()));
        m.setIsBilling(trimToNull(row.getIsBilling()));
        m.setIsMonitor(trimToNull(row.getIsMonitor()));
        m.setFactoryId(row.getResolvedFactoryId());
        m.setFinanceCategoryId(row.getResolvedFinanceCategoryId());
        m.setStoreroomId(row.getResolvedWarehouseCategoryId());
        m.setSupplierId(row.getResolvedSupplierId());
        m.setDefaultWarehouseId(row.getResolvedDefaultWarehouseId());
        m.setUnitId(row.getResolvedUnitId());
        m.setSelectionReason("Excel新增导入");
        m.setReferredName(resolveReferredNameCached(m.getName(), task));
        m.setCreateBy(StringUtils.isNotEmpty(task.operName) ? task.operName : SecurityUtils.getUserIdStr());
        m.setCreateByName(createByName);
        m.setCreateTime(now);
        sanitizeUdiNo(m);
        return m;
    }

    private String resolveReferredNameCached(String name, MaterialImportTaskStore.AddTask task)
    {
        if (StringUtils.isEmpty(name))
        {
            return "";
        }
        Map<String, String> cache = task.referredNameCache;
        if (cache == null)
        {
            cache = new HashMap<>();
            task.referredNameCache = cache;
        }
        String hit = cache.get(name);
        if (hit != null)
        {
            return hit;
        }
        String initials = PinyinUtils.getPinyinInitials(name);
        cache.put(name, initials);
        return initials;
    }

    private MaterialImportTaskStore.CodeSeq buildImportCodeSeq(String tenantId)
    {
        MaterialImportTaskStore.CodeSeq seq = new MaterialImportTaskStore.CodeSeq();
        com.github.pagehelper.PageHelper.clearPage();
        Integer gz = fdMaterialMapper.selectMaxHsPrefixCodeNum(tenantId, HS_PREFIX_GZ);
        Integer dz = fdMaterialMapper.selectMaxHsPrefixCodeNum(tenantId, HS_PREFIX_DZ);
        Integer sj = fdMaterialMapper.selectMaxHsPrefixCodeNum(tenantId, HS_PREFIX_SJ);
        seq.gzNext = (gz == null ? 0 : gz.intValue()) + 1;
        seq.dzNext = (dz == null ? 0 : dz.intValue()) + 1;
        seq.sjNext = (sj == null ? 0 : sj.intValue()) + 1;
        // 非前缀编码：只查一次最大 6 位号，后续内存递增（避免每行扫全表）
        String plainSeed = generateMaterialCode();
        try
        {
            seq.plainNext = Integer.parseInt(plainSeed);
        }
        catch (Exception ignore)
        {
            seq.plainNext = 100000;
        }
        return seq;
    }

    @Override
    public String importMaterialImportUpdate(List<MaterialImportUpdateDto> list, String operName, boolean confirm)
    {
        assertZqTcmMaterialBulkUpdateAllowed();
        if (!confirm)
        {
            throw new ServiceException("请先完成校验并在确认后再导入");
        }
        Map<String, Object> prep = prepareMaterialImportUpdateTask(list, operName);
        String taskId = String.valueOf(prep.get("taskId"));
        try
        {
            Map<String, Object> last = null;
            for (int guard = 0; guard < 100000; guard++)
            {
                last = importMaterialImportUpdateChunk(taskId, MATERIAL_IMPORT_CHUNK_SIZE);
                if (Boolean.TRUE.equals(last.get("finished")))
                {
                    break;
                }
            }
            int ok = last != null && last.get("imported") != null
                ? ((Number) last.get("imported")).intValue() : 0;
            return "耗材档案更新导入完成，共 " + ok + " 条";
        }
        finally
        {
            materialImportTaskStore.remove(taskId);
        }
    }

    @Override
    public Map<String, Object> prepareMaterialImportUpdateTask(List<MaterialImportUpdateDto> list, String operName)
    {
        assertZqTcmMaterialBulkUpdateAllowed();
        if (list == null || list.isEmpty())
        {
            throw new ServiceException("导入数据不能为空");
        }
        String tenantId = SecurityUtils.requiredScopedTenantIdForSql();
        if (StringUtils.isEmpty(tenantId))
        {
            throw new ServiceException("无法解析当前租户，请重新登录后重试");
        }
        Map<String, Object> v = validateMaterialImportUpdate(list);
        if (!Boolean.TRUE.equals(v.get("valid")))
        {
            throw new ServiceException("主数据未解析成功或校验未通过，请重新「校验解析」后再确认导入");
        }
        int dataRows = 0;
        for (MaterialImportUpdateDto row : list)
        {
            if (row == null)
            {
                continue;
            }
            if (!isMaterialImportUpdateRowBlank(row))
            {
                dataRows++;
            }
        }
        if (dataRows <= 0)
        {
            throw new ServiceException("没有可导入的有效明细行");
        }
        Map<String, Long> unitCache = new LinkedHashMap<>();
        Map<String, Long> factoryCache = new LinkedHashMap<>();
        String taskId = materialImportTaskStore.putUpdate(list, operName, tenantId, unitCache, factoryCache, dataRows);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("taskId", taskId);
        out.put("total", dataRows);
        out.put("imported", 0);
        out.put("remaining", dataRows);
        out.put("finished", Boolean.FALSE);
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importMaterialImportUpdateChunk(String taskId, int limit)
    {
        MaterialImportTaskStore.UpdateTask task = materialImportTaskStore.getUpdate(taskId);
        if (task == null || task.list == null)
        {
            throw new ServiceException("导入任务不存在或已过期，请重新确认导入");
        }
        int chunk = limit > 0 ? limit : MATERIAL_IMPORT_CHUNK_SIZE;
        int i = Math.max(0, task.nextOffset);
        int processed = 0;
        while (i < task.list.size() && processed < chunk)
        {
            MaterialImportUpdateDto row = task.list.get(i);
            i++;
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportUpdateRow(row);
            if (isMaterialImportUpdateRowBlank(row))
            {
                continue;
            }
            Long archiveId = row.resolveArchiveId();
            FdMaterial full = archiveId == null ? null : fdMaterialMapper.selectFdMaterialById(archiveId);
            if (full == null || StringUtils.isEmpty(task.tenantId) || !task.tenantId.equals(full.getTenantId()))
            {
                continue;
            }
            applyMaterialImportUpdateFields(full, row, task.tenantId, task.unitNameToIdCache, task.factoryNameToIdCache);
            full.setUpdateBy(task.operName);
            updateFdMaterial(full);
            processed++;
            task.imported++;
        }
        task.nextOffset = i;
        boolean finished = task.nextOffset >= task.list.size() || task.imported >= task.dataRows;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("taskId", taskId);
        out.put("total", task.dataRows);
        out.put("imported", task.imported);
        out.put("remaining", Math.max(0, task.dataRows - task.imported));
        out.put("finished", finished);
        if (finished)
        {
            markMaterialUpdateImportSuccess(task.list);
            out.put("msg", "耗材档案更新导入完成，共 " + task.imported + " 条");
            materialImportTaskStore.remove(taskId);
        }
        return out;
    }

    /**
     * 新增导入报错行号：与预览「序号」一致（从 1 起），不要用 Excel 物理行号
     * （V2.1 表头在第 3 行，物理行 = 序号 + 3，易造成「序号 2 / 提示第 5 行」错位）。
     */
    private static int materialImportAddExcelRow(int listIndex)
    {
        return listIndex + 1;
    }

    private static boolean isMaterialImportAddRowBlank(MaterialImportAddDto row)
    {
        if (row == null)
        {
            return true;
        }
        String codeTrim = row.getCode() == null ? "" : row.getCode().trim();
        return StringUtils.isEmpty(normalizeHisIdStr(row.getHisId()))
            && StringUtils.isEmpty(StringUtils.trim(row.getName()))
            && StringUtils.isEmpty(codeTrim)
            && StringUtils.isEmpty(StringUtils.trim(row.getSupplierName()))
            && StringUtils.isEmpty(StringUtils.trim(row.getWarehouseCategoryCode()));
    }

    /** 空串或仅空白视为 null，避免把必填从业务上写死到库字段 */
    private static String trimToNull(String s)
    {
        if (s == null)
        {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static boolean isMaterialImportUpdateRowBlank(MaterialImportUpdateDto row)
    {
        if (row == null)
        {
            return true;
        }
        return StringUtils.isEmpty(StringUtils.sanitizeImportCell(row.getArchiveId()))
            && StringUtils.isEmpty(row.getName());
    }

    private static void normalizeMaterialImportAddRow(MaterialImportAddDto row)
    {
        if (row == null)
        {
            return;
        }
        row.setHisId(normalizeHisIdStr(row.getHisId()));
        row.setFactoryHisId(normalizeHisIdStr(row.getFactoryHisId()));
        row.setFinanceHisId(normalizeHisIdStr(row.getFinanceHisId()));
        row.setSupplierHisId(normalizeHisIdStr(row.getSupplierHisId()));
        row.setCode(trimToNull(row.getCode()));
        row.setName(trimToNull(row.getName()));
        row.setSpeci(trimToNull(row.getSpeci()));
        row.setModel(trimToNull(row.getModel()));
        row.setUnitName(trimToNull(row.getUnitName()));
        row.setPackageSpeci(trimToNull(row.getPackageSpeci()));
        row.setIsWay(trimToNull(row.getIsWay()));
        row.setWarehouseCategoryCode(trimToNull(row.getWarehouseCategoryCode()));
        row.setFinanceCategoryCode(trimToNull(row.getFinanceCategoryCode()));
        row.setFactoryName(trimToNull(row.getFactoryName()));
        row.setSupplierName(trimToNull(row.getSupplierName()));
        row.setRegisterName(trimToNull(row.getRegisterName()));
        row.setRegisterNo(trimToNull(row.getRegisterNo()));
        row.setSuccessfulNo(trimToNull(row.getSuccessfulNo()));
        row.setBrand(trimToNull(row.getBrand()));
        row.setProducer(trimToNull(row.getProducer()));
        row.setUdiNo(trimToNull(row.getUdiNo()));
        row.setMedicalName(trimToNull(row.getMedicalName()));
        row.setMedicalNo(trimToNull(row.getMedicalNo()));
        row.setSunshineCode(trimToNull(row.getSunshineCode()));
        row.setSunshineSpecCode(trimToNull(row.getSunshineSpecCode()));
        row.setWarehouseCode(trimToNull(row.getWarehouseCode()));
        row.setHisChargeItemCode(trimToNull(row.getHisChargeItemCode()));
        row.setHisChargeItemName(trimToNull(row.getHisChargeItemName()));
        row.setHisChargeItemSpeci(trimToNull(row.getHisChargeItemSpeci()));
        row.setIsProcure(parseImportYnFlag(row.getIsProcure()));
        row.setIsFollow(parseImportYnFlag(row.getIsFollow()));
        row.setIsTemporaryPurchase(parseImportYnFlag(row.getIsTemporaryPurchase()));
        row.setIsBilling(parseImportYnFlag(row.getIsBilling()));
        row.setIsMonitor(parseImportYnFlag(row.getIsMonitor()));
        row.setIsGz(parseImportGzFlag(row.getIsGz()));
    }

    /** 是/否、1/0 → 系统 1/2；空保持 null */
    private static String parseImportYnFlag(String raw)
    {
        String v = trimToNull(raw);
        if (v == null)
        {
            return null;
        }
        String s = v.trim();
        if ("是".equals(s) || "Y".equalsIgnoreCase(s) || "YES".equalsIgnoreCase(s) || "1".equals(s) || "true".equalsIgnoreCase(s))
        {
            return "1";
        }
        if ("否".equals(s) || "N".equalsIgnoreCase(s) || "NO".equalsIgnoreCase(s) || "0".equals(s) || "2".equals(s)
            || "false".equalsIgnoreCase(s))
        {
            return "2";
        }
        return s;
    }

    /** 高值：模板 1=高值/0=低值；也支持是/否；系统 1=高值 2=低值 */
    private static String parseImportGzFlag(String raw)
    {
        String v = trimToNull(raw);
        if (v == null)
        {
            return null;
        }
        String s = v.trim();
        if ("1".equals(s) || "是".equals(s) || "高值".equals(s) || "Y".equalsIgnoreCase(s))
        {
            return "1";
        }
        if ("0".equals(s) || "2".equals(s) || "否".equals(s) || "低值".equals(s) || "N".equalsIgnoreCase(s))
        {
            return "2";
        }
        return s;
    }

    private static void normalizeMaterialImportUpdateRow(MaterialImportUpdateDto row)
    {
        if (row == null)
        {
            return;
        }
        row.setArchiveId(StringUtils.sanitizeImportCell(row.getArchiveId()));
        row.setCode(StringUtils.sanitizeImportCell(row.getCode()));
        row.setName(StringUtils.sanitizeImportCell(row.getName()));
        row.setSpeci(StringUtils.sanitizeImportCell(row.getSpeci()));
        row.setModel(StringUtils.sanitizeImportCell(row.getModel()));
        row.setUnitName(StringUtils.sanitizeImportCell(row.getUnitName()));
        row.setFactoryName(StringUtils.sanitizeImportCell(row.getFactoryName()));
        row.setRegisterNo(StringUtils.sanitizeImportCell(row.getRegisterNo()));
        row.setMedicalNo(StringUtils.sanitizeImportCell(row.getMedicalNo()));
        row.setBrand(StringUtils.sanitizeImportCell(row.getBrand()));
        row.setUdiNo(StringUtils.sanitizeImportCell(row.getUdiNo()));
        row.setRegisterName(StringUtils.sanitizeImportCell(row.getRegisterName()));
        row.setPackageSpeci(StringUtils.sanitizeImportCell(row.getPackageSpeci()));
        row.setProducer(StringUtils.sanitizeImportCell(row.getProducer()));
        row.setUseName(StringUtils.sanitizeImportCell(row.getUseName()));
        row.setQuality(StringUtils.sanitizeImportCell(row.getQuality()));
        row.setPermitNo(StringUtils.sanitizeImportCell(row.getPermitNo()));
        row.setSunshineCode(StringUtils.sanitizeImportCell(row.getSunshineCode()));
    }

    private void applyMaterialImportUpdateFields(FdMaterial full, MaterialImportUpdateDto row, String tenantId,
        Map<String, Long> unitNameToIdCache, Map<String, Long> factoryNameToIdCache)
    {
        String newName = row.getName();
        if (StringUtils.isNotEmpty(newName) && !newName.equals(full.getName()))
        {
            full.setName(newName);
            full.setReferredName(PinyinUtils.getPinyinInitials(newName));
        }
        else if (StringUtils.isNotEmpty(newName))
        {
            full.setName(newName);
        }
        if (row.getSpeci() != null)
        {
            full.setSpeci(row.getSpeci());
        }
        if (row.getModel() != null)
        {
            full.setModel(row.getModel());
        }
        if (StringUtils.isNotEmpty(row.getUnitName()))
        {
            full.setUnitId(resolveOrCreateUnitForMaterialImport(tenantId, row.getUnitName(), unitNameToIdCache));
        }
        else if (row.getUnitId() != null)
        {
            full.setUnitId(row.getUnitId());
        }
        if (row.getPrice() != null)
        {
            full.setPrice(row.getPrice());
        }
        if (StringUtils.isNotEmpty(row.getFactoryName()))
        {
            Long fid = factoryNameToIdCache.get(row.getFactoryName());
            if (fid == null)
            {
                FdFactory fac = fdFactoryMapper.selectFdFactoryByTenantAndName(tenantId, row.getFactoryName());
                if (fac == null || fac.getFactoryId() == null)
                {
                    throw new ServiceException("生产厂家「" + row.getFactoryName() + "」不存在，请先勾选创建后再导入");
                }
                fid = fac.getFactoryId();
                factoryNameToIdCache.put(row.getFactoryName(), fid);
            }
            full.setFactoryId(fid);
        }
        if (row.getRegisterNo() != null)
        {
            full.setRegisterNo(row.getRegisterNo());
        }
        if (row.getMedicalNo() != null)
        {
            full.setMedicalNo(row.getMedicalNo());
        }
        if (row.getBrand() != null)
        {
            full.setBrand(row.getBrand());
        }
        if (row.getUdiNo() != null)
        {
            full.setUdiNo(row.getUdiNo());
        }
        if (row.getRegisterName() != null)
        {
            full.setRegisterName(row.getRegisterName());
        }
        if (row.getPeriodDate() != null)
        {
            full.setPeriodDate(row.getPeriodDate());
        }
        if (row.getPackageSpeci() != null)
        {
            full.setPackageSpeci(row.getPackageSpeci());
        }
        if (row.getMinPackageQty() != null)
        {
            full.setMinPackageQty(row.getMinPackageQty());
        }
        if (row.getProducer() != null)
        {
            full.setProducer(row.getProducer());
        }
        if (row.getUseName() != null)
        {
            full.setUseName(row.getUseName());
        }
        if (row.getQuality() != null)
        {
            full.setQuality(row.getQuality());
        }
        if (row.getPermitNo() != null)
        {
            full.setPermitNo(row.getPermitNo());
        }
        if (row.getSunshineCode() != null)
        {
            full.setSunshineCode(row.getSunshineCode());
        }
    }

    private static String normalizeHisIdStr(String raw)
    {
        if (raw == null)
        {
            return "";
        }
        String s = raw.trim();
        if (s.isEmpty())
        {
            return "";
        }
        if (s.matches("\\d+\\.0+"))
        {
            return s.substring(0, s.indexOf('.'));
        }
        return s;
    }

    private void clearMaterialAddImportValidation(List<MaterialImportAddDto> list)
    {
        if (list == null)
        {
            return;
        }
        for (MaterialImportAddDto r : list)
        {
            if (r != null)
            {
                r.setValidationResult(null);
            }
        }
    }

    private void clearMaterialUpdateImportValidation(List<MaterialImportUpdateDto> list)
    {
        if (list == null)
        {
            return;
        }
        for (MaterialImportUpdateDto r : list)
        {
            if (r != null)
            {
                r.setValidationResult(null);
            }
        }
    }

    private void fillMaterialAddImportValidation(List<MaterialImportAddDto> list, ImportRowErrorCollector c, boolean fileValid)
    {
        if (list == null)
        {
            return;
        }
        for (int i = 0; i < list.size(); i++)
        {
            int excelRow = materialImportAddExcelRow(i);
            MaterialImportAddDto row = list.get(i);
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportAddRow(row);
            if (isMaterialImportAddRowBlank(row))
            {
                row.setValidationResult("空行（已跳过）");
                continue;
            }
            List<String> msgs = c.getRowMessages(excelRow);
            if (!msgs.isEmpty())
            {
                // 仅本行有问题：标未通过；其它行照常显示各自结果（不因整单失败被带过）
                row.setValidationResult("未通过：" + String.join("；", msgs));
            }
            else if (StringUtils.isNotEmpty(StringUtils.trim(row.getUnitName()))
                && row.getResolvedUnitId() == null)
            {
                row.setValidationResult("校验通过（单位「" + StringUtils.trim(row.getUnitName()) + "」将在导入时自动新建）");
            }
            else
            {
                row.setValidationResult("校验通过");
            }
        }
    }

    private void fillMaterialUpdateImportValidation(List<MaterialImportUpdateDto> list, ImportRowErrorCollector c, boolean fileValid,
        String tenantId, Set<String> missingFactories)
    {
        if (list == null)
        {
            return;
        }
        Set<String> missing = missingFactories != null ? missingFactories : new LinkedHashSet<>();
        for (int i = 0; i < list.size(); i++)
        {
            int excelRow = i + 2;
            MaterialImportUpdateDto row = list.get(i);
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportUpdateRow(row);
            if (isMaterialImportUpdateRowBlank(row))
            {
                row.setValidationResult("空行（已跳过）");
                continue;
            }
            List<String> msgs = new ArrayList<>(c.getRowMessages(excelRow));
            if (StringUtils.isNotEmpty(row.getFactoryName()) && missing.contains(row.getFactoryName()))
            {
                msgs.add("生产厂家「" + row.getFactoryName() + "」系统中不存在，请勾选创建后再导入");
            }
            if (StringUtils.isNotEmpty(row.getUnitName()))
            {
                FdUnit existingUnit = StringUtils.isEmpty(tenantId) ? null
                    : fdUnitMapper.selectFdUnitByTenantAndUnitName(tenantId, row.getUnitName());
                if (existingUnit == null)
                {
                    msgs.add("单位「" + row.getUnitName() + "」将在导入时自动新建");
                }
            }
            Long archiveId = row.resolveArchiveId();
            if (archiveId != null && StringUtils.isNotEmpty(row.getCode()))
            {
                FdMaterial exist = fdMaterialMapper.selectFdMaterialById(archiveId);
                String dbCode = exist == null || exist.getCode() == null ? null : exist.getCode().trim();
                if (StringUtils.isNotEmpty(dbCode) && !row.getCode().equals(dbCode))
                {
                    msgs.add(MSG_CODE_NOT_UPDATED + "（系统编码 " + dbCode + "）");
                }
            }
            if (!msgs.isEmpty())
            {
                row.setValidationResult("未通过：" + String.join("；", msgs));
            }
            else
            {
                // 本行无错即显示通过；整单是否可导入仍由 valid 控制
                row.setValidationResult("校验通过");
            }
        }
    }

    private void markMaterialAddImportSuccess(List<MaterialImportAddDto> list)
    {
        if (list == null)
        {
            return;
        }
        for (MaterialImportAddDto row : list)
        {
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportAddRow(row);
            if (isMaterialImportAddRowBlank(row))
            {
                row.setValidationResult("空行（已跳过）");
            }
            else
            {
                row.setValidationResult("导入成功");
            }
        }
    }

    private void markMaterialUpdateImportSuccess(List<MaterialImportUpdateDto> list)
    {
        if (list == null)
        {
            return;
        }
        for (MaterialImportUpdateDto row : list)
        {
            if (row == null)
            {
                continue;
            }
            normalizeMaterialImportUpdateRow(row);
            if (isMaterialImportUpdateRowBlank(row))
            {
                row.setValidationResult("空行（已跳过）");
            }
            else
            {
                row.setValidationResult("导入成功");
            }
        }
    }

    private Map<String, Object> buildMaterialAddImportResult(List<MaterialImportAddDto> list, ImportRowErrorCollector c, boolean valid)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("valid", valid);
        result.put("errors", c.getAllErrors());
        int total = list != null ? list.size() : 0;
        result.put("totalRows", total);
        int dataRows = 0;
        if (list != null)
        {
            for (MaterialImportAddDto r : list)
            {
                if (r != null && !isMaterialImportAddRowBlank(r))
                {
                    dataRows++;
                }
            }
        }
        result.put("dataRows", dataRows);
        // 新增导入：始终 compact 回写本地上传预览，避免 full 预览用 DTO 列名/空值整表覆盖导致「点解析后明细变空、列名错乱」
        result.put("previewMode", "compact");
        List<Map<String, Object>> rowValidations = new ArrayList<>(list != null ? list.size() : 0);
        if (list != null)
        {
            for (int i = 0; i < list.size(); i++)
            {
                MaterialImportAddDto r = list.get(i);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("index", i);
                boolean blank = r == null || isMaterialImportAddRowBlank(r);
                m.put("blank", blank);
                if (r != null && r.getValidationResult() != null)
                {
                    m.put("数据校验结果", r.getValidationResult());
                    m.put("validationResult", r.getValidationResult());
                }
                int excelRow = materialImportAddExcelRow(i);
                java.util.Set<String> errCols = c.getRowErrorColumns(excelRow);
                if (errCols != null && !errCols.isEmpty())
                {
                    m.put("_errorColumns", new ArrayList<>(errCols));
                }
                rowValidations.add(m);
            }
        }
        result.put("rowValidations", rowValidations);
        result.put("previewRows", Collections.emptyList());
        return result;
    }

    /**
     * 按名称解析单位；不存在则新建（同文件内同名单位复用缓存）。
     */
    private Long resolveOrCreateUnitForMaterialImport(String tenantId, String unitNameTrim, java.util.Map<String, Long> cache)
    {
        if (cache.containsKey(unitNameTrim))
        {
            return cache.get(unitNameTrim);
        }
        FdUnit existing = fdUnitMapper.selectFdUnitByTenantAndUnitName(tenantId, unitNameTrim);
        if (existing != null)
        {
            cache.put(unitNameTrim, existing.getUnitId());
            return existing.getUnitId();
        }
        FdUnit neu = new FdUnit();
        neu.setTenantId(tenantId);
        neu.setUnitName(unitNameTrim);
        neu.setDelFlag(0);
        fdUnitService.insertFdUnit(neu);
        Long id = neu.getUnitId();
        if (id == null)
        {
            throw new ServiceException("自动创建单位「" + unitNameTrim + "」失败");
        }
        cache.put(unitNameTrim, id);
        return id;
    }

    private Map<String, Object> buildMaterialUpdateImportResult(List<MaterialImportUpdateDto> list, ImportRowErrorCollector c, boolean valid,
        Set<String> missingFactories, List<String> warnings)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("valid", valid);
        result.put("errors", c.getAllErrors());
        result.put("warnings", warnings != null ? warnings : new ArrayList<>());
        result.put("missingFactories", missingFactories != null ? new ArrayList<>(missingFactories) : new ArrayList<>());
        if (list != null)
        {
            result.put("totalRows", list.size());
        }
        else
        {
            result.put("totalRows", 0);
        }
        result.put("previewRows", ExcelUtil.buildImportPreviewMaps(MaterialImportUpdateDto.class, list, 0));
        return result;
    }
}
