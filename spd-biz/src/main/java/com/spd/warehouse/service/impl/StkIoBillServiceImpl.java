package com.spd.warehouse.service.impl;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.alibaba.fastjson2.JSON;
import com.spd.caigou.domain.PurchaseOrder;
import com.spd.caigou.domain.PurchaseOrderEntry;
import com.spd.caigou.mapper.PurchaseOrderMapper;
import com.spd.common.core.page.TotalInfo;
import com.spd.common.enums.TenantEnum;
import com.spd.common.exception.DocRefQtyValidationException;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.DateUtils;
import com.spd.common.utils.MasterDetailValidateUtil;
import com.spd.common.utils.PageUtils;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.rule.FillRuleUtil;
import com.spd.department.domain.BasApply;
import com.spd.department.domain.BasApplyEntry;
import com.spd.department.domain.WhWarehouseApply;
import com.spd.department.domain.WhWarehouseApplyEntry;
import com.spd.department.service.IWhWarehouseApplyService;
import com.spd.department.service.IDepPurchaseApplyService;
import com.spd.department.domain.DepPurchaseApply;
import com.spd.department.domain.DepPurchaseApplyEntry;
import com.spd.department.domain.HcKsFlow;
import com.spd.department.domain.StkDepInventory;
import com.spd.department.mapper.BasApplyMapper;
import com.spd.department.mapper.WhWarehouseApplyMapper;
import com.spd.department.mapper.HcKsFlowMapper;
import com.spd.department.mapper.StkDepInventoryMapper;
import com.spd.foundation.domain.FdFactory;
import com.spd.foundation.domain.FdFinanceCategory;
import com.spd.foundation.domain.FdMaterial;
import com.spd.foundation.domain.FdSupplier;
import com.spd.foundation.domain.FdUnit;
import com.spd.foundation.domain.FdWarehouse;
import com.spd.foundation.domain.FdDepartment;
import com.spd.foundation.domain.FdWarehouseCategory;
import com.spd.foundation.util.WarehouseStatusUtil;
import com.spd.foundation.mapper.FdFactoryMapper;
import com.spd.foundation.mapper.FdFinanceCategoryMapper;
import com.spd.foundation.mapper.FdMaterialMapper;
import com.spd.foundation.mapper.FdSupplierMapper;
import com.spd.foundation.mapper.FdUnitMapper;
import com.spd.foundation.mapper.FdWarehouseMapper;
import com.spd.foundation.mapper.FdDepartmentMapper;
import com.spd.foundation.mapper.FdWarehouseCategoryMapper;
import com.spd.foundation.service.IMsunHisBillPushService;
import com.spd.warehouse.domain.HcCkFlow;
import com.spd.warehouse.domain.StkBatch;
import com.spd.warehouse.domain.StkInventory;
import com.spd.warehouse.mapper.HcCkFlowMapper;
import com.spd.warehouse.mapper.StkBatchMapper;
import com.spd.warehouse.mapper.StkInventoryMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Objects;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.spd.common.utils.StringUtils;
import com.spd.common.utils.MoneyScaleUtils;
import com.spd.common.utils.http.HttpUtils;
import org.springframework.transaction.annotation.Transactional;
import javax.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.spd.warehouse.constants.HcDocBillRefType;
import com.spd.warehouse.domain.HcDocBillRef;
import com.spd.warehouse.domain.StkDeliveryLineCap;
import com.spd.warehouse.domain.StkIoBillEntry;
import com.spd.warehouse.domain.vo.InboundEntryRefChannelQtyVo;
import com.spd.warehouse.domain.vo.StkOutBillExportFlatRow;
import com.spd.foundation.utils.MaterialSnapshotAssembler;
import com.spd.warehouse.utils.InventoryMaterialSnapshotHelper;
import com.spd.warehouse.mapper.HcDocBillRefMapper;
import com.spd.warehouse.mapper.StkDeliveryLineCapMapper;
import com.spd.warehouse.mapper.StkIoBillMapper;
import com.spd.warehouse.domain.StkIoBill;
import com.spd.warehouse.service.IHcDocBillRefService;
import com.spd.hc.service.IHcBarcodeLifecycleService;
import com.spd.warehouse.service.IStkIoBillService;
import com.spd.system.domain.SbCustomer;
import com.spd.system.service.ISbCustomerService;
import com.spd.system.service.ISysConfigService;
import com.spd.system.service.ITenantScopeService;
import com.spd.common.utils.uuid.UUID7;
import com.spd.gz.domain.GzBillEntryChangeLog;
import com.spd.warehouse.mapper.StkBillEntryChangeLogMapper;

/**
 * 出入库Service业务层处理
 *
 * @author spd
 * @date 2023-12-17
 */
@Service
public class StkIoBillServiceImpl implements IStkIoBillService
{
    /** 出库审核通过后自动执行收货确认（确认人同审核人）：衡水三院、枣强县中医院 */
    private static final Set<String> AUTO_OUTBOUND_RECEIPT_TENANT_IDS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            TenantEnum.HS_003.getCustomerId(),
            TenantEnum.ZQ_TCM.getCustomerId()
    )));

    private static final String DEFAULT_INTERFACE_IP = "127.0.0.1";
    private static final String DEFAULT_INTERFACE_PORT = "8088";
    /** 同一入库单明细增量同步串行化，避免并发 PUT 各自 insert 导致活跃明细翻倍 */
    private static final ConcurrentHashMap<Long, Object> STK_IO_ENTRY_SYNC_LOCKS = new ConcurrentHashMap<>();

    @Autowired
    private StkIoBillMapper stkIoBillMapper;

    @Autowired
    private StkInventoryMapper stkInventoryMapper;

    @Autowired
    private StkDepInventoryMapper stkDepInventoryMapper;

    @Autowired
    private HcCkFlowMapper hcCkFlowMapper;

    @Autowired
    private HcKsFlowMapper hcKsFlowMapper;

    @Autowired
    private FdMaterialMapper fdMaterialMapper;

    @Autowired
    private StkBatchMapper stkBatchMapper;

    @Autowired
    private FdSupplierMapper fdSupplierMapper;

    @Autowired
    private FdWarehouseMapper fdWarehouseMapper;

    @Autowired
    private FdDepartmentMapper fdDepartmentMapper;

    @Autowired
    private IHcBarcodeLifecycleService hcBarcodeLifecycleService;

    @Autowired
    private FdFactoryMapper fdFactoryMapper;

    @Autowired
    private FdWarehouseCategoryMapper fdWarehouseCategoryMapper;

    @Autowired
    private FdFinanceCategoryMapper fdFinanceCategoryMapper;

    @Autowired
    private FdUnitMapper fdUnitMapper;

    @Autowired
    private BasApplyMapper basApplyMapper;

    @Autowired
    private IWhWarehouseApplyService whWarehouseApplyService;

    @Autowired
    private IDepPurchaseApplyService depPurchaseApplyService;

    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;

    @Autowired
    private ISbCustomerService sbCustomerService;

    @Autowired
    private ISysConfigService sysConfigService;

    @Autowired
    private ITenantScopeService tenantScopeService;

    @Autowired
    private IHcDocBillRefService hcDocBillRefService;

    @Autowired
    private HcDocBillRefMapper hcDocBillRefMapper;

    @Autowired
    private WhWarehouseApplyMapper whWarehouseApplyMapper;

    @Autowired
    private StkBillEntryChangeLogMapper stkBillEntryChangeLogMapper;

    @Autowired
    private StkDeliveryLineCapMapper stkDeliveryLineCapMapper;

    @Autowired
    private IMsunHisBillPushService msunHisBillPushService;

    /**
     * 查询出入库
     *
     * @param id 出入库主键
     * @return 出入库
     */
    @Override
    public StkIoBill selectStkIoBillById(Long id)
    {
        StkIoBill stkIoBill = stkIoBillMapper.selectStkIoBillById(id);
        if (stkIoBill == null) {
            return null;
        }
        SecurityUtils.ensureTenantAccess(stkIoBill.getTenantId());
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        if (stkIoBillEntryList == null) {
            stkIoBill.setStkIoBillEntryList(new ArrayList<>());
            stkIoBill.setMaterialList(new ArrayList<>());
            return stkIoBill;
        }
        String billTenantId = stkIoBill.getTenantId();
        List<FdMaterial> materialList = new ArrayList<>();
        for (StkIoBillEntry entry : stkIoBillEntryList) {
            FdMaterial fromJoin = entry.getMaterial();
            Long materialId = entry.getMaterialId();
            FdMaterial loaded = null;
            if (materialId != null) {
                if (StringUtils.isNotEmpty(billTenantId)) {
                    loaded = fdMaterialMapper.selectFdMaterialByIdAndTenant(materialId, billTenantId);
                }
                if (loaded == null) {
                    loaded = fdMaterialMapper.selectFdMaterialById(materialId);
                }
            }
            if (loaded != null) {
                entry.setMaterial(loaded);
            } else {
                entry.setMaterial(fromJoin);
            }
            materialList.add(entry.getMaterial());
        }
        stkIoBill.setMaterialList(materialList);
        fillSrcEntryRefConsumption(stkIoBill);
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType().intValue() == 401) {
            fillTkSourceEntryReturnChannelConsumption(stkIoBill);
        }
        fillRecipientName(stkIoBill);
        return stkIoBill;
    }

    /** 引用科室申领/库房申请出库：填充领用人（科室申领审核人姓名） */
    private void fillRecipientName(StkIoBill stkIoBill) {
        if (stkIoBill == null || StringUtils.isNotEmpty(stkIoBill.getRecipientName())) {
            return;
        }
        fillRecipientNameFromBasApplyId(stkIoBill, stkIoBill.getDApplyId());
    }

    private void fillRecipientNameFromBasApplyId(StkIoBill stkIoBill, String basApplyId) {
        if (stkIoBill == null || StringUtils.isEmpty(basApplyId)) {
            return;
        }
        try {
            BasApply basApply = basApplyMapper.selectBasApplyById(Long.valueOf(basApplyId.trim()));
            if (basApply != null && StringUtils.isNotEmpty(basApply.getAuditPersonName())) {
                stkIoBill.setRecipientName(basApply.getAuditPersonName());
            }
        } catch (NumberFormatException ignored) {
        }
    }

    /** 出库引用库房申请：源科室申领必须已审核 */
    private void assertBasApplyApprovedForOutbound(String basApplyId) {
        if (StringUtils.isEmpty(basApplyId)) {
            throw new ServiceException("仓库申请单未关联科室申领，不能生成出库单");
        }
        BasApply basApply;
        try {
            basApply = basApplyMapper.selectBasApplyById(Long.valueOf(basApplyId.trim()));
        } catch (NumberFormatException e) {
            throw new ServiceException("仓库申请单关联的科室申领无效");
        }
        if (basApply == null) {
            throw new ServiceException("关联的科室申领不存在或已删除，不能生成出库单");
        }
        if (basApply.getApplyBillStatus() == null || basApply.getApplyBillStatus() != 2) {
            throw new ServiceException(String.format(
                "科室申领单 %s 未审核，不能引用出库",
                StringUtils.isNotEmpty(basApply.getApplyBillNo()) ? basApply.getApplyBillNo() : basApplyId));
        }
    }

    /**
     * 查询出入库列表
     *
     * @param stkIoBill 出入库
     * @return 出入库
     */
    @Override
    public List<StkIoBill> selectStkIoBillList(StkIoBill stkIoBill)
    {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectStkIoBillList(stkIoBill);
    }

    @Override
    public TotalInfo selectStkIoBillTotal(StkIoBill stkIoBill)
    {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        // 再次清分页，防止 ThreadLocal 残留导致聚合被 OFFSET 成空结果
        PageUtils.clearPage();
        TotalInfo totalInfo = new TotalInfo();
        BigDecimal totalAmt = stkIoBillMapper.selectStkIoBillTotal(stkIoBill);
        totalInfo.setTotalAmt(totalAmt != null ? totalAmt : BigDecimal.ZERO);
        return totalInfo;
    }

    @Override
    public int recordStkIoBillPrint(Long id)
    {
        if (id == null)
        {
            throw new ServiceException("单据ID不能为空");
        }
        StkIoBill bill = stkIoBillMapper.selectStkIoBillById(id);
        if (bill == null)
        {
            throw new ServiceException("单据不存在或已删除");
        }
        SecurityUtils.ensureTenantAccess(bill.getTenantId());
        StkIoBill update = new StkIoBill();
        update.setId(id);
        update.setPrintDate(DateUtils.getNowDate());
        String printPerson = null;
        if (SecurityUtils.getLoginUser() != null && SecurityUtils.getLoginUser().getUser() != null)
        {
            printPerson = SecurityUtils.getLoginUser().getUser().getNickName();
        }
        if (StringUtils.isEmpty(printPerson))
        {
            printPerson = SecurityUtils.getUsername();
        }
        update.setPrintPerson(printPerson);
        return stkIoBillMapper.updateStkIoBillPrintRecord(update);
    }

    @Override
    public List<StkIoBill> selectDepartmentUnreceivedReceiptReminderList()
    {
        StkIoBill q = new StkIoBill();
        tenantScopeService.applyDepartmentScopeQueryParams(
            q.getParams(), SecurityUtils.getUserId(), SecurityUtils.getCustomerId());
        if (StringUtils.isEmpty(q.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId()))
        {
            q.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectDepartmentUnreceivedReceiptReminderList(q);
    }

    @Override
    public long countDepartmentUnreceivedReceiptReminder()
    {
        StkIoBill q = new StkIoBill();
        tenantScopeService.applyDepartmentScopeQueryParams(
            q.getParams(), SecurityUtils.getUserId(), SecurityUtils.getCustomerId());
        if (StringUtils.isEmpty(q.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId()))
        {
            q.setTenantId(SecurityUtils.getCustomerId());
        }
        Long n = stkIoBillMapper.countDepartmentUnreceivedReceiptReminder(q);
        return n != null ? n.longValue() : 0L;
    }

    /**
     * 新增入库
     *
     * @param stkIoBill 入库
     * @return 结果
     */
    @Transactional
    @Override
    public int insertStkIoBill(StkIoBill stkIoBill)
    {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, stkIoBillDocLabel(stkIoBill));
        assertInboundEntryBatchAndExpiry(stkIoBill, "保存");
        assertWarehouseEnabledForLowValueInbound(stkIoBill.getWarehouseId(), stkIoBill.getBillType());
        if (stkIoBill.getBillStatus() == null) {
            stkIoBill.setBillStatus(1);
        }
        if (StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        // 从仓库带出结算方式到单据及明细（入库/出库/消耗）
        if (stkIoBill.getWarehouseId() != null) {
            FdWarehouse wh = fdWarehouseMapper.selectFdWarehouseById(String.valueOf(stkIoBill.getWarehouseId()));
            if (wh != null && StringUtils.isNotEmpty(wh.getSettlementType())) {
                stkIoBill.setSettlementType(wh.getSettlementType());
                List<StkIoBillEntry> entries = stkIoBill.getStkIoBillEntryList();
                if (entries != null) {
                    for (StkIoBillEntry e : entries) {
                        e.setSettlementType(wh.getSettlementType());
                    }
                }
            }
        }
        // 如果制单日期为空，自动设置为当前日期
        if (stkIoBill.getBillDate() == null) {
            stkIoBill.setBillDate(DateUtils.getNowDate());
        }
        // 根据billType生成不同的单据号
        if (stkIoBill.getBillNo() == null || stkIoBill.getBillNo().isEmpty()) {
            if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 501) {
                // 调拨单：单号里的日期 = 当前时间，SimpleDateFormat 转成 yyyyMMdd
                Date date = new Date();
                String dateStr = new SimpleDateFormat("yyyyMMdd").format(date);
                stkIoBill.setBillNo(getJSNumber("DB", dateStr));
            } else if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901) {
                Date date = new Date();
                String dateStr = new SimpleDateFormat("yyyyMMdd").format(date);
                stkIoBill.setBillNo(getJSNumber("JS", dateStr));
            } else {
                // 默认入库类型，使用RK前缀
                stkIoBill.setBillNo(getNumber());
            }
        }
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 101) {
            normalizeInboundSupplierFields(stkIoBill);
            assertSupplierEnabledForLowValueInbound(stkIoBill);
        }
        assertInboundDeliveryLineQtyWithinCap(stkIoBill, null);
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        insertStkIoBillEntry(stkIoBill);
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901) {
            occupySettlementSources(stkIoBill);
        }
        if (stkIoBill.getDocRefList() != null && !stkIoBill.getDocRefList().isEmpty()) {
            StkIoBill reloaded = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (reloaded != null) {
                hcDocBillRefService.saveRefsAfterStkBillInsert(stkIoBill, reloaded);
            }
        }
        return rows;
    }

    private static final Object RK_BILL_NO_LOCK = new Object();

    /**
     * 入库单号：RK + yyyyMMdd + 流水（租户内当日唯一递增）。
     * 与出库 getBillNumber 一样加 JVM 锁，避免并发/重复保存读到同一 max 写出重复 bill_no。
     */
    public String getNumber() {
        synchronized (RK_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            Long maxSerial = stkIoBillMapper.selectRkMaxSerial(date);
            return FillRuleUtil.buildBillNo("RK", date, maxSerial);
        }
    }


    /**
     * 修改出入库
     *
     * @param stkIoBill 出入库
     * @return 结果
     */
    @Transactional
    @Override
    public int updateStkIoBill(StkIoBill stkIoBill)
    {
        // 如果制单日期为空，自动设置为当前日期
        if (stkIoBill.getBillDate() == null) {
            stkIoBill.setBillDate(DateUtils.getNowDate());
        }
        stkIoBill.setUpdateTime(DateUtils.getNowDate());
        // 仅当请求中带了明细列表且非空时，才同步明细（增量更新）；否则保留原明细，只更新主表
        List<StkIoBillEntry> entryList = stkIoBill.getStkIoBillEntryList();
        boolean keepAuditedSnapshot = false;
        StkIoBill auditedSnapshot = null;
        if (stkIoBill.getId() != null) {
            StkIoBill dbBill = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (dbBill != null) {
                boolean audited = dbBill.getBillStatus() != null && dbBill.getBillStatus() == 2;
                if (audited) {
                    if (entryList != null && !entryList.isEmpty()) {
                        throw new ServiceException(stkIoBillDocLabel(dbBill) + "已审核，不能修改明细；如需调整请走退货流程");
                    }
                    // 已审：仅允许改非审核态字段；审核态以库为准，禁止客户端回写
                    keepAuditedSnapshot = true;
                    auditedSnapshot = dbBill;
                } else {
                    // 状态未审但已有审核时间/流水（异常态，与出库 WH-X-003 同类）→ 禁止再改
                    assertBillMutableForEdit(dbBill, "修改");
                }
                if (stkIoBill.getBillType() == null) {
                    stkIoBill.setBillType(dbBill.getBillType());
                }
            }
        }
        // 未审路径：忽略客户端 billStatus/audit*，避免并发审核后保存把状态打回 1
        clearClientAuditFieldsForEdit(stkIoBill);
        if (keepAuditedSnapshot && auditedSnapshot != null) {
            stkIoBill.setBillStatus(2);
            stkIoBill.setAuditDate(auditedSnapshot.getAuditDate());
            stkIoBill.setAuditBy(auditedSnapshot.getAuditBy());
        }
        assertWarehouseEnabledForLowValueInbound(stkIoBill.getWarehouseId(), stkIoBill.getBillType());
        if (entryList != null) {
            MasterDetailValidateUtil.assertHasMaterialLine(
                entryList, StkIoBillEntry::getMaterialId, stkIoBillDocLabel(stkIoBill));
        }
        if (entryList != null && !entryList.isEmpty()) {
            if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 101) {
                assertInboundEntryBatchAndExpiry(stkIoBill, "保存");
                normalizeInboundSupplierFields(stkIoBill);
                assertSupplierEnabledForLowValueInbound(stkIoBill);
                mergeDeliveryLineMetaFromDb(stkIoBill, entryList);
                assertInboundDeliveryLineQtyWithinCap(stkIoBill, stkIoBill.getId());
            }
            // 同步明细前再读：堵住「读时未审、并发已审」窗口
            if (stkIoBill.getId() != null && !keepAuditedSnapshot) {
                assertBillMutableForEdit(stkIoBillMapper.selectStkIoBillById(stkIoBill.getId()), "修改");
            }
            if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901) {
                stkIoBillMapper.releaseSettlementOccupyByBillId(stkIoBill.getId());
            }
            syncStkIoBillEntry(stkIoBill);
            if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901) {
                occupySettlementSources(stkIoBill);
            }
        } else if (stkIoBill.getId() != null && !keepAuditedSnapshot) {
            assertBillMutableForEdit(stkIoBillMapper.selectStkIoBillById(stkIoBill.getId()), "修改");
        }
        int rows = stkIoBillMapper.updateStkIoBill(stkIoBill);
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 101 && stkIoBill.getSupplerId() != null
            && stkIoBill.getId() != null && (entryList == null || entryList.isEmpty())) {
            persistInboundEntrySupplerToDb(stkIoBill);
        }
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 101
            && (entryList == null || entryList.isEmpty())) {
            assertSupplierEnabledForLowValueInbound(stkIoBill);
        }
        return rows;
    }

//    /**
//     * 批量删除出入库
//     *
//     * @param ids 需要删除的出入库主键
//     * @return 结果
//     */
//    @Transactional
//    @Override
//    public int deleteStkIoBillByIds(Long[] ids)
//    {
//        stkIoBillMapper.deleteStkIoBillEntryByParenIds(ids);
//        return stkIoBillMapper.deleteStkIoBillByIds(ids);
//    }

    /**
     * 删除出入库信息
     *
     * @param id 出入库主键
     * @return 结果
     */
    @Transactional
    @Override
    public int deleteStkIoBillById(Long id)
    {
        StkIoBill stkIoBill = stkIoBillMapper.selectStkIoBillById(id);
        if(stkIoBill == null){
            throw new ServiceException(String.format("业务：%s，不存在!", id));
        }
        SecurityUtils.ensureTenantAccess(stkIoBill.getTenantId());
        assertBillMutableForDelete(stkIoBill);
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901) {
            stkIoBillMapper.releaseSettlementOccupyByBillId(id);
        }
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 201
            && StringUtils.isNotEmpty(stkIoBill.getTenantId())) {
            whWarehouseApplyService.releaseWhApplyCkRefsForOutboundBill(id, stkIoBill.getTenantId());
            depPurchaseApplyService.releaseDepPurApplyCkRefsForOutboundBill(id, stkIoBill.getTenantId());
        }
        // 释放本单占用的单据引用量，否则源单可引数量被已删目标单占死，无法再引用
        String tenantIdForRef = StringUtils.isNotEmpty(stkIoBill.getTenantId())
            ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId();
        if (StringUtils.isNotEmpty(tenantIdForRef) && id != null) {
            hcDocBillRefMapper.softDeleteByTgtBillId(tenantIdForRef, String.valueOf(id),
                SecurityUtils.getUserIdStr());
        }
        stkIoBill.setDelFlag(1);
        stkIoBill.setUpdateBy(SecurityUtils.getUserIdStr());
            stkIoBill.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        stkIoBill.setUpdateTime(new Date());
        stkIoBill.setDeleteBy(SecurityUtils.getUserIdStr());
            stkIoBill.setDeleteByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        stkIoBill.setDeleteTime(new Date());

        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        String deleteBy = SecurityUtils.getUserIdStr();
        Date deleteTime = new Date();
        if (stkIoBillEntryList != null) {
            for (StkIoBillEntry entry : stkIoBillEntryList) {
                entry.setDelFlag(1);
                entry.setParenId(id);
                entry.setDeleteBy(deleteBy);
                entry.setDeleteTime(deleteTime);
                stkIoBillMapper.updatestkIobillEntry(entry);
            }
        }

        return stkIoBillMapper.updateStkIoBill(stkIoBill);
    }

    /**
     * 已发生库存变动的单据不可删除：已审 / 有审核时间 / 仍有有效仓库流水。
     * （避免 status 被误改回未审后，前端露出删除导致结存账与余额脱节）
     */
    private void assertBillMutableForDelete(StkIoBill bill)
    {
        if (bill == null)
        {
            return;
        }
        String billNo = StringUtils.defaultIfBlank(bill.getBillNo(), bill.getId() == null ? "" : String.valueOf(bill.getId()));
        if (bill.getBillStatus() != null && bill.getBillStatus() == 2)
        {
            throw new ServiceException(String.format(
                "单据「%s」已审核，不能删除。请刷新后查看。如需冲回请走退库/退货流程，勿直接删除", billNo));
        }
        assertBillNotAlreadyStockPosted(bill, "删除");
    }

    /** 已审或已产生流水的单据不可再改明细/回写为未审 */
    private void assertBillMutableForEdit(StkIoBill existing, String action)
    {
        if (existing == null)
        {
            return;
        }
        String billNo = StringUtils.defaultIfBlank(existing.getBillNo(),
            existing.getId() == null ? "" : String.valueOf(existing.getId()));
        String act = StringUtils.defaultIfBlank(action, "修改");
        if (existing.getBillStatus() != null && existing.getBillStatus() == 2)
        {
            throw new ServiceException(String.format(
                "单据「%s」已审核，不能%s；请刷新后查看。如需调整请走退库/退货流程", billNo, act));
        }
        assertBillNotAlreadyStockPosted(existing, act);
    }

    /**
     * 修改接口忽略前端传入的审核态字段，避免动态 UPDATE 把 bill_status/audit_* 写脏。
     */
    private void clearClientAuditFieldsForEdit(StkIoBill bill)
    {
        if (bill == null)
        {
            return;
        }
        bill.setBillStatus(null);
        bill.setAuditBy(null);
        bill.setAuditDate(null);
    }

    /**
     * 已有审核时间或有效仓库流水时禁止再改/再审（覆盖 status 被写回未审的异常态）。
     */
    private void assertBillNotAlreadyStockPosted(StkIoBill bill, String action)
    {
        if (bill == null)
        {
            return;
        }
        String billNo = StringUtils.defaultIfBlank(bill.getBillNo(),
            bill.getId() == null ? "" : String.valueOf(bill.getId()));
        String act = StringUtils.defaultIfBlank(action, "操作");
        if (bill.getAuditDate() != null)
        {
            throw new ServiceException(String.format(
                "单据「%s」已有审核时间，不能%s；请刷新后查看最新状态。如需调整请走退库/退货流程",
                billNo, act));
        }
        if (bill.getId() != null)
        {
            int flowCnt = hcCkFlowMapper.countAliveByBillId(bill.getId());
            if (flowCnt > 0)
            {
                throw new ServiceException(String.format(
                    "单据「%s」已产生仓库流水（%d 条），不能%s；请刷新后查看最新状态。如需调整请走退库/退货流程",
                    billNo, flowCnt, act));
            }
        }
    }

    /**
     * 审核入库信息
     * @param id
     * @return
     */
    @Override
    @Transactional
    public int auditStkIoBill(String id, String auditBy) {
        StkIoBill stkIoBill = stkIoBillMapper.selectStkIoBillById(Long.parseLong(id));
        if(stkIoBill == null){
            throw new ServiceException(String.format("入库业务ID：%s，不存在!", id));
        }
        if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901) {
            throw new ServiceException("结算单请使用结算审核，不能走出入库过账审核");
        }
        if (stkIoBill.getBillStatus() != null && stkIoBill.getBillStatus() == 2) {
            throw new ServiceException("该单据已审核，不能重复审核");
        }
        // 状态被误改回未审、但仍有审核痕迹/流水时，禁止再次审核（避免重复扣库存或报「库存不足」误导）
        assertBillNotAlreadyStockPosted(stkIoBill, "重复审核");
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();

        Integer auditBillType = stkIoBill.getBillType();
        if (auditBillType != null && isLowValueIoBillTypeRequiringEntriesOnAudit(auditBillType)) {
            MasterDetailValidateUtil.assertHasActiveEntryForAudit(
                stkIoBillEntryList,
                e -> e != null && MasterDetailValidateUtil.isNotDeletedFlag(e.getDelFlag()),
                stkIoBillDocLabel(stkIoBill));
            assertInboundEntryBatchAndExpiry(stkIoBill, "审核");
            assertSupplierEnabledForLowValueInbound(stkIoBill);
        }
        if (auditBillType != null) {
            if (auditBillType == 201 || auditBillType == 301) {
                assertWarehouseStockEntriesMatchBillHeader(stkIoBill, auditBillType == 301);
            } else if (auditBillType == 401) {
                assertTkDepInventoryEntriesMatchBillHeader(stkIoBill);
            }
        }
        assertReferencedQtyWithinLimits(stkIoBill, stkIoBill.getId());

        normalizeInboundSupplierFields(stkIoBill);
        persistInboundEntrySupplerToDb(stkIoBill);

        // 401 退库审核仅校验 SPD 本地科室库存（见 updateInventory）；HIS 2.5.43 在手动推送时校验

        //更新库存   
        updateInventory(stkIoBill,stkIoBillEntryList);

        stkIoBill.setBillStatus(2);//已审核状态
        stkIoBill.setAuditDate(new Date());
        stkIoBill.setAuditBy(auditBy);
        int res = stkIoBillMapper.updateStkIoBill(stkIoBill);
        // HIS 推送与审核分离：由前端手动触发 pushOutbound / repushOutbound，避免推送失败导致审核回滚
        if (res > 0 && auditBillType != null && auditBillType == 201) {
            String tid = StringUtils.isNotEmpty(stkIoBill.getTenantId())
                    ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId();
            if (AUTO_OUTBOUND_RECEIPT_TENANT_IDS.contains(tid)) {
                tryApplyOutboundReceiptConfirmation(stkIoBill, auditBy);
            }
        }
        if (res > 0 && auditBillType != null && auditBillType == 101 && stkIoBill.getDepartmentId() != null) {
            tryAutoOutboundChainAfterInboundAudit(stkIoBill, auditBy);
        }
        return res;
    }

    /**
     * 到货验收入库单已选科室：审核后同事务生成出库单、审核出库并确认收货（兼容历史单：未选科室不触发）。
     */
    private void tryAutoOutboundChainAfterInboundAudit(StkIoBill rkBill, String auditBy) {
        if (rkBill == null || rkBill.getId() == null || rkBill.getDepartmentId() == null) {
            return;
        }
        if (rkBill.getBillType() == null || rkBill.getBillType() != 101) {
            return;
        }
        try {
            StkIoBill ckDraft = createCkEntriesByRkApply(String.valueOf(rkBill.getId()));
            ckDraft.setBillStatus(1);
            ckDraft.setBillType(201);
            ckDraft.setCreateBy(auditBy);
            if (StringUtils.isEmpty(ckDraft.getTenantId())) {
                ckDraft.setTenantId(StringUtils.isNotEmpty(rkBill.getTenantId())
                    ? rkBill.getTenantId() : SecurityUtils.getCustomerId());
            }
            if (ckDraft.getBillDate() == null) {
                ckDraft.setBillDate(rkBill.getBillDate() != null ? rkBill.getBillDate() : DateUtils.getNowDate());
            }
            if (ckDraft.getSupplerId() == null) {
                ckDraft.setSupplerId(rkBill.getSupplerId());
            }
            insertOutStkIoBill(ckDraft);
            Long ckId = ckDraft.getId();
            if (ckId == null) {
                throw new ServiceException("未获得出库单ID");
            }
            auditStkIoBill(String.valueOf(ckId), auditBy);
            StkIoBill ckFull = selectStkIoBillById(ckId);
            if (ckFull != null) {
                tryApplyOutboundReceiptConfirmation(ckFull, auditBy);
            }
        } catch (ServiceException e) {
            String msg = e.getMessage() != null ? e.getMessage() : "未知错误";
            throw new ServiceException("科室联动自动生成出库单失败：" + msg);
        }
    }

    /**
     * 明细 suppler_id（字符串）解析为供应商主键
     */
    private Long parseSupplerIdString(String s) {
        if (StringUtils.isEmpty(s)) {
            return null;
        }
        try {
            return Long.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 入库行供应商：明细 suppler_id 优先，其次主表 suppler_id，再次耗材档案默认供应商
     */
    private Long resolveInboundLineSupplierId(StkIoBill bill, StkIoBillEntry entry) {
        if (entry != null) {
            Long fromEntry = parseSupplerIdString(entry.getSupplerId());
            if (fromEntry != null) {
                return fromEntry;
            }
        }
        if (bill != null && bill.getSupplerId() != null) {
            return bill.getSupplerId();
        }
        if (entry != null && entry.getMaterialId() != null) {
            FdMaterial m = fdMaterialMapper.selectFdMaterialById(entry.getMaterialId());
            if (m != null && m.getSupplierId() != null) {
                return m.getSupplierId();
            }
        }
        return null;
    }

    /**
     * 出库/退货/调拨流水：以仓库库存行为准，其次明细、主表
     */
    private Long resolveStockFlowSupplierId(StkIoBill bill, StkIoBillEntry entry, StkInventory inv) {
        if (inv != null && inv.getSupplierId() != null) {
            return inv.getSupplierId();
        }
        if (entry != null) {
            Long fromEntry = parseSupplerIdString(entry.getSupplerId());
            if (fromEntry != null) {
                return fromEntry;
            }
        }
        if (bill != null && bill.getSupplerId() != null) {
            return bill.getSupplerId();
        }
        return null;
    }

    /**
     * 生产厂家：优先取仓库库存行冗余字段，其次批次表 stk_batch.factory_id
     */
    private Long resolveFactoryId(StkInventory inv) {
        if (inv == null) {
            return null;
        }
        if (inv.getFactoryId() != null) {
            return inv.getFactoryId();
        }
        if (inv.getBatchId() != null) {
            StkBatch b = stkBatchMapper.selectStkBatchById(inv.getBatchId());
            if (b != null && b.getFactoryId() != null) {
                return b.getFactoryId();
            }
        }
        return null;
    }

    /**
     * 入库保存/审核前：补全明细与主表供应商，保证库存、批次、仓库流水一致。
     * 主表 suppler_id 有值时以主表为准，明细一律对齐；主表为空时明细空则按行解析（明细→耗材档案），明细一致则回填主表。
     */
    private static String stkIoBillDocLabel(StkIoBill bill) {
        if (bill == null || bill.getBillType() == null) {
            return "出入库";
        }
        switch (bill.getBillType()) {
            case 101: return "低值入库";
            case 201: return "低值出库";
            case 301: return "低值退货";
            case 401: return "低值退库";
            case 501: return "调拨";
            case 901: return "结算";
            default: return "出入库";
        }
    }

    /** 低值入/出/退库/退货审核须至少一条未删除明细 */
    private static boolean isLowValueIoBillTypeRequiringEntriesOnAudit(int billType) {
        return billType == 101 || billType == 201 || billType == 301 || billType == 401;
    }

    private void normalizeInboundSupplierFields(StkIoBill bill) {
        if (bill == null || bill.getBillType() == null || bill.getBillType() != 101) {
            return;
        }
        List<StkIoBillEntry> list = bill.getStkIoBillEntryList();
        if (bill.getSupplerId() != null) {
            String headerSid = String.valueOf(bill.getSupplerId());
            if (list != null) {
                for (StkIoBillEntry e : list) {
                    if (e == null || (e.getDelFlag() != null && e.getDelFlag() == 1)) {
                        continue;
                    }
                    e.setSupplerId(headerSid);
                }
            }
            return;
        }
        if (list == null) {
            return;
        }
        for (StkIoBillEntry e : list) {
            if (e == null || (e.getDelFlag() != null && e.getDelFlag() == 1)) {
                continue;
            }
            Long line = resolveInboundLineSupplierId(bill, e);
            if (line != null && StringUtils.isEmpty(e.getSupplerId())) {
                e.setSupplerId(String.valueOf(line));
            }
        }
        Long unified = null;
        for (StkIoBillEntry e : list) {
            if (e == null || (e.getDelFlag() != null && e.getDelFlag() == 1)) {
                continue;
            }
            Long line = resolveInboundLineSupplierId(bill, e);
            if (line == null) {
                continue;
            }
            if (unified == null) {
                unified = line;
            } else if (!unified.equals(line)) {
                unified = null;
                break;
            }
        }
        if (unified != null) {
            bill.setSupplerId(unified);
        }
    }

    /** 低值入库（101）：停用仓库不允许入库，出库不受影响 */
    private void assertWarehouseEnabledForLowValueInbound(Long warehouseId, Integer billType) {
        if (warehouseId == null) {
            return;
        }
        int type = billType != null ? billType.intValue() : 101;
        if (type != 101) {
            return;
        }
        FdWarehouse wh = fdWarehouseMapper.selectFdWarehouseById(String.valueOf(warehouseId));
        WarehouseStatusUtil.assertEnabledForInbound(wh, "该仓库已经停用，不能在进行入库");
    }

    /** 出库(201)：停用科室不允许出库 */
    private void assertDepartmentEnabledForOutbound(Long departmentId) {
        if (departmentId == null) {
            return;
        }
        FdDepartment dept = fdDepartmentMapper.selectFdDepartmentById(String.valueOf(departmentId));
        if (dept != null && WarehouseStatusUtil.isDisabledStatus(dept.getStatus())) {
            throw new ServiceException("该科室已经停用请核对！");
        }
    }

    /** 低值入库（101）：停用供应商不允许入库 */
    private void assertSupplierEnabledForLowValueInbound(StkIoBill bill) {
        if (bill == null || bill.getBillType() == null || bill.getBillType().intValue() != 101) {
            return;
        }
        java.util.Set<Long> supplierIds = new java.util.LinkedHashSet<>();
        if (bill.getSupplerId() != null) {
            supplierIds.add(bill.getSupplerId());
        }
        List<StkIoBillEntry> list = bill.getStkIoBillEntryList();
        if (list != null) {
            for (StkIoBillEntry e : list) {
                if (e == null || !MasterDetailValidateUtil.isNotDeletedFlag(e.getDelFlag())) {
                    continue;
                }
                Long lineSid = resolveInboundLineSupplierId(bill, e);
                if (lineSid != null) {
                    supplierIds.add(lineSid);
                }
                if (StringUtils.isNotEmpty(e.getSupplerId())) {
                    try {
                        supplierIds.add(Long.parseLong(e.getSupplerId().trim()));
                    } catch (NumberFormatException ignored) {
                        // ignore invalid suppler_id on line
                    }
                }
            }
        }
        for (Long sid : supplierIds) {
            FdSupplier sup = fdSupplierMapper.selectFdSupplierById(sid);
            if (sup != null && WarehouseStatusUtil.isDisabledStatus(sup.getSupplierStatus())) {
                String name = StringUtils.isNotEmpty(sup.getName()) ? sup.getName() : String.valueOf(sid);
                throw new ServiceException("供应商「" + name + "」已停用，不能进行入库");
            }
        }
    }

    /** 仓库入库必填开关：未配置默认开启 */
    private boolean isInboundRequireOn(Integer flag) {
        return flag == null || flag.intValue() == 1;
    }

    private String formatInboundChineseRowNo(int rowNo) {
        String[] map = {"一", "二", "三", "四", "五", "六", "七", "八", "九", "十"};
        if (rowNo >= 1 && rowNo <= 10) {
            return "第" + map[rowNo - 1] + "行";
        }
        return "第" + rowNo + "行";
    }

    /** 低值入库：按仓库配置校验明细批号/生产日期/有效期必填 */
    private void assertInboundEntryBatchAndExpiry(StkIoBill bill, String actionLabel) {
        if (bill == null || bill.getBillType() == null || bill.getBillType() != 101) {
            return;
        }
        List<StkIoBillEntry> list = bill.getStkIoBillEntryList();
        if (list == null) {
            return;
        }
        boolean requireBatchNo = true;
        boolean requireProduceDate = true;
        boolean requireExpiryDate = true;
        if (bill.getWarehouseId() != null) {
            FdWarehouse wh = fdWarehouseMapper.selectFdWarehouseById(String.valueOf(bill.getWarehouseId()));
            if (wh != null) {
                requireBatchNo = isInboundRequireOn(wh.getRequireBatchNo());
                requireProduceDate = isInboundRequireOn(wh.getRequireProduceDate());
                requireExpiryDate = isInboundRequireOn(wh.getRequireExpiryDate());
            }
        }
        if (!requireBatchNo && !requireProduceDate && !requireExpiryDate) {
            return;
        }
        String action = StringUtils.isNotEmpty(actionLabel) ? actionLabel : "保存";
        for (int i = 0; i < list.size(); i++) {
            StkIoBillEntry e = list.get(i);
            if (e == null || !MasterDetailValidateUtil.isNotDeletedFlag(e.getDelFlag())) {
                continue;
            }
            if (e.getMaterialId() == null) {
                continue;
            }
            List<String> missing = new ArrayList<>();
            if (requireBatchNo && StringUtils.isEmpty(StringUtils.trim(e.getBatchNumber()))) {
                missing.add("批号");
            }
            if (requireProduceDate && e.getBeginTime() == null) {
                missing.add("生产日期");
            }
            if (requireExpiryDate && e.getEndTime() == null) {
                missing.add("有效期");
            }
            if (missing.isEmpty()) {
                continue;
            }
            String name = StringUtils.isNotEmpty(e.getMaterialName()) ? e.getMaterialName() : "--";
            throw new ServiceException(String.format(
                "入库明细%s【%s】%s为空，请维护后再%s！",
                formatInboundChineseRowNo(i + 1), name, String.join("、", missing), action));
        }
        assertInboundEntryUniqueBatchExpiry(list, action);
    }

    /** 入库明细：同耗材 + 批号 + 生产日期 + 有效期 不可重复（与前端 assertInboundBillEntriesUniqueBatchExpiry 对齐） */
    private void assertInboundEntryUniqueBatchExpiry(List<StkIoBillEntry> list, String actionLabel) {
        if (list == null || list.isEmpty()) {
            return;
        }
        String action = StringUtils.isNotEmpty(actionLabel) ? actionLabel : "保存";
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < list.size(); i++) {
            StkIoBillEntry e = list.get(i);
            if (e == null || !MasterDetailValidateUtil.isNotDeletedFlag(e.getDelFlag()) || e.getMaterialId() == null) {
                continue;
            }
            String key = e.getMaterialId() + "|"
                + StringUtils.trimToEmpty(e.getBatchNumber()) + "|"
                + (e.getBeginTime() == null ? "" : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD, e.getBeginTime())) + "|"
                + (e.getEndTime() == null ? "" : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD, e.getEndTime()));
            Integer firstIdx = seen.get(key);
            if (firstIdx != null) {
                String name = StringUtils.isNotEmpty(e.getMaterialName()) ? e.getMaterialName() : "--";
                throw new ServiceException(String.format(
                    "入库明细%s与%s【%s】生产日期、有效期、批号完全一致，请核对后再%s！",
                    formatInboundChineseRowNo(firstIdx + 1), formatInboundChineseRowNo(i + 1), name, action));
            }
            seen.put(key, i);
        }
    }

    /**
     * 入库单已落库后：将未删除明细的 suppler_id 批量写为主表供应商（审核路径、仅改主表等）
     */
    private void persistInboundEntrySupplerToDb(StkIoBill bill) {
        if (bill == null || bill.getId() == null || bill.getBillType() == null || bill.getBillType().intValue() != 101) {
            return;
        }
        if (bill.getSupplerId() == null) {
            return;
        }
        stkIoBillMapper.updateInboundEntrySupplerByParenId(bill.getId(), String.valueOf(bill.getSupplerId()),
            SecurityUtils.getUserIdStr());
    }

    /**
     * 出库(201)等：明细 suppler_id 与仓库库存 stk_inventory.supplier_id 一致（能解析到库存行则以行为准，覆盖前端误填）。
     * 退货(301)在 sync/insert 中已按同一解析链写入，此处供其他生成路径复用。
     */
    private void fillOutboundEntrySupplerIdFromWarehouse(StkIoBill bill, StkIoBillEntry entry) {
        if (entry == null) {
            return;
        }
        StkInventory inv = resolveStkInventoryForOutboundLine(bill, entry);
        if (inv != null && inv.getSupplierId() != null) {
            entry.setSupplerId(String.valueOf(inv.getSupplierId()));
        }
    }

    /** 退库(401)：从科室库存补全明细仓库/供应商/效期等；仓库无同批次库存时（常见于科室盘盈退库）仍从科室库存取值。 */
    private void fillTk401EntryFromDepInventory(StkIoBill bill, StkIoBillEntry entry) {
        if (entry == null) {
            return;
        }
        StkDepInventory dep = resolveTk401DepInventory(bill, entry);
        if (dep == null) {
            return;
        }
        applyTk401EntryFieldsFromDepInventory(bill, entry, dep);
    }

    private StkDepInventory resolveTk401DepInventory(StkIoBill bill, StkIoBillEntry entry) {
        if (entry == null) {
            return null;
        }
        Long depId = entry.resolveDepInventoryKeyForDepOps();
        if (depId != null) {
            return stkDepInventoryMapper.selectStkDepInventoryById(depId);
        }
        Long whId = entry.getWarehouseId() != null ? entry.getWarehouseId() : (bill != null ? bill.getWarehouseId() : null);
        if (StringUtils.isNotEmpty(entry.getBatchNo()) && whId != null) {
            return stkDepInventoryMapper.selectStkDepInventoryOne(entry.getBatchNo().trim(), whId);
        }
        return null;
    }

    private void applyTk401EntryFieldsFromDepInventory(StkIoBill bill, StkIoBillEntry entry, StkDepInventory dep) {
        if (entry == null || dep == null) {
            return;
        }
        if (entry.getDepInventoryId() == null && dep.getId() != null) {
            entry.setDepInventoryId(dep.getId());
        }
        if (entry.getWarehouseId() == null && dep.getWarehouseId() != null) {
            entry.setWarehouseId(dep.getWarehouseId());
        }
        if (StringUtils.isNotEmpty(dep.getSupplierId())) {
            String sup = dep.getSupplierId().trim();
            entry.setSupplerId(sup);
            entry.setSupplierIdStr(sup);
        }
        if (entry.getBeginTime() == null && dep.getBeginDate() != null) {
            entry.setBeginTime(dep.getBeginDate());
        }
        if (entry.getEndTime() == null && dep.getEndDate() != null) {
            entry.setEndTime(dep.getEndDate());
        }
        fillTk401EntryHisStockFromSources(entry, dep);
        if (bill != null) {
            applyStkIoBillEntryRefSnapshots(bill, entry, 401);
        } else {
            entry.setWarehouseIdStr(idStr(entry.getWarehouseId()));
            if (StringUtils.isNotEmpty(entry.getSupplerId())) {
                entry.setSupplierIdStr(entry.getSupplerId().trim());
            }
        }
    }

    /** 审核生成/更新仓库库存后回写明细 stk_inventory_id，并持久化科室库存补全的供应商/效期等。 */
    private void persistTk401EntryAfterWhInventoryAudit(StkIoBill bill, StkIoBillEntry entry,
            StkInventory inventory, StkDepInventory dep) {
        if (entry == null || entry.getId() == null) {
            return;
        }
        if (dep != null) {
            applyTk401EntryFieldsFromDepInventory(bill, entry, dep);
        }
        if (inventory != null && inventory.getId() != null) {
            entry.setStkInventoryId(inventory.getId());
            stkIoBillMapper.updateStkIoBillEntryInboundWhRef(entry.getId(), inventory.getId());
        }
        StkIoBillEntry patch = new StkIoBillEntry();
        patch.setId(entry.getId());
        patch.setDepInventoryId(entry.getDepInventoryId());
        patch.setWarehouseId(entry.getWarehouseId());
        patch.setWarehouseIdStr(entry.getWarehouseIdStr());
        patch.setSupplerId(entry.getSupplerId());
        patch.setSupplierIdStr(entry.getSupplierIdStr());
        patch.setBeginTime(entry.getBeginTime());
        patch.setEndTime(entry.getEndTime());
        patch.setHisPharmacyStockId(entry.getHisPharmacyStockId());
        patch.setHisStorageStockId(entry.getHisStorageStockId());
        patch.setHisStockQueryId(entry.getHisStockQueryId());
        stkIoBillMapper.updateStkIoBillEntryById(patch);
    }

    /**
     * 退库明细 HIS 库存键：优先科室库存，其次原出库明细（bill_entry_id / 同 dep_inventory_id 的 201 明细）。
     */
    private void fillTk401EntryHisStockFromSources(StkIoBillEntry entry, StkDepInventory dep) {
        if (entry == null || dep == null || !needsTk401HisStockBackfill(entry)) {
            return;
        }
        mergeTk401HisStockIds(entry, dep.getHisPharmacyStockId(), dep.getHisStorageStockId(), dep.getHisStockQueryId());
        if (needsTk401HisStockBackfill(entry) && dep.getBillEntryId() != null) {
            mergeTk401HisStockFromEntry(entry, stkIoBillMapper.selectEntryHisStockById(dep.getBillEntryId()));
        }
        if (needsTk401HisStockBackfill(entry) && dep.getId() != null) {
            mergeTk401HisStockFromEntry(entry,
                stkIoBillMapper.selectOutboundEntryHisStockByDepInventoryId(dep.getId()));
        }
    }

    private static boolean needsTk401HisStockBackfill(StkIoBillEntry entry) {
        return StringUtils.isEmpty(entry.getHisPharmacyStockId())
            || StringUtils.isEmpty(entry.getHisStorageStockId())
            || StringUtils.isEmpty(entry.getHisStockQueryId());
    }

    private static void mergeTk401HisStockFromEntry(StkIoBillEntry target, StkIoBillEntry source) {
        if (target == null || source == null) {
            return;
        }
        mergeTk401HisStockIds(target, source.getHisPharmacyStockId(),
            source.getHisStorageStockId(), source.getHisStockQueryId());
    }

    private static void mergeTk401HisStockIds(
            StkIoBillEntry entry, String pharmacyStockId, String storageStockId, String stockQueryId) {
        if (entry == null) {
            return;
        }
        if (StringUtils.isEmpty(entry.getHisPharmacyStockId()) && StringUtils.isNotEmpty(pharmacyStockId)) {
            entry.setHisPharmacyStockId(pharmacyStockId.trim());
        }
        if (StringUtils.isEmpty(entry.getHisStorageStockId()) && StringUtils.isNotEmpty(storageStockId)) {
            entry.setHisStorageStockId(storageStockId.trim());
        }
        if (StringUtils.isEmpty(entry.getHisStockQueryId()) && StringUtils.isNotEmpty(stockQueryId)) {
            entry.setHisStockQueryId(stockQueryId.trim());
        }
    }

    private static Date coalesceDate(Date primary, Date fallback) {
        return primary != null ? primary : fallback;
    }

    private static String idStr(Long id) {
        return id == null ? null : String.valueOf(id);
    }

    /** 低值明细：单号及仓库/供应商/科室 varchar 快照（Long 字段赋值完成后调用） */
    private void applyStkIoBillEntryRefSnapshots(StkIoBill bill, StkIoBillEntry e, int billType) {
        if (e == null) {
            return;
        }
        if (bill != null && StringUtils.isNotEmpty(bill.getBillNo())) {
            e.setBillNo(bill.getBillNo());
        }
        if (billType == 101) {
            e.setWarehouseIdStr(idStr(e.getWarehouseId()));
            e.setSupplierIdStr(StringUtils.isNotEmpty(e.getSupplerId()) ? e.getSupplerId().trim() : null);
            e.setDepartmentIdStr(idStr(bill != null ? bill.getDepartmentId() : null));
        } else if (billType == 201 || billType == 301) {
            e.setWarehouseIdStr(idStr(e.getWarehouseId()));
            e.setSupplierIdStr(StringUtils.isNotEmpty(e.getSupplerId()) ? e.getSupplerId().trim() : null);
            e.setDepartmentIdStr(idStr(bill != null ? bill.getDepartmentId() : null));
        } else if (billType == 401) {
            e.setWarehouseIdStr(idStr(e.getWarehouseId()));
            e.setSupplierIdStr(StringUtils.isNotEmpty(e.getSupplerId()) ? e.getSupplerId().trim() : null);
            e.setDepartmentIdStr(idStr(bill != null ? bill.getDepartmentId() : null));
        }
    }

    /**
     * 从耗材档案填充明细行上的名称/规格/型号/厂家快照（历史追溯；仅在对应字段为空时写入）
     */
    private void fillEntryMaterialSnapshot(StkIoBillEntry entry, String tenantId) {
        if (entry == null || entry.getMaterialId() == null) {
            return;
        }
        FdMaterial m = null;
        if (StringUtils.isNotEmpty(tenantId)) {
            m = fdMaterialMapper.selectFdMaterialByIdAndTenant(entry.getMaterialId(), tenantId);
        }
        if (m == null) {
            m = fdMaterialMapper.selectFdMaterialById(entry.getMaterialId());
        }
        if (m == null) {
            return;
        }
        if (StringUtils.isEmpty(entry.getMaterialName())) {
            entry.setMaterialName(m.getName());
        }
        if (StringUtils.isEmpty(entry.getMaterialSpeci())) {
            entry.setMaterialSpeci(m.getSpeci());
        }
        if (StringUtils.isEmpty(entry.getMaterialModel())) {
            entry.setMaterialModel(m.getModel());
        }
        if (entry.getMaterialFactoryId() == null && m.getFactoryId() != null) {
            entry.setMaterialFactoryId(m.getFactoryId());
        }
    }

    private void updateInventory(StkIoBill stkIoBill,List<StkIoBillEntry> stkIoBillEntryList){

        Integer billType = stkIoBill.getBillType();
        Map<Long, FdWarehouse> warehouseCache = new HashMap<>();
        Map<Long, FdSupplier> supplierCache = new HashMap<>();
        Set<Long> materialIds = new HashSet<>();
        if (stkIoBillEntryList != null) {
            for (StkIoBillEntry e : stkIoBillEntryList) {
                if (e != null && e.getMaterialId() != null) {
                    materialIds.add(e.getMaterialId());
                }
            }
        }
        Map<Long, FdMaterial> materialCache = MaterialSnapshotAssembler.loadMap(fdMaterialMapper, materialIds);
        FdWarehouse headerWarehouse = null;
        if (stkIoBill.getWarehouseId() != null) {
            headerWarehouse = fdWarehouseMapper.selectFdWarehouseById(String.valueOf(stkIoBill.getWarehouseId()));
            if (headerWarehouse != null) {
                warehouseCache.put(stkIoBill.getWarehouseId(), headerWarehouse);
            }
        }
        StkInventory stkInventory = null;
        for (int i = 0; i < stkIoBillEntryList.size(); i++) {
            StkIoBillEntry entry = stkIoBillEntryList.get(i);
            if (entry == null) {
                continue;
            }
            if (entry.getDelFlag() != null && entry.getDelFlag() == 1) {
                continue;
            }
            // 入库明细已写过仓库库存则跳过，避免重复审核或异常改单后再次写入
            if (billType != null && billType == 101 && entry.getStkInventoryId() != null) {
                continue;
            }
            Long lineSupplerId = resolveInboundLineSupplierId(stkIoBill, entry);

            if(entry.getQty() != null && BigDecimal.ZERO.compareTo(entry.getQty()) != 0){
                if(billType == 101){//入库
                    // 批次表：若该批次号不存在则插入一条批次记录，用于追溯；并关联 batch_id 到库存
                    StkBatch stkBatch = null;
                    if (StringUtils.isNotEmpty(entry.getBatchNo())) {
                        stkBatch = stkBatchMapper.selectByBatchNo(entry.getBatchNo());
                        if (stkBatch == null) {
                            stkBatch = buildStkBatchForInbound(entry, stkIoBill, lineSupplerId, materialCache, supplierCache, warehouseCache);
                            stkBatchMapper.insertStkBatch(stkBatch);
                        }
                    }

                    stkInventory = new StkInventory();
                    stkInventory.setBatchNo(entry.getBatchNo());
                    if (stkBatch != null) {
                        stkInventory.setBatchId(stkBatch.getId());
                        stkInventory.setFactoryId(stkBatch.getFactoryId());
                    }
                    stkInventory.setMaterialNo(entry.getBatchNumber());
                    stkInventory.setMaterialId(entry.getMaterialId());
                    stkInventory.setWarehouseId(stkIoBill.getWarehouseId());
                    stkInventory.setQty(entry.getQty());
                    // 优先使用 unitPrice，如果为空则使用 price
                    BigDecimal unitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
                    stkInventory.setUnitPrice(unitPrice);
                    BigDecimal rkAmt = unitPrice != null ? entry.getQty().multiply(unitPrice) : BigDecimal.ZERO;
                    stkInventory.setAmt(rkAmt);
                    stkInventory.setMaterialDate(new Date());
                    stkInventory.setWarehouseDate(new Date());
                    stkInventory.setSupplierId(lineSupplerId);
                    stkInventory.setMainBarcode(entry.getMainBarcode());
                    stkInventory.setSubBarcode(entry.getSubBarcode());
                    stkInventory.setBeginTime(entry.getBeginTime());
                    stkInventory.setEndTime(entry.getEndTime());
                    stkInventory.setReceiptOrderNo(stkIoBill.getBillNo());
                    stkInventory.setCreateTime(new Date());
                    stkInventory.setCreateBy(SecurityUtils.getUserIdStr());
            stkInventory.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    stkInventory.setBatchNumber(entry.getBatchNumber());
                    if (StringUtils.isEmpty(stkInventory.getTenantId())) {
                        stkInventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    }
                    if (StringUtils.isNotEmpty(stkIoBill.getSettlementType())) {
                        stkInventory.setSettlementType(stkIoBill.getSettlementType());
                    }
                    InventoryMaterialSnapshotHelper.fillWarehouseRow(stkInventory, entry, fdMaterialMapper, stkIoBill.getTenantId(), materialCache);
                    stkInventoryMapper.insertStkInventory(stkInventory);
                    // 插仓库流水（lx=RK），反写仓库库存id到流水和入库单明细
                    HcCkFlow rkFlow = new HcCkFlow();
                    rkFlow.setBillId(stkIoBill.getId());
                    rkFlow.setEntryId(entry.getId());
                    rkFlow.setWarehouseId(stkIoBill.getWarehouseId());
                    rkFlow.setMaterialId(entry.getMaterialId());
                    rkFlow.setBatchNo(entry.getBatchNo());
                    rkFlow.setBatchNumber(entry.getBatchNumber());
                    rkFlow.setQty(entry.getQty());
                    rkFlow.setUnitPrice(stkInventory.getUnitPrice());
                    rkFlow.setAmt(rkAmt);
                    rkFlow.setBeginTime(entry.getBeginTime());
                    rkFlow.setEndTime(entry.getEndTime());
                    rkFlow.setMainBarcode(entry.getMainBarcode());
                    rkFlow.setSubBarcode(entry.getSubBarcode());
                    rkFlow.setSupplierId(lineSupplerId);
                    rkFlow.setFactoryId(stkInventory.getFactoryId());
                    rkFlow.setLx("RK");
                    rkFlow.setBatchId(stkInventory.getBatchId());
                    rkFlow.setOriginBusinessType("入库结算");
                    rkFlow.setKcNo(stkInventory.getId());
                    rkFlow.setFlowTime(new Date());
                    rkFlow.setDelFlag(0);
                    rkFlow.setCreateTime(new Date());
                    rkFlow.setCreateBy(SecurityUtils.getUserIdStr());
            rkFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(rkFlow.getTenantId())) rkFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(rkFlow, stkIoBill, entry, stkIoBill.getWarehouseId(), lineSupplerId, stkIoBill.getDepartmentId(), fdMaterialMapper, materialCache);
                    hcCkFlowMapper.insertHcCkFlow(rkFlow);
                    if (entry.getId() != null) {
                        stkIoBillMapper.updateStkIoBillEntryInboundWhRef(entry.getId(), stkInventory.getId());
                    }
                    hcBarcodeLifecycleService.onLowValueInbound101(stkIoBill, entry, stkInventory, headerWarehouse);
                }else if(billType == 201){//出库
                    String batchNo = entry.getBatchNo();
                    BigDecimal qty = entry.getQty();
                    if (StringUtils.isEmpty(batchNo)) {
                        throw new ServiceException("出库批次号不能为空");
                    }
                    if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new ServiceException(String.format("出库数量必须大于0，批次号：%s", batchNo));
                    }
                    Long warehouseId = stkIoBill.getWarehouseId();
                    // 优先使用批次号和仓库ID精确查询，如果查不到再使用仅批次号查询
                    StkInventory inventory = null;
                    if(warehouseId != null){
                        inventory = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(batchNo, warehouseId);
                    }
                    if(inventory == null){
                        inventory = stkInventoryMapper.selectStkInventoryOne(batchNo);
                    }

                    if(inventory == null){
                        throw new ServiceException(String.format("出库-批次号：%s，不存在!", batchNo));
                    }

                    validateInventory(entry, warehouseId, stkIoBillEntryList, i + 1);

                    BigDecimal unitPrice = inventory.getUnitPrice();//单价

                    String updateBy = SecurityUtils.getUserIdStr();
                    int decRows = stkInventoryMapper.decreaseStkInventoryQty(inventory.getId(), qty, updateBy);
                    if (decRows == 0) {
                        StkInventory latest = stkInventoryMapper.selectStkInventoryRowById(inventory.getId());
                        BigDecimal cur = latest != null && latest.getQty() != null ? latest.getQty() : BigDecimal.ZERO;
                        throw new ServiceException(String.format(
                                "实际库存不足，出库审核已拒绝。批次：%s，本行出库：%s，当前库存：%s（可能与他单并发或本单多行合计超库存，请刷新后重试）",
                                batchNo, qty, cur));
                    }
                    if (inventory.getQty() != null) {
                        inventory.setQty(inventory.getQty().subtract(qty));
                        if (unitPrice != null) {
                            inventory.setAmt(inventory.getQty().multiply(unitPrice));
                        }
                    }

                    // 插仓库流水（lx=CK，kc_no=仓库库存id）
                    HcCkFlow ckFlow = new HcCkFlow();
                    ckFlow.setBillId(stkIoBill.getId());
                    ckFlow.setEntryId(entry.getId());
                    ckFlow.setWarehouseId(stkIoBill.getWarehouseId());
                    ckFlow.setMaterialId(entry.getMaterialId());
                    ckFlow.setBatchNo(entry.getBatchNo());
                    ckFlow.setBatchNumber(entry.getBatchNumber());
                    ckFlow.setQty(entry.getQty());
                    ckFlow.setUnitPrice(entry.getUnitPrice());
                    ckFlow.setAmt(entry.getAmt());
                    ckFlow.setBeginTime(entry.getBeginTime());
                    ckFlow.setEndTime(entry.getEndTime());
                    ckFlow.setMainBarcode(inventory.getMainBarcode());
                    ckFlow.setSubBarcode(inventory.getSubBarcode());
                    Long ckSup = resolveStockFlowSupplierId(stkIoBill, entry, inventory);
                    ckFlow.setSupplierId(ckSup);
                    ckFlow.setFactoryId(resolveFactoryId(inventory));
                    ckFlow.setLx("CK");
                    ckFlow.setBatchId(inventory.getBatchId());
                    ckFlow.setOriginBusinessType("出库结算");
                    ckFlow.setKcNo(inventory.getId());
                    ckFlow.setFlowTime(new Date());
                    ckFlow.setDelFlag(0);
                    ckFlow.setCreateTime(new Date());
                    ckFlow.setCreateBy(SecurityUtils.getUserIdStr());
            ckFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(ckFlow.getTenantId())) ckFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(ckFlow, stkIoBill, entry, stkIoBill.getWarehouseId(), ckSup, stkIoBill.getDepartmentId(), fdMaterialMapper, materialCache);
                    hcCkFlowMapper.insertHcCkFlow(ckFlow);
                    // 出库审核即插入科室库存（未确认），记录单据主表id、明细id、单据号、单据类型，便于收货确认时精确定位
                    StkDepInventory stkDepInventory = new StkDepInventory();
                    stkDepInventory.setMaterialId(entry.getMaterialId());
                    stkDepInventory.setMaterialNo(inventory.getMaterialNo());
                    stkDepInventory.setDepartmentId(stkIoBill.getDepartmentId());
                    stkDepInventory.setQty(entry.getQty());
                    BigDecimal depUnitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : inventory.getUnitPrice();
                    stkDepInventory.setUnitPrice(depUnitPrice);
                    stkDepInventory.setAmt(depUnitPrice != null ? entry.getQty().multiply(depUnitPrice) : BigDecimal.ZERO);
                    stkDepInventory.setBatchNo(entry.getBatchNo());
                    stkDepInventory.setBatchId(inventory.getBatchId());
                    // 科室库存「出库日期」存出库单审核日（非仓库入库时的 material_date）
                    Date outAuditDate = stkIoBill.getAuditDate() != null ? stkIoBill.getAuditDate() : new Date();
                    stkDepInventory.setMaterialDate(outAuditDate);
                    stkDepInventory.setWarehouseDate(inventory.getWarehouseDate());
                    stkDepInventory.setWarehouseId(stkIoBill.getWarehouseId());
                    stkDepInventory.setBeginDate(entry.getBeginTime() != null ? entry.getBeginTime() : inventory.getBeginTime());
                    stkDepInventory.setEndDate(entry.getEndTime() != null ? entry.getEndTime() : inventory.getEndTime());
                    Long ckLineSup = resolveStockFlowSupplierId(stkIoBill, entry, inventory);
                    stkDepInventory.setSupplierId(ckLineSup != null ? String.valueOf(ckLineSup) : null);
                    stkDepInventory.setFactoryId(resolveFactoryId(inventory));
                    stkDepInventory.setMainBarcode(inventory.getMainBarcode());
                    stkDepInventory.setSubBarcode(inventory.getSubBarcode());
                    stkDepInventory.setOutOrderNo(stkIoBill.getBillNo());
                    stkDepInventory.setBatchNumber(entry.getBatchNumber());
                    stkDepInventory.setReceiptConfirmStatus(0);
                    stkDepInventory.setBillId(stkIoBill.getId());
                    stkDepInventory.setBillEntryId(entry.getId());
                    stkDepInventory.setBillNo(stkIoBill.getBillNo());
                    stkDepInventory.setBillType(201);
                    stkDepInventory.setRemark("本库存由科室出库业务生成");
                    if (StringUtils.isEmpty(stkDepInventory.getTenantId())) {
                        stkDepInventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    }
                    if (StringUtils.isNotEmpty(stkIoBill.getSettlementType())) {
                        stkDepInventory.setSettlementType(stkIoBill.getSettlementType());
                    }
                    InventoryMaterialSnapshotHelper.fillDepRow(stkDepInventory, entry, inventory, fdMaterialMapper, stkIoBill.getTenantId(), materialCache);
                    // 科室库存 kc_no = 来源仓库库存 id（与出库仓库流水 CK 的 kc_no 一致）
                    if (inventory.getId() != null) {
                        stkDepInventory.setKcNo(inventory.getId());
                    }
                    stkDepInventoryMapper.insertStkDepInventory(stkDepInventory);
                    if (entry.getId() != null) {
                        stkIoBillMapper.updateStkIoBillEntryOutboundAuditRefs(entry.getId(), inventory.getId(), stkDepInventory.getId());
                    }
                    hcBarcodeLifecycleService.onLowValueOutbound201(stkIoBill, entry, inventory, stkDepInventory, headerWarehouse);
                }else if(billType == 301){//退货
                    String batchNo = entry.getBatchNo();
                    BigDecimal qty = entry.getQty();
                    if (StringUtils.isEmpty(batchNo)) {
                        throw new ServiceException("退货批次号不能为空");
                    }
                    if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new ServiceException(String.format("退货数量必须大于0，批次号：%s", batchNo));
                    }
                    StkInventory inventory = stkInventoryMapper.selectStkInventoryOne(batchNo);

                    if(inventory == null){
                        throw new ServiceException(String.format("退货-批次号：%s，不存在!", batchNo));
                    }
                    BigDecimal unitPrice = inventory.getUnitPrice();
                    String updateBy301 = SecurityUtils.getUserIdStr();
                    int decRows301 = stkInventoryMapper.decreaseStkInventoryQty(inventory.getId(), qty, updateBy301);
                    if (decRows301 == 0) {
                        StkInventory latest = stkInventoryMapper.selectStkInventoryRowById(inventory.getId());
                        BigDecimal cur = latest != null && latest.getQty() != null ? latest.getQty() : BigDecimal.ZERO;
                        throw new ServiceException(String.format(
                                "实际库存不足，退货审核已拒绝。批次：%s，本行退货：%s，当前库存：%s（可能与他单并发，请刷新后重试）",
                                batchNo, qty, cur));
                    }
                    if (inventory.getQty() != null) {
                        inventory.setQty(inventory.getQty().subtract(qty));
                        if (unitPrice != null) {
                            inventory.setAmt(inventory.getQty().multiply(unitPrice));
                        }
                    }
                    // 插仓库流水（lx=TH，kc_no=仓库库存id）
                    HcCkFlow thFlow = new HcCkFlow();
                    thFlow.setBillId(stkIoBill.getId());
                    thFlow.setEntryId(entry.getId());
                    thFlow.setWarehouseId(stkIoBill.getWarehouseId() != null ? stkIoBill.getWarehouseId() : inventory.getWarehouseId());
                    thFlow.setMaterialId(entry.getMaterialId());
                    thFlow.setBatchNo(entry.getBatchNo());
                    thFlow.setBatchNumber(entry.getBatchNumber());
                    thFlow.setQty(entry.getQty());
                    thFlow.setUnitPrice(inventory.getUnitPrice());
                    thFlow.setAmt(entry.getAmt());
                    thFlow.setBeginTime(entry.getBeginTime());
                    thFlow.setEndTime(entry.getEndTime());
                    Long thSup = resolveStockFlowSupplierId(stkIoBill, entry, inventory);
                    thFlow.setSupplierId(thSup);
                    thFlow.setFactoryId(resolveFactoryId(inventory));
                    thFlow.setMainBarcode(inventory.getMainBarcode());
                    thFlow.setSubBarcode(inventory.getSubBarcode());
                    thFlow.setLx("TH");
                    thFlow.setBatchId(inventory.getBatchId());
                    thFlow.setOriginBusinessType("退货结算");
                    thFlow.setKcNo(inventory.getId());
                    thFlow.setFlowTime(new Date());
                    thFlow.setDelFlag(0);
                    thFlow.setCreateTime(new Date());
                    thFlow.setCreateBy(SecurityUtils.getUserIdStr());
            thFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(thFlow.getTenantId())) thFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(thFlow, stkIoBill, entry, inventory.getWarehouseId(), thSup, stkIoBill.getDepartmentId(), fdMaterialMapper, materialCache);
                    hcCkFlowMapper.insertHcCkFlow(thFlow);
                    hcBarcodeLifecycleService.onLowValueReturn301(stkIoBill, entry, inventory, headerWarehouse);
                }else if(billType == 401){//退库（仅允许对已收货确认的科室库存退库；优先按明细 kc_no=科室库存 id 锁定行）
                    BigDecimal qty = entry.getQty();//退库数量
                    if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new ServiceException("退库数量必须大于0");
                    }

                    Long returnWarehouseId401 = entry.getWarehouseId();
                    if (returnWarehouseId401 == null) {
                        throw new ServiceException("退库目标仓库ID不能为空");
                    }

                    StkDepInventory stkDepInventory;
                    String batchNo = entry.getBatchNo();
                    Long depInvKey401 = entry.resolveDepInventoryKeyForDepOps();
                    if (depInvKey401 != null) {
                        stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryById(depInvKey401);
                        if (stkDepInventory == null) {
                            throw new ServiceException(String.format("退库-科室库存不存在或无权访问，id=%s", depInvKey401));
                        }
                        if (!returnWarehouseId401.equals(stkDepInventory.getWarehouseId())) {
                            throw new ServiceException(String.format("退库-科室库存id：%s 与单据仓库不一致", depInvKey401));
                        }
                        if (stkDepInventory.getReceiptConfirmStatus() == null || stkDepInventory.getReceiptConfirmStatus() != 1) {
                            throw new ServiceException(String.format("退库-科室库存id：%s 未收货确认，不能退库", depInvKey401));
                        }
                        if (StringUtils.isNotEmpty(batchNo) && !batchNo.equals(stkDepInventory.getBatchNo())) {
                            throw new ServiceException("退库明细批次号与科室库存不一致，请刷新后重试");
                        }
                        if (StringUtils.isEmpty(batchNo)) {
                            batchNo = stkDepInventory.getBatchNo();
                            entry.setBatchNo(batchNo);
                        }
                    } else {
                        if (StringUtils.isEmpty(batchNo)) {
                            throw new ServiceException("退库批次号不能为空（或请指定科室库存id）");
                        }
                        stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryOne(batchNo, returnWarehouseId401);
                        if(stkDepInventory == null){
                            throw new ServiceException(String.format("退库-批次号：%s，未收货确认或不存在，不能退库!", batchNo));
                        }
                        if(stkDepInventory.getReceiptConfirmStatus() == null || stkDepInventory.getReceiptConfirmStatus() != 1){
                            throw new ServiceException(String.format("退库-批次号：%s，科室库存未收货确认，不能退库!", batchNo));
                        }
                    }
                    fillTk401EntryFromDepInventory(stkIoBill, entry);
                    if (entry.getDepInventoryId() == null) {
                        entry.setDepInventoryId(stkDepInventory.getId());
                    }

                    BigDecimal stkDepInventoryQty = stkDepInventory.getQty();//科室库存实际数量
                    if(qty.compareTo(stkDepInventoryQty) > 0){
                        throw new ServiceException(String.format("科室库存不足！退库数量：%s，实际库存：%s", qty,stkDepInventoryQty));
                    }
                    BigDecimal depNewQty = stkDepInventoryQty.subtract(qty);
                    BigDecimal depUnitPrice = stkDepInventory.getUnitPrice() != null
                            ? stkDepInventory.getUnitPrice()
                            : (entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice());
                    BigDecimal depNewAmt = depUnitPrice != null ? depNewQty.multiply(depUnitPrice) : BigDecimal.ZERO;
                    stkDepInventory.setQty(depNewQty);
                    stkDepInventory.setAmt(depNewAmt);
                    stkDepInventory.setUpdateTime(new Date());
                    stkDepInventory.setUpdateBy(SecurityUtils.getUserIdStr());
            stkDepInventory.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    stkDepInventoryMapper.updateStkDepInventory(stkDepInventory);

                    // 更新仓库库存数量（必须按仓库精确锁定）
                    StkInventory inventory = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(batchNo, returnWarehouseId401);
                    boolean createdWhInv401 = false;

                    // 仓库库存不存在时：按退库数量新建库存行（新主键无并发覆盖问题）
                    if (inventory == null) {
                        StkBatch stkBatch = stkBatchMapper.selectByBatchNo(batchNo);
                        if (stkBatch == null || stkBatch.getId() == null) {
                            throw new ServiceException(String.format("退库-批次字典不存在：%s", batchNo));
                        }

                        inventory = new StkInventory();
                        inventory.setBatchNo(entry.getBatchNo());
                        inventory.setBatchId(stkBatch.getId());
                        inventory.setMaterialNo(entry.getBatchNumber());
                        inventory.setMaterialId(entry.getMaterialId());
                        inventory.setWarehouseId(returnWarehouseId401);
                        inventory.setQty(qty);

                        BigDecimal unitPriceNew = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
                        inventory.setUnitPrice(unitPriceNew);
                        inventory.setAmt(unitPriceNew != null ? qty.multiply(unitPriceNew) : BigDecimal.ZERO);

                        inventory.setMaterialDate(new Date());
                        inventory.setWarehouseDate(new Date());
                        Long invSup401 = parseSupplerIdString(stkDepInventory.getSupplierId());
                        if (invSup401 == null) {
                            invSup401 = parseSupplerIdString(entry.getSupplerId());
                        }
                        inventory.setSupplierId(invSup401);
                        inventory.setFactoryId(stkBatch.getFactoryId() != null ? stkBatch.getFactoryId() : stkDepInventory.getFactoryId());
                        inventory.setMainBarcode(entry.getMainBarcode());
                        inventory.setSubBarcode(entry.getSubBarcode());
                        Date beginTk401 = coalesceDate(entry.getBeginTime(), stkDepInventory.getBeginDate());
                        Date endTk401 = coalesceDate(entry.getEndTime(), stkDepInventory.getEndDate());
                        inventory.setBeginTime(beginTk401);
                        inventory.setEndTime(endTk401);
                        entry.setBeginTime(beginTk401);
                        entry.setEndTime(endTk401);
                        if (invSup401 != null) {
                            entry.setSupplerId(String.valueOf(invSup401));
                            entry.setSupplierIdStr(String.valueOf(invSup401));
                        }
                        inventory.setReceiptOrderNo(stkIoBill.getBillNo());
                        inventory.setBatchNumber(entry.getBatchNumber());
                        inventory.setCreateTime(new Date());
                        inventory.setCreateBy(SecurityUtils.getUserIdStr());
            inventory.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                        if (StringUtils.isEmpty(inventory.getTenantId())) {
                            inventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                        }
                        if (StringUtils.isNotEmpty(stkIoBill.getSettlementType())) {
                            inventory.setSettlementType(stkIoBill.getSettlementType());
                        }
                        stkInventoryMapper.insertStkInventory(inventory);
                        createdWhInv401 = true;
                    }

                    BigDecimal unitPrice = inventory.getUnitPrice() != null ? inventory.getUnitPrice() : BigDecimal.ZERO;
                    BigDecimal returnAmt = entry.getAmt() != null ? entry.getAmt() : qty.multiply(unitPrice);

                    if (!createdWhInv401) {
                        String updateBy401 = SecurityUtils.getUserIdStr();
                        int incRows401 = stkInventoryMapper.increaseStkInventoryQty(inventory.getId(), qty, updateBy401);
                        if (incRows401 == 0) {
                            throw new ServiceException(String.format(
                                    "退库回写仓库库存失败（库存不存在或无权访问），批次：%s，库存id=%s",
                                    batchNo, inventory.getId()));
                        }
                        BigDecimal inventoryQty = inventory.getQty() == null ? qty : inventory.getQty().add(qty);
                        inventory.setQty(inventoryQty);
                        inventory.setAmt(inventoryQty.multiply(unitPrice));
                    }
                    persistTk401EntryAfterWhInventoryAudit(stkIoBill, entry, inventory, stkDepInventory);
                    Date flowBegin401 = coalesceDate(entry.getBeginTime(), stkDepInventory.getBeginDate());
                    Date flowEnd401 = coalesceDate(entry.getEndTime(), stkDepInventory.getEndDate());
                    // 插仓库流水（lx=TK，kc_no=仓库库存id）
                    HcCkFlow tkFlow = new HcCkFlow();
                    tkFlow.setBillId(stkIoBill.getId());
                    tkFlow.setEntryId(entry.getId());
                    tkFlow.setWarehouseId(returnWarehouseId401);
                    tkFlow.setMaterialId(entry.getMaterialId());
                    tkFlow.setBatchNo(entry.getBatchNo());
                    tkFlow.setBatchNumber(entry.getBatchNumber());
                    tkFlow.setQty(entry.getQty());
                    tkFlow.setUnitPrice(unitPrice);
                    tkFlow.setAmt(returnAmt);
                    tkFlow.setBeginTime(flowBegin401);
                    tkFlow.setEndTime(flowEnd401);
                    Long tkSup401 = parseSupplerIdString(stkDepInventory.getSupplierId());
                    if (tkSup401 == null) {
                        tkSup401 = resolveStockFlowSupplierId(stkIoBill, entry, inventory);
                    }
                    tkFlow.setSupplierId(tkSup401);
                    tkFlow.setFactoryId(resolveFactoryId(inventory));
                    tkFlow.setMainBarcode(inventory.getMainBarcode());
                    tkFlow.setSubBarcode(inventory.getSubBarcode());
                    tkFlow.setLx("TK");
                    tkFlow.setBatchId(inventory.getBatchId());
                    tkFlow.setOriginBusinessType("退库结算");
                    tkFlow.setKcNo(inventory.getId());
                    tkFlow.setFlowTime(new Date());
                    tkFlow.setDelFlag(0);
                    tkFlow.setCreateTime(new Date());
                    tkFlow.setCreateBy(SecurityUtils.getUserIdStr());
            tkFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(tkFlow.getTenantId())) tkFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(tkFlow, stkIoBill, entry, returnWarehouseId401, tkSup401, stkDepInventory.getDepartmentId(), fdMaterialMapper, materialCache);
                    hcCkFlowMapper.insertHcCkFlow(tkFlow);

                    // 插科室流水（lx=TK，kc_no=科室库存id）
                    HcKsFlow ksTkFlow = new HcKsFlow();
                    ksTkFlow.setBillId(stkIoBill.getId());
                    ksTkFlow.setEntryId(entry.getId());
                    ksTkFlow.setDepartmentId(stkDepInventory.getDepartmentId());
                    ksTkFlow.setWarehouseId(returnWarehouseId401);
                    ksTkFlow.setMaterialId(entry.getMaterialId());
                    ksTkFlow.setBatchNo(entry.getBatchNo());
                    ksTkFlow.setBatchNumber(entry.getBatchNumber());
                    ksTkFlow.setBatchId(inventory.getBatchId());
                    ksTkFlow.setQty(entry.getQty());
                    ksTkFlow.setUnitPrice(depUnitPrice);
                    ksTkFlow.setAmt(depUnitPrice != null ? entry.getQty().multiply(depUnitPrice) : returnAmt);
                    ksTkFlow.setBeginTime(flowBegin401);
                    ksTkFlow.setEndTime(flowEnd401);
                    Long ksSupplierId = parseSupplerIdString(stkDepInventory.getSupplierId());
                    if (ksSupplierId == null) {
                        ksSupplierId = resolveStockFlowSupplierId(stkIoBill, entry, inventory);
                    }
                    ksTkFlow.setSupplierId(ksSupplierId != null ? String.valueOf(ksSupplierId) : null);
                    ksTkFlow.setFactoryId(resolveFactoryId(inventory));
                    ksTkFlow.setMainBarcode(inventory.getMainBarcode());
                    ksTkFlow.setSubBarcode(inventory.getSubBarcode());
                    ksTkFlow.setKcNo(stkDepInventory.getId());
                    ksTkFlow.setLx("TK");
                    ksTkFlow.setOriginBusinessType("退库结算");
                    ksTkFlow.setFlowTime(new Date());
                    ksTkFlow.setDelFlag(0);
                    ksTkFlow.setCreateTime(new Date());
                    ksTkFlow.setCreateBy(SecurityUtils.getUserIdStr());
            ksTkFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(ksTkFlow.getTenantId())) ksTkFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    InventoryMaterialSnapshotHelper.enrichHcKsFlowAfterStkIo(ksTkFlow, stkIoBill, entry, returnWarehouseId401, stkDepInventory.getDepartmentId(), fdMaterialMapper, materialCache);
                    hcKsFlowMapper.insertHcKsFlow(ksTkFlow);
                    FdWarehouse wh401 = fdWarehouseMapper.selectFdWarehouseById(String.valueOf(returnWarehouseId401));
                    hcBarcodeLifecycleService.onLowValueTk401(stkIoBill, entry, inventory, stkDepInventory, wh401);
                } else if (billType == 501) {// 仓库调拨：审核时已生成 hc_ck_flow 转出(ZC)+转入(ZR)，勿重复补流水
                    Long outWarehouseId = stkIoBill.getWarehouseId();  // 转出仓库
                    Long inWarehouseId = stkIoBill.getDepartmentId(); // 调拨单中 department_id 存调入仓库id
                    if (outWarehouseId == null) {
                        throw new ServiceException("调拨单转出仓库不能为空");
                    }
                    if (inWarehouseId == null) {
                        throw new ServiceException("调拨单调入仓库不能为空");
                    }
                    String batchNo = entry.getBatchNo();
                    BigDecimal qty = entry.getQty();

                    // 1) 转出仓库：优先按明细 stk_inventory_id（兼容旧 kc_no）查库存，否则按批次号+转出仓库查；扣减并插流水 ZC
                    StkInventory outInventory = null;
                    Long whInvKey501 = entry.resolveStkInventoryKeyForWarehouseOps();
                    if (whInvKey501 != null) {
                        outInventory = stkInventoryMapper.selectStkInventoryById(whInvKey501);
                    }
                    if (outInventory == null) {
                        outInventory = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(batchNo, outWarehouseId);
                    }
                    if (outInventory == null) {
                        outInventory = stkInventoryMapper.selectStkInventoryOne(batchNo);
                    }
                    if (outInventory == null) {
                        throw new ServiceException(String.format("调拨-批次号：%s，在转出仓库不存在!", batchNo));
                    }
                    if (!outWarehouseId.equals(outInventory.getWarehouseId())) {
                        throw new ServiceException(String.format("调拨-批次号：%s，不在转出仓库!", batchNo));
                    }
                    validateInventory(entry, outWarehouseId, stkIoBillEntryList, i + 1);
                    BigDecimal unitPrice = outInventory.getUnitPrice();
                    String updateBy501 = SecurityUtils.getUserIdStr();
                    int decOut = stkInventoryMapper.decreaseStkInventoryQty(outInventory.getId(), qty, updateBy501);
                    if (decOut == 0) {
                        StkInventory latestOut = stkInventoryMapper.selectStkInventoryById(outInventory.getId());
                        BigDecimal curOut = latestOut != null && latestOut.getQty() != null ? latestOut.getQty() : BigDecimal.ZERO;
                        throw new ServiceException(String.format(
                                "调拨转出库存不足，审核已拒绝。批次：%s，本行数量：%s，当前库存：%s（请刷新后重试）",
                                batchNo, qty, curOut));
                    }
                    outInventory = stkInventoryMapper.selectStkInventoryById(outInventory.getId());
                    if (outInventory == null) {
                        throw new ServiceException(String.format("调拨转出扣减后重新加载库存失败，批次：%s", batchNo));
                    }

                    HcCkFlow zcFlow = new HcCkFlow();
                    zcFlow.setBillId(stkIoBill.getId());
                    zcFlow.setEntryId(entry.getId());
                    zcFlow.setWarehouseId(outWarehouseId);
                    zcFlow.setMaterialId(entry.getMaterialId());
                    zcFlow.setBatchNo(entry.getBatchNo());
                    zcFlow.setBatchNumber(entry.getBatchNumber());
                    zcFlow.setQty(entry.getQty());
                    zcFlow.setUnitPrice(entry.getUnitPrice());
                    zcFlow.setAmt(entry.getAmt());
                    zcFlow.setBeginTime(entry.getBeginTime());
                    zcFlow.setEndTime(entry.getEndTime());
                    Long zcSup = resolveStockFlowSupplierId(stkIoBill, entry, outInventory);
                    zcFlow.setSupplierId(zcSup);
                    zcFlow.setFactoryId(resolveFactoryId(outInventory));
                    zcFlow.setMainBarcode(outInventory.getMainBarcode());
                    zcFlow.setSubBarcode(outInventory.getSubBarcode());
                    zcFlow.setLx("ZC");
                    zcFlow.setBatchId(outInventory.getBatchId());
                    zcFlow.setOriginBusinessType("调拨转出");
                    zcFlow.setKcNo(outInventory.getId());
                    zcFlow.setFlowTime(new Date());
                    zcFlow.setDelFlag(0);
                    zcFlow.setCreateTime(new Date());
                    zcFlow.setCreateBy(SecurityUtils.getUserIdStr());
            zcFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(zcFlow.getTenantId())) zcFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(zcFlow, stkIoBill, entry, outWarehouseId, zcSup, null, fdMaterialMapper, materialCache);
                    hcCkFlowMapper.insertHcCkFlow(zcFlow);

                    // 2) 转入仓库：增加库存，插流水 ZR（供应商与转出库存行一致）
                    Long transferSup = resolveStockFlowSupplierId(stkIoBill, entry, outInventory);
                    StkInventory inInventory = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(batchNo, inWarehouseId);
                    if (inInventory == null) {
                        StkBatch stkBatch = null;
                        if (StringUtils.isNotEmpty(batchNo)) {
                            stkBatch = stkBatchMapper.selectByBatchNo(batchNo);
                            if (stkBatch == null) {
                                stkBatch = buildStkBatchForInbound(entry, stkIoBill, transferSup, materialCache, supplierCache, warehouseCache);
                                stkBatchMapper.insertStkBatch(stkBatch);
                            }
                        }
                        inInventory = new StkInventory();
                        inInventory.setBatchNo(batchNo);
                        if (stkBatch != null) {
                            inInventory.setBatchId(stkBatch.getId());
                            inInventory.setFactoryId(stkBatch.getFactoryId());
                        }
                        inInventory.setMaterialNo(entry.getBatchNumber());
                        inInventory.setMaterialId(entry.getMaterialId());
                        inInventory.setWarehouseId(inWarehouseId);
                        inInventory.setQty(qty);
                        BigDecimal inUnitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
                        inInventory.setUnitPrice(inUnitPrice);
                        BigDecimal zrAmt = inUnitPrice != null ? qty.multiply(inUnitPrice) : BigDecimal.ZERO;
                        inInventory.setAmt(zrAmt);
                        inInventory.setMaterialDate(new Date());
                        inInventory.setWarehouseDate(new Date());
                        inInventory.setSupplierId(transferSup);
                        inInventory.setBeginTime(entry.getBeginTime());
                        inInventory.setEndTime(entry.getEndTime());
                        inInventory.setMainBarcode(entry.getMainBarcode());
                        inInventory.setSubBarcode(entry.getSubBarcode());
                        inInventory.setReceiptOrderNo(stkIoBill.getBillNo());
                        inInventory.setCreateTime(new Date());
                        inInventory.setCreateBy(SecurityUtils.getUserIdStr());
            inInventory.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                        if (StringUtils.isEmpty(inInventory.getTenantId())) {
                            inInventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                        }
                        stkInventoryMapper.insertStkInventory(inInventory);

                        HcCkFlow zrFlow = new HcCkFlow();
                        zrFlow.setBillId(stkIoBill.getId());
                        zrFlow.setEntryId(entry.getId());
                        zrFlow.setWarehouseId(inWarehouseId);
                        zrFlow.setMaterialId(entry.getMaterialId());
                        zrFlow.setBatchNo(entry.getBatchNo());
                        zrFlow.setBatchNumber(entry.getBatchNumber());
                        zrFlow.setQty(entry.getQty());
                        zrFlow.setUnitPrice(inInventory.getUnitPrice());
                        zrFlow.setAmt(zrAmt);
                        zrFlow.setBeginTime(entry.getBeginTime());
                        zrFlow.setEndTime(entry.getEndTime());
                        zrFlow.setSupplierId(transferSup);
                        zrFlow.setFactoryId(resolveFactoryId(inInventory));
                        zrFlow.setMainBarcode(inInventory.getMainBarcode());
                        zrFlow.setSubBarcode(inInventory.getSubBarcode());
                        zrFlow.setLx("ZR");
                        zrFlow.setBatchId(inInventory.getBatchId());
                        zrFlow.setOriginBusinessType("调拨转入");
                        zrFlow.setKcNo(inInventory.getId());
                        zrFlow.setFlowTime(new Date());
                        zrFlow.setDelFlag(0);
                        zrFlow.setCreateTime(new Date());
                        zrFlow.setCreateBy(SecurityUtils.getUserIdStr());
            zrFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                        if (StringUtils.isEmpty(zrFlow.getTenantId())) zrFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                        InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(zrFlow, stkIoBill, entry, inWarehouseId, transferSup, null, fdMaterialMapper, materialCache);
                        hcCkFlowMapper.insertHcCkFlow(zrFlow);
                    } else {
                        String updateByZr = SecurityUtils.getUserIdStr();
                        int incZr = stkInventoryMapper.increaseStkInventoryQty(inInventory.getId(), qty, updateByZr);
                        if (incZr == 0) {
                            throw new ServiceException(String.format(
                                    "调拨转入回写仓库库存失败，批次：%s，库存id=%s", batchNo, inInventory.getId()));
                        }
                        BigDecimal inQty = inInventory.getQty() == null ? qty : inInventory.getQty().add(qty);
                        inInventory.setQty(inQty);
                        BigDecimal inUp = inInventory.getUnitPrice();
                        inInventory.setAmt(inUp != null && inQty != null ? inQty.multiply(inUp) : BigDecimal.ZERO);

                        HcCkFlow zrFlow = new HcCkFlow();
                        zrFlow.setBillId(stkIoBill.getId());
                        zrFlow.setEntryId(entry.getId());
                        zrFlow.setWarehouseId(inWarehouseId);
                        zrFlow.setMaterialId(entry.getMaterialId());
                        zrFlow.setBatchNo(entry.getBatchNo());
                        zrFlow.setBatchNumber(entry.getBatchNumber());
                        zrFlow.setQty(entry.getQty());
                        zrFlow.setUnitPrice(inInventory.getUnitPrice());
                        BigDecimal zrAmt = inInventory.getUnitPrice() != null
                                ? entry.getQty().multiply(inInventory.getUnitPrice())
                                : BigDecimal.ZERO;
                        zrFlow.setAmt(zrAmt);
                        zrFlow.setBeginTime(entry.getBeginTime());
                        zrFlow.setEndTime(entry.getEndTime());
                        zrFlow.setSupplierId(inInventory.getSupplierId());
                        zrFlow.setFactoryId(resolveFactoryId(inInventory));
                        zrFlow.setMainBarcode(inInventory.getMainBarcode());
                        zrFlow.setSubBarcode(inInventory.getSubBarcode());
                        zrFlow.setLx("ZR");
                        zrFlow.setBatchId(inInventory.getBatchId());
                        zrFlow.setOriginBusinessType("调拨转入");
                        zrFlow.setKcNo(inInventory.getId());
                        zrFlow.setFlowTime(new Date());
                        zrFlow.setDelFlag(0);
                        zrFlow.setCreateTime(new Date());
                        zrFlow.setCreateBy(SecurityUtils.getUserIdStr());
            zrFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                        if (StringUtils.isEmpty(zrFlow.getTenantId())) zrFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                        InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(zrFlow, stkIoBill, entry, inWarehouseId, inInventory.getSupplierId(), null, fdMaterialMapper, materialCache);
                        hcCkFlowMapper.insertHcCkFlow(zrFlow);
                    }
                }
            }
        }
    }

    /**
     * 入库审核时组装批次记录（采购入库）
     */
    private StkBatch buildStkBatchForInbound(StkIoBillEntry entry, StkIoBill stkIoBill, Long supplerId,
        Map<Long, FdMaterial> materialCache, Map<Long, FdSupplier> supplierCache, Map<Long, FdWarehouse> warehouseCache) {
        StkBatch b = new StkBatch();
        b.setBatchNo(entry.getBatchNo());
        b.setMaterialId(entry.getMaterialId());
        b.setBatchNumber(entry.getBatchNumber());
        b.setMainBarcode(entry.getMainBarcode());
        b.setSubBarcode(entry.getSubBarcode());
        b.setBeginTime(entry.getBeginTime());
        b.setEndTime(entry.getEndTime());
        BigDecimal unitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
        b.setUnitPrice(unitPrice);
        b.setBillId(stkIoBill.getId());
        b.setBillNo(stkIoBill.getBillNo());
        b.setEntryId(entry.getId());
        // 批次来源：首次建批次时用于追溯展示。入库/调拨转入分别对应 RK/ZR。
        Integer billType = stkIoBill != null ? stkIoBill.getBillType() : null;
        String originFlowLx = null;
        String originBusinessType = null;
        Long originFromWh = null;
        Long originToWh = null;
        if (billType != null) {
            if (billType == 101) { // 入库
                originFlowLx = "RK";
                originBusinessType = "入库结算";
                originFromWh = stkIoBill.getWarehouseId();
                originToWh = stkIoBill.getWarehouseId();
            } else if (billType == 501) { // 调拨：转入端首次建批次 => ZR
                originFlowLx = "ZR";
                originBusinessType = "调拨转入";
                originFromWh = stkIoBill.getWarehouseId();     // 转出仓库
                originToWh = stkIoBill.getDepartmentId();     // 调入仓库（代码中department_id存调入仓库id）
            }
        }
        b.setBatchSource(originFlowLx);
        b.setOriginBillType(billType);
        b.setOriginFlowLx(originFlowLx);
        b.setOriginBusinessType(originBusinessType);
        b.setOriginFromWarehouseId(originFromWh);
        b.setOriginToWarehouseId(originToWh);
        Date now = new Date();
        String username = SecurityUtils.getUserIdStr();
        b.setAuditTime(now);
        b.setAuditBy(username);
        b.setCreateTime(now);
        b.setCreateBy(username);
        b.setDelFlag(0);

        if (entry.getMaterialId() != null) {
            FdMaterial m = MaterialSnapshotAssembler.resolve(fdMaterialMapper, entry.getMaterialId(),
                stkIoBill != null ? stkIoBill.getTenantId() : null, materialCache);
            MaterialSnapshotAssembler.applyMaterialDimsToStkBatch(b, m);
        }
        if (supplerId != null) {
            FdSupplier sup = supplierCache != null ? supplierCache.get(supplerId) : null;
            if (sup == null) {
                sup = fdSupplierMapper.selectFdSupplierById(supplerId);
                if (sup != null && supplierCache != null) {
                    supplierCache.put(supplerId, sup);
                }
            }
            MaterialSnapshotAssembler.applySupplierToStkBatch(b, sup);
        }
        if (stkIoBill.getWarehouseId() != null) {
            Long whId = stkIoBill.getWarehouseId();
            FdWarehouse wh = warehouseCache != null ? warehouseCache.get(whId) : null;
            if (wh == null) {
                wh = fdWarehouseMapper.selectFdWarehouseById(String.valueOf(whId));
                if (wh != null && warehouseCache != null) {
                    warehouseCache.put(whId, wh);
                }
            }
            MaterialSnapshotAssembler.applyWarehouseToStkBatch(b, whId, wh);
        }
        b.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
        return b;
    }

    /**
     * 更新科室库存
     * @param inventory 库存明细
     * @param stkIoBill 出入库库存表
     * @param entry 出入库库存明细表
     */
    private void updateDepInventory(StkInventory inventory,StkIoBill stkIoBill,StkIoBillEntry entry){

        String batchNo = entry.getBatchNo();
        Long warehouseId = entry.getWarehouseId() != null ? entry.getWarehouseId() : inventory.getWarehouseId();
        StkDepInventory stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryOne(batchNo, warehouseId);

        if(stkDepInventory == null){
            //更新科室库存明细表
            stkDepInventory = new StkDepInventory();
            stkDepInventory.setMaterialId(entry.getMaterialId());
            stkDepInventory.setMaterialNo(entry.getBatchNumber());
            stkDepInventory.setDepartmentId(stkIoBill.getDepartmentId());
            stkDepInventory.setQty(entry.getQty());
            BigDecimal depUnitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
            stkDepInventory.setUnitPrice(depUnitPrice);
            stkDepInventory.setAmt(depUnitPrice != null ? entry.getQty().multiply(depUnitPrice) : BigDecimal.ZERO);
            stkDepInventory.setBatchNo(entry.getBatchNo());
            stkDepInventory.setMaterialNo(inventory.getMaterialNo());
            Date outAuditDate = stkIoBill != null && stkIoBill.getAuditDate() != null
                ? stkIoBill.getAuditDate() : new Date();
            stkDepInventory.setMaterialDate(outAuditDate);
            stkDepInventory.setWarehouseDate(inventory.getWarehouseDate());
            stkDepInventory.setBeginDate(inventory.getBeginTime());
            stkDepInventory.setEndDate(inventory.getEndTime());
            Long depSup = resolveStockFlowSupplierId(stkIoBill, entry, inventory);
            stkDepInventory.setSupplierId(depSup != null ? String.valueOf(depSup) : null);
            stkDepInventory.setBatchNumber(entry.getBatchNumber());
            stkDepInventory.setWarehouseId(warehouseId);
            stkDepInventory.setMainBarcode(inventory.getMainBarcode());
            stkDepInventory.setSubBarcode(inventory.getSubBarcode());
            stkDepInventory.setFactoryId(resolveFactoryId(inventory));
            if (StringUtils.isEmpty(stkDepInventory.getTenantId()) && stkIoBill != null) {
                stkDepInventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
            }
            if (stkIoBill != null && StringUtils.isNotEmpty(stkIoBill.getSettlementType())) {
                stkDepInventory.setSettlementType(stkIoBill.getSettlementType());
            }
            if (inventory.getId() != null) {
                stkDepInventory.setKcNo(inventory.getId());
            }
            stkDepInventoryMapper.insertStkDepInventory(stkDepInventory);
        }else{
            BigDecimal oldQty = stkDepInventory.getQty();
            BigDecimal qty = entry.getQty();

            stkDepInventory.setQty(oldQty.add(qty));//数量
            BigDecimal unitPrice = stkDepInventory.getUnitPrice() != null
                    ? stkDepInventory.getUnitPrice()
                    : (entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice());
            stkDepInventory.setAmt(unitPrice != null ? oldQty.add(qty).multiply(unitPrice) : BigDecimal.ZERO);
            if (stkDepInventory.getKcNo() == null && inventory.getId() != null) {
                stkDepInventory.setKcNo(inventory.getId());
            }
            stkDepInventoryMapper.updateStkDepInventory(stkDepInventory);
        }
    }

    public String getBatchNumber() {
        String str = "PC";
        String createNo = FillRuleUtil.createBatchNo();
        String batchNo = str + createNo;
        return batchNo;
    }

    /** 结算明细：把查询返回的来源行 id 落到 source_entry_id，并校验整行结清。 */
    private void prepareSettlementEntry(StkIoBillEntry entry, Long billId, boolean isInsert) {
        if (entry == null) {
            return;
        }
        if (entry.getSourceEntryId() == null && entry.getId() != null) {
            StkIoBillEntry maybeSource = stkIoBillMapper.selectStkIoBillEntryById(entry.getId());
            if (maybeSource != null && (isInsert || billId == null || !billId.equals(maybeSource.getParenId()))) {
                entry.setSourceEntryId(entry.getId());
                if (entry.getSourceBillId() == null) {
                    entry.setSourceBillId(maybeSource.getParenId());
                }
                entry.setId(null);
            }
        }
        if (entry.getSourceEntryId() != null && entry.getId() != null
            && entry.getSourceEntryId().equals(entry.getId())) {
            entry.setId(null);
        }
        if (!isInsert && entry.getId() != null && billId != null) {
            StkIoBillEntry existing = stkIoBillMapper.selectStkIoBillEntryById(entry.getId());
            if (existing == null || !billId.equals(existing.getParenId())) {
                if (entry.getSourceEntryId() == null) {
                    entry.setSourceEntryId(entry.getId());
                    if (existing != null && entry.getSourceBillId() == null) {
                        entry.setSourceBillId(existing.getParenId());
                    }
                }
                entry.setId(null);
            } else if (entry.getSourceEntryId() == null && existing.getSourceEntryId() != null) {
                entry.setSourceEntryId(existing.getSourceEntryId());
                if (entry.getSourceBillId() == null) {
                    entry.setSourceBillId(existing.getSourceBillId());
                }
            }
        }
        if (entry.getSourceEntryId() == null) {
            throw new ServiceException("结算明细缺少来源明细，请从待结算明细中选择后再保存");
        }
        StkIoBillEntry source = stkIoBillMapper.selectStkIoBillEntryById(entry.getSourceEntryId());
        if (source == null) {
            throw new ServiceException("来源明细不存在或已删除，请重新选择");
        }
        StkIoBill sourceBill = stkIoBillMapper.selectStkIoBillById(source.getParenId());
        if (sourceBill == null || sourceBill.getBillStatus() == null || sourceBill.getBillStatus() != 2
            || sourceBill.getBillType() == null
            || (sourceBill.getBillType() != 101 && sourceBill.getBillType() != 201)) {
            throw new ServiceException("只能结算已审核的入库或出库明细");
        }
        if (entry.getSourceBillId() == null) {
            entry.setSourceBillId(source.getParenId());
        }
        if (StringUtils.isEmpty(entry.getBatchNo())) {
            entry.setBatchNo(source.getBatchNo());
        }
        if (entry.getWarehouseId() == null) {
            entry.setWarehouseId(source.getWarehouseId());
        }
        if (entry.getMaterialId() == null) {
            entry.setMaterialId(source.getMaterialId());
        }
        if (entry.getQty() == null) {
            entry.setQty(source.getQty());
        }
        if (source.getQty() == null || entry.getQty().compareTo(source.getQty()) != 0) {
            throw new ServiceException("结算须整行一次结清，数量必须等于来源明细数量");
        }
    }

    /** 保存结算单后占用来源明细；占用失败则整单回滚。 */
    private void occupySettlementSources(StkIoBill bill) {
        if (bill == null || bill.getId() == null) {
            throw new ServiceException("结算单主键为空，无法占用来源明细");
        }
        List<StkIoBillEntry> entries = bill.getStkIoBillEntryList();
        if (entries == null || entries.isEmpty()) {
            entries = stkIoBillMapper.selectActiveStkIoBillEntriesByParenId(bill.getId());
        }
        if (entries == null || entries.isEmpty()) {
            throw new ServiceException("结算单没有明细，无法占用");
        }
        Set<Long> seen = new HashSet<Long>();
        for (StkIoBillEntry entry : entries) {
            if (entry == null || (entry.getDelFlag() != null && entry.getDelFlag() == 1)) {
                continue;
            }
            Long sourceEntryId = entry.getSourceEntryId();
            if (sourceEntryId == null) {
                throw new ServiceException("结算明细缺少来源明细，请重新选择后再保存");
            }
            if (!seen.add(sourceEntryId)) {
                throw new ServiceException("同一来源明细不能重复加入结算单");
            }
            StkIoBillEntry source = stkIoBillMapper.selectStkIoBillEntryById(sourceEntryId);
            if (source == null) {
                throw new ServiceException("来源明细不存在或已删除，请重新选择");
            }
            if (entry.getQty() == null || source.getQty() == null || entry.getQty().compareTo(source.getQty()) != 0) {
                throw new ServiceException("结算须整行一次结清，数量必须等于来源明细数量");
            }
            int occupied = stkIoBillMapper.occupySettlementSource(sourceEntryId, bill.getId(), bill.getBillNo());
            if (occupied != 1) {
                throw new ServiceException("来源明细已被占用或尚未审核，不能重复结算");
            }
        }
    }

    /**
     * 结算单审核：CAS 改状态，来源明细改为已结算。不过账、不写仓库流水。
     */
    @Override
    @Transactional
    public int auditSettlementBill(String id, String auditBy) {
        if (StringUtils.isEmpty(id)) {
            throw new ServiceException("结算单主键不能为空");
        }
        StkIoBill bill = stkIoBillMapper.selectStkIoBillById(Long.parseLong(id));
        if (bill == null) {
            throw new ServiceException("结算单不存在");
        }
        SecurityUtils.ensureTenantAccess(bill.getTenantId());
        if (bill.getBillType() == null || bill.getBillType() != 901) {
            throw new ServiceException("该单据不是结算单，不能走结算审核");
        }
        if (bill.getBillStatus() != null && bill.getBillStatus() == 2) {
            throw new ServiceException("该结算单已审核，不能重复审核");
        }
        List<StkIoBillEntry> entries = bill.getStkIoBillEntryList();
        MasterDetailValidateUtil.assertHasActiveEntryForAudit(
            entries,
            e -> e != null && MasterDetailValidateUtil.isNotDeletedFlag(e.getDelFlag()),
            "结算单");
        String auditByName = SecurityUtils.getUsernameSafe();
        int cas = stkIoBillMapper.casAuditSettlementBill(bill.getId(), auditBy, auditByName);
        if (cas != 1) {
            throw new ServiceException("结算单审核失败，请刷新后重试（可能已审核或状态已变化）");
        }
        int marked = stkIoBillMapper.markSettlementOccupiedAsSettled(bill.getId());
        if (marked <= 0) {
            throw new ServiceException("结算审核失败：来源明细占用状态异常，请重新保存结算单后再审核");
        }
        return cas;
    }

    /**
     * 新增出入库明细信息
     *
     * @param stkIoBill 出入库对象
     */
    public void insertStkIoBillEntry(StkIoBill stkIoBill)
    {
        normalizeInboundSupplierFields(stkIoBill);
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            String tenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList)
            {
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                boolean settlementBill = stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901;
                if (settlementBill) {
                    prepareSettlementEntry(stkIoBillEntry, id, true);
                    if (StringUtils.isEmpty(stkIoBillEntry.getBatchNo())) {
                        throw new ServiceException("结算明细缺少批次号，请重新选择来源明细");
                    }
                } else {
                    stkIoBillEntry.setBatchNo(getBatchNumber());
                }
                stkIoBillEntry.setDelFlag(0);
                // 将表头仓库ID反写到明细，保证退库按仓库锁定
                if (!settlementBill || stkIoBillEntry.getWarehouseId() == null) {
                    stkIoBillEntry.setWarehouseId(stkIoBill.getWarehouseId());
                }
                // tenant_id 在 mapper 批量写入时直接依赖 item.tenantId，必须严格兜底并确保不为空
                stkIoBillEntry.setTenantId(tenantId);
                fillEntryMaterialSnapshot(stkIoBillEntry, tenantId);
                if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 101) {
                    applyStkIoBillEntryRefSnapshots(stkIoBill, stkIoBillEntry, 101);
                }
                list.add(stkIoBillEntry);
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
    }

    /**
     * 更新出入库明细信息
     *
     * @param stkIoBill 出入库对象
     */
    public void updateStkIoBillEntry(StkIoBill stkIoBill)
    {
        normalizeInboundSupplierFields(stkIoBill);
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            String tenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList)
            {
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                if (stkIoBillEntry.getDelFlag() == null) {
                    stkIoBillEntry.setDelFlag(0);
                }
                if(StringUtils.isEmpty(stkIoBillEntry.getBatchNo())){
                    stkIoBillEntry.setBatchNo(getBatchNumber());
                }
                // 将表头仓库ID反写到明细，保证退库按仓库锁定
                stkIoBillEntry.setWarehouseId(stkIoBill.getWarehouseId());
                // tenant_id 在 mapper 批量写入时直接依赖 item.tenantId，必须严格兜底并确保不为空
                stkIoBillEntry.setTenantId(tenantId);
                fillEntryMaterialSnapshot(stkIoBillEntry, tenantId);
                if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 101) {
                    applyStkIoBillEntryRefSnapshots(stkIoBill, stkIoBillEntry, 101);
                }
                list.add(stkIoBillEntry);
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
    }

    private void syncStkIoBillEntry(StkIoBill stkIoBill) {
        normalizeInboundSupplierFields(stkIoBill);
        List<StkIoBillEntry> incoming = stkIoBill.getStkIoBillEntryList();
        if (incoming == null || incoming.isEmpty()) {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        List<StkIoBillEntry> prepared = new ArrayList<>();
        for (StkIoBillEntry e : incoming) {
            if (e == null) {
                continue;
            }
            e.setParenId(stkIoBill.getId());
            e.setBillNo(stkIoBill.getBillNo());
            if (e.getDelFlag() == null) {
                e.setDelFlag(0);
            }
            boolean settlementBill = stkIoBill.getBillType() != null && stkIoBill.getBillType() == 901;
            if (settlementBill) {
                prepareSettlementEntry(e, stkIoBill.getId(), false);
            }
            if (StringUtils.isEmpty(e.getBatchNo())) {
                e.setBatchNo(getBatchNumber());
            }
            if (!settlementBill || e.getWarehouseId() == null) {
                e.setWarehouseId(stkIoBill.getWarehouseId());
            }
            e.setTenantId(tenantId);
            fillEntryMaterialSnapshot(e, tenantId);
            if (stkIoBill.getBillType() != null && stkIoBill.getBillType() == 101) {
                applyStkIoBillEntryRefSnapshots(stkIoBill, e, 101);
            }
            prepared.add(e);
        }
        applyIncrementalSync(stkIoBill.getId(), prepared, stkIoBill.getBillType(), tenantId);
    }

    private int syncOutStkIoBillEntry(StkIoBill stkIoBill) {
        List<StkIoBillEntry> incoming = stkIoBill.getStkIoBillEntryList();
        if (incoming == null || incoming.isEmpty()) {
            return 0;
        }
        int outBt = stkIoBill.getBillType() == null ? 0 : stkIoBill.getBillType();
        if (outBt == 201 || outBt == 301) {
            assertWarehouseStockEntriesMatchBillHeader(stkIoBill, outBt == 301);
        }
        String tenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        List<StkIoBillEntry> prepared = new ArrayList<>();
        Set<String> dedupKeys = new HashSet<>();
        int filteredCount = 0;
        for (int idx = 0; idx < incoming.size(); idx++) {
            StkIoBillEntry e = incoming.get(idx);
            if (e == null) {
                continue;
            }
            if (e.getStkInventoryId() == null && e.getDepInventoryId() == null && e.getKcNo() != null) {
                e.setStkInventoryId(e.getKcNo());
                e.setKcNo(null);
            }
            Long validateWhId = stkIoBill.getWarehouseId();
            if (outBt == 301) {
                StkInventory inv301 = resolveStkInventoryForOutboundLine(stkIoBill, e);
                if (inv301 == null) {
                    throw new ServiceException("退货明细无法解析仓库库存，请检查批次或库存关联");
                }
                e.setWarehouseId(inv301.getWarehouseId());
                if (inv301.getSupplierId() != null) {
                    e.setSupplerId(String.valueOf(inv301.getSupplierId()));
                }
                validateWhId = inv301.getWarehouseId();
            } else {
                e.setWarehouseId(stkIoBill.getWarehouseId());
            }
            String dedupKey = buildOutboundEntryDedupKey(e);
            if (StringUtils.isNotEmpty(dedupKey) && dedupKeys.contains(dedupKey)) {
                filteredCount++;
                continue;
            }
            validateInventory(e, validateWhId, incoming, idx + 1);
            e.setParenId(stkIoBill.getId());
            e.setBillNo(stkIoBill.getBillNo());
            e.setDelFlag(0);
            if (outBt != 301) {
                fillOutboundEntrySupplerIdFromWarehouse(stkIoBill, e);
            }
            e.setTenantId(tenantId);
            fillEntryMaterialSnapshot(e, tenantId);
            applyStkIoBillEntryRefSnapshots(stkIoBill, e, outBt);
            prepared.add(e);
            if (StringUtils.isNotEmpty(dedupKey)) {
                dedupKeys.add(dedupKey);
            }
        }
        applyIncrementalSync(stkIoBill.getId(), prepared, stkIoBill.getBillType(), tenantId);
        return filteredCount;
    }

    /** 与 assertWarehouseStockEntriesMatchBillHeader 一致的仓库库存解析 */
    private StkInventory resolveStkInventoryForOutboundLine(StkIoBill bill, StkIoBillEntry e) {
        if (e == null) {
            return null;
        }
        Long headerWh = bill != null ? bill.getWarehouseId() : null;
        StkInventory inv = null;
        Long whKey = e.resolveStkInventoryKeyForWarehouseOps();
        if (whKey != null) {
            inv = stkInventoryMapper.selectStkInventoryRowById(whKey);
        } else if (StringUtils.isNotEmpty(e.getBatchNo()) && headerWh != null) {
            inv = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(e.getBatchNo().trim(), headerWh);
        }
        if (inv == null && StringUtils.isNotEmpty(e.getBatchNo())) {
            inv = stkInventoryMapper.selectStkInventoryOne(e.getBatchNo().trim());
        }
        return inv;
    }

    private void syncTKStkIoBillEntry(StkIoBill stkIoBill) {
        List<StkIoBillEntry> incoming = stkIoBill.getStkIoBillEntryList();
        if (incoming == null || incoming.isEmpty()) {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        Long[] tkCons = resolveTk401WarehouseDepartmentConsensus(stkIoBill);
        validateTKStkIoBillEntries(tkCons[0], tkCons[1], incoming);
        List<StkIoBillEntry> prepared = new ArrayList<>();
        for (StkIoBillEntry e : incoming) {
            if (e == null) {
                continue;
            }
            if (e.getDepInventoryId() == null && e.getStkInventoryId() == null && e.getKcNo() != null) {
                e.setDepInventoryId(e.getKcNo());
                e.setKcNo(null);
            }
            e.setWarehouseId(tkCons[0]);
            e.setParenId(stkIoBill.getId());
            e.setBillNo(stkIoBill.getBillNo());
            e.setDelFlag(0);
            fillTk401EntryFromDepInventory(stkIoBill, e);
            e.setTenantId(tenantId);
            fillEntryMaterialSnapshot(e, tenantId);
            applyStkIoBillEntryRefSnapshots(stkIoBill, e, 401);
            prepared.add(e);
        }
        applyIncrementalSync(stkIoBill.getId(), prepared, stkIoBill.getBillType(), tenantId);
    }

    private void applyIncrementalSync(Long parenId, List<StkIoBillEntry> preparedEntries, Integer billType, String tenantId) {
        if (parenId == null) {
            throw new ServiceException("单据主键为空，无法同步明细");
        }
        Object lock = STK_IO_ENTRY_SYNC_LOCKS.computeIfAbsent(parenId, id -> new Object());
        synchronized (lock) {
            applyIncrementalSyncLocked(parenId, preparedEntries, billType, tenantId);
        }
    }

    private void applyIncrementalSyncLocked(Long parenId, List<StkIoBillEntry> preparedEntries, Integer billType, String tenantId) {
        List<Long> existingIds = stkIoBillMapper.selectActiveStkIoBillEntryIdsByParenId(parenId);
        Map<Long, StkIoBillEntry> oldEntryMap = stkIoBillMapper.selectActiveStkIoBillEntriesByParenId(parenId)
            .stream().collect(Collectors.toMap(StkIoBillEntry::getId, e -> e, (a, b) -> a));
        Map<Long, StkIoBillEntry> incomingById = new HashMap<>();
        List<StkIoBillEntry> newEntries = new ArrayList<>();
        for (StkIoBillEntry e : preparedEntries) {
            if (e.getId() != null) {
                incomingById.put(e.getId(), e);
            } else {
                newEntries.add(e);
            }
        }
        String operator = SecurityUtils.getUserIdStr();
        Date now = new Date();
        if (existingIds != null) {
            for (Long existingId : existingIds) {
                StkIoBillEntry incoming = incomingById.get(existingId);
                if (incoming != null) {
                    StkIoBillEntry old = oldEntryMap.get(existingId);
                    if (old != null && old.getStkInventoryId() != null && isStkIoBillEntryChanged(old, incoming)) {
                        throw new ServiceException(String.format(
                            "明细已生成仓库库存（批次：%s），不能修改；若数量有误请走退货流程",
                            StringUtils.isNotEmpty(old.getBatchNo()) ? old.getBatchNo() : existingId));
                    }
                    incoming.setUpdateBy(operator);
                    incoming.setUpdateTime(now);
                    incoming.setDeleteBy(null);
                    incoming.setDeleteTime(null);
                    incoming.setDelFlag(0);
                    stkIoBillMapper.updateStkIoBillEntryById(incoming);
                    if (old != null && isStkIoBillEntryChanged(old, incoming)) {
                        saveEntryChangeLog(resolveStkBillTypeForChangeLog(billType), parenId, "STK_IO_BILL_ENTRY", existingId,
                            "UPDATE", old, incoming, operator, tenantId);
                    }
                } else {
                    StkIoBillEntry old = oldEntryMap.get(existingId);
                    if (old != null && old.getStkInventoryId() != null) {
                        throw new ServiceException(String.format(
                            "明细已生成仓库库存（批次：%s），不能删除行；若数量有误请走退货流程",
                            StringUtils.isNotEmpty(old.getBatchNo()) ? old.getBatchNo() : existingId));
                    }
                    StkIoBillEntry deleted = new StkIoBillEntry();
                    deleted.setId(existingId);
                    deleted.setDelFlag(1);
                    deleted.setDeleteBy(operator);
                    deleted.setDeleteTime(now);
                    deleted.setUpdateBy(operator);
                    deleted.setUpdateTime(now);
                    stkIoBillMapper.updateStkIoBillEntryById(deleted);
                    saveEntryChangeLog(resolveStkBillTypeForChangeLog(billType), parenId, "STK_IO_BILL_ENTRY", existingId,
                        "DELETE", oldEntryMap.get(existingId), null, operator, tenantId);
                }
            }
        }
        if (!newEntries.isEmpty()) {
            stkIoBillMapper.batchStkIoBillEntry(newEntries);
            for (StkIoBillEntry inserted : newEntries) {
                saveEntryChangeLog(resolveStkBillTypeForChangeLog(billType), parenId, "STK_IO_BILL_ENTRY", null,
                    "INSERT", null, inserted, operator, tenantId);
            }
        }
    }

    private String resolveStkBillTypeForChangeLog(Integer billType) {
        if (billType == null) {
            return "STK_IO_BILL";
        }
        return "STK_IO_BILL_" + billType;
    }

    private void saveEntryChangeLog(String billType, Long billId, String entryType, Long entryId, String actionType,
                                    Object before, Object after, String operator, String tenantId) {
        GzBillEntryChangeLog rec = new GzBillEntryChangeLog();
        rec.setId(UUID7.generateUUID7());
        rec.setBillType(billType);
        rec.setBillId(billId);
        rec.setEntryType(entryType);
        rec.setEntryId(entryId);
        rec.setActionType(actionType);
        rec.setBeforeJson(before == null ? null : JSON.toJSONString(before));
        rec.setAfterJson(after == null ? null : JSON.toJSONString(after));
        rec.setOperator(operator);
        rec.setOperatorName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        rec.setChangeTime(DateUtils.getNowDate());
        rec.setTenantId(StringUtils.isNotEmpty(tenantId) ? tenantId : SecurityUtils.requiredScopedTenantIdForSql());
        stkBillEntryChangeLogMapper.insert(rec);
    }

    private boolean isStkIoBillEntryChanged(StkIoBillEntry oldRow, StkIoBillEntry newRow) {
        if (oldRow == null || newRow == null) {
            return false;
        }
        return !Objects.equals(oldRow.getMaterialId(), newRow.getMaterialId())
            || !Objects.equals(oldRow.getQty(), newRow.getQty())
            || !Objects.equals(oldRow.getPrice(), newRow.getPrice())
            || !Objects.equals(oldRow.getAmt(), newRow.getAmt())
            || !Objects.equals(oldRow.getBatchNo(), newRow.getBatchNo())
            || !Objects.equals(oldRow.getBatchNumber(), newRow.getBatchNumber())
            || !Objects.equals(oldRow.getBeginTime(), newRow.getBeginTime())
            || !Objects.equals(oldRow.getEndTime(), newRow.getEndTime())
            || !Objects.equals(oldRow.getMainBarcode(), newRow.getMainBarcode())
            || !Objects.equals(oldRow.getSubBarcode(), newRow.getSubBarcode())
            || !Objects.equals(oldRow.getSupplerId(), newRow.getSupplerId())
            || !Objects.equals(oldRow.getWarehouseId(), newRow.getWarehouseId())
            || !Objects.equals(oldRow.getBillNo(), newRow.getBillNo())
            || !Objects.equals(oldRow.getRemark(), newRow.getRemark())
            || !Objects.equals(oldRow.getDeliveryLineSign(), newRow.getDeliveryLineSign())
            || !Objects.equals(oldRow.getDeliveryLineQtyCap(), newRow.getDeliveryLineQtyCap())
            || !Objects.equals(oldRow.getWarehouseIdStr(), newRow.getWarehouseIdStr())
            || !Objects.equals(oldRow.getSupplierIdStr(), newRow.getSupplierIdStr())
            || !Objects.equals(oldRow.getDepartmentIdStr(), newRow.getDepartmentIdStr());
    }

    /**
     * 新增出库
     *
     * @param stkIoBill 出库
     * @return 结果
     */
    @Transactional
    @Override
    public int insertOutStkIoBill(StkIoBill stkIoBill)
    {
        if (StringUtils.isEmpty(stkIoBill.getTenantId())) {
            stkIoBill.setTenantId(SecurityUtils.requiredScopedTenantIdForSql());
        }
        assertOutBillEntriesQtyPositive(stkIoBill.getStkIoBillEntryList());
        syncBillHeaderSupplerFromUniformEntries(stkIoBill);
        syncBillTotalAmountFromEntries(stkIoBill);
        assertReferencedQtyWithinLimits(stkIoBill, null);
        if (stkIoBill.getBillType() == null) {
            stkIoBill.setBillType(201);
        }
        assertDepartmentEnabledForOutbound(stkIoBill.getDepartmentId());
        stkIoBill.setBillNo(getBillNumber("CK"));
        // 如果制单日期为空，自动设置为当前日期
        if (stkIoBill.getBillDate() == null) {
            stkIoBill.setBillDate(DateUtils.getNowDate());
        }
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        int filteredCount = insertOutStkIoBillEntry(stkIoBill);
        stkIoBill.setDedupFilteredCount(filteredCount);
        if (stkIoBill.getDocRefList() != null && !stkIoBill.getDocRefList().isEmpty()) {
            StkIoBill reloaded = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (reloaded != null) {
                hcDocBillRefService.saveRefsAfterStkBillInsert(stkIoBill, reloaded);
            }
        }
        if (StringUtils.isNotEmpty(stkIoBill.getWhWarehouseApplyId())) {
            whWarehouseApplyService.syncWhApplyCkRefsAfterOutboundSave(stkIoBill.getId());
        }
        if (stkIoBill.getDepPurchaseApplyId() != null) {
            depPurchaseApplyService.syncDepPurApplyCkRefsAfterOutboundSave(stkIoBill.getId());
        }
        return rows;
    }

    private static final Object CK_BILL_NO_LOCK = new Object();

    /** 出库单号：CK + yyyyMMdd + 流水（租户内当日唯一递增） */
    public String getBillNumber(String str) {
        synchronized (CK_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            Long maxSerial = stkIoBillMapper.selectOutMaxCkSerial(date);
            return FillRuleUtil.buildBillNo(str, date, maxSerial);
        }
    }

    @Transactional
    @Override
    public int updateOutStkIoBill(StkIoBill stkIoBill) {
        if (stkIoBill.getId() != null) {
            StkIoBill existing = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (existing != null) {
                assertBillMutableForEdit(existing, "修改");
                if (stkIoBill.getBillType() == null) {
                    stkIoBill.setBillType(existing.getBillType());
                }
            }
        }
        // 客户端不得回写审核态：审核成功后未刷新的「保存」若仍带 billStatus=1，会把已审打回待审（WH-X-003 竞态）
        clearClientAuditFieldsForEdit(stkIoBill);
        List<StkIoBillEntry> entryList = stkIoBill.getStkIoBillEntryList();
        if (entryList != null && !entryList.isEmpty()) {
            assertOutBillEntriesQtyPositive(entryList);
        }
        Integer bt = stkIoBill.getBillType();
        if (bt != null && (bt == 201 || bt == 301)) {
            assertWarehouseStockEntriesMatchBillHeader(stkIoBill, bt == 301);
        }
        if (bt == null || bt == 201) {
            assertDepartmentEnabledForOutbound(stkIoBill.getDepartmentId());
        }
        syncBillHeaderSupplerFromUniformEntries(stkIoBill);
        assertReferencedQtyWithinLimits(stkIoBill, stkIoBill.getId());
        // 如果退货日期为空，自动设置为当前日期
        if (stkIoBill.getBillDate() == null) {
            stkIoBill.setBillDate(DateUtils.getNowDate());
        }
        stkIoBill.setUpdateTime(DateUtils.getNowDate());
        // 写库前再读一次：堵住「先通过 assert、并发审核已落库」窗口
        if (stkIoBill.getId() != null) {
            StkIoBill latest = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            assertBillMutableForEdit(latest, "修改");
        }
        int filteredCount = syncOutStkIoBillEntry(stkIoBill);
        stkIoBill.setDedupFilteredCount(filteredCount);
        int u = stkIoBillMapper.updateStkIoBill(stkIoBill);
        if (stkIoBill.getDocRefList() != null && !stkIoBill.getDocRefList().isEmpty()) {
            StkIoBill reloaded = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (reloaded != null) {
                hcDocBillRefService.saveRefsAfterStkBillInsert(stkIoBill, reloaded);
            }
        }
        if (bt != null && bt == 201) {
            whWarehouseApplyService.syncWhApplyCkRefsAfterOutboundSave(stkIoBill.getId());
            StkIoBill reloadedForDep = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (reloadedForDep != null && reloadedForDep.getDepPurchaseApplyId() != null) {
                depPurchaseApplyService.syncDepPurApplyCkRefsAfterOutboundSave(stkIoBill.getId());
            }
        }
        return u;
    }

    @Transactional
    @Override
    public int insertTkStkIoBill(StkIoBill stkIoBill) {
        if (StringUtils.isEmpty(stkIoBill.getTenantId())) {
            stkIoBill.setTenantId(SecurityUtils.requiredScopedTenantIdForSql());
        }
        syncBillHeaderSupplerFromUniformEntries(stkIoBill);
        assertReferencedQtyWithinLimits(stkIoBill, null);
        stkIoBill.setBillNo(getTKNumber("TK"));
        // 如果制单日期为空，自动设置为当前日期
        if (stkIoBill.getBillDate() == null) {
            stkIoBill.setBillDate(DateUtils.getNowDate());
        }
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        insertTKStkIoBillEntry(stkIoBill);
        if (stkIoBill.getDocRefList() != null && !stkIoBill.getDocRefList().isEmpty()) {
            StkIoBill reloaded = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (reloaded != null) {
                hcDocBillRefService.saveRefsAfterStkBillInsert(stkIoBill, reloaded);
            }
        }
        return rows;
    }

    private static final Object TK_BILL_NO_LOCK = new Object();
    private static final Object TH_BILL_NO_LOCK = new Object();
    private static final Object JS_BILL_NO_LOCK = new Object();
    private static final Object SETTLEMENT_BILL_NO_LOCK = new Object();

    public String getTKNumber(String str) {
        synchronized (TK_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            Long maxSerial = stkIoBillMapper.selectTkMaxSerial(date);
            return FillRuleUtil.buildBillNo(str, date, maxSerial);
        }
    }

    public String getTHNumber(String str) {
        synchronized (TH_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            Long maxSerial = stkIoBillMapper.selectThMaxSerial(date);
            return FillRuleUtil.buildBillNo(str, date, maxSerial);
        }
    }

    public String getJSNumber(String str) {
        synchronized (JS_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            Long maxSerial = stkIoBillMapper.selectJsMaxSerial(str, date);
            return FillRuleUtil.buildBillNo(str, date, maxSerial);
        }
    }

    /** 按指定日期生成单号（调拨单用制单日期，与前端“今天”一致） */
    public String getJSNumber(String str, String date) {
        synchronized (JS_BILL_NO_LOCK) {
            Long maxSerial = stkIoBillMapper.selectJsMaxSerial(str, date);
            return FillRuleUtil.buildBillNo(str, date, maxSerial);
        }
    }

    @Transactional
    @Override
    public int insertTHStkIoBill(StkIoBill stkIoBill) {
        if (StringUtils.isEmpty(stkIoBill.getTenantId())) {
            stkIoBill.setTenantId(SecurityUtils.requiredScopedTenantIdForSql());
        }
        assertReferencedQtyWithinLimits(stkIoBill, null);
        // 如果退货日期为空，自动设置为当前日期
        if (stkIoBill.getBillDate() == null) {
            stkIoBill.setBillDate(DateUtils.getNowDate());
        }
        stkIoBill.setBillNo(getTHNumber("TH"));
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        int filteredCount = insertOutStkIoBillEntry(stkIoBill);
        stkIoBill.setDedupFilteredCount(filteredCount);
        if (stkIoBill.getDocRefList() != null && !stkIoBill.getDocRefList().isEmpty()) {
            StkIoBill reloaded = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (reloaded != null) {
                hcDocBillRefService.saveRefsAfterStkBillInsert(stkIoBill, reloaded);
            }
        }
        return rows;
    }

    @Transactional
    @Override
    public int updateTKStkIoBill(StkIoBill stkIoBill) {
        if (stkIoBill.getId() != null) {
            StkIoBill existing = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (existing != null) {
                assertBillMutableForEdit(existing, "修改");
            }
        }
        clearClientAuditFieldsForEdit(stkIoBill);
        syncBillHeaderSupplerFromUniformEntries(stkIoBill);
        assertReferencedQtyWithinLimits(stkIoBill, stkIoBill.getId());
        // 如果制单日期为空，自动设置为当前日期
        if (stkIoBill.getBillDate() == null) {
            stkIoBill.setBillDate(DateUtils.getNowDate());
        }
        stkIoBill.setUpdateTime(DateUtils.getNowDate());
        if (stkIoBill.getId() != null) {
            assertBillMutableForEdit(stkIoBillMapper.selectStkIoBillById(stkIoBill.getId()), "修改");
        }
        syncTKStkIoBillEntry(stkIoBill);
        int u = stkIoBillMapper.updateStkIoBill(stkIoBill);
        if (stkIoBill.getDocRefList() != null && !stkIoBill.getDocRefList().isEmpty()) {
            StkIoBill reloaded = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
            if (reloaded != null) {
                hcDocBillRefService.saveRefsAfterStkBillInsert(stkIoBill, reloaded);
            }
        }
        return u;
    }

    @Override
    public List<Map<String, Object>> selectRTHStkIoBillList(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectRTHStkIoBillList(stkIoBill);
    }

    @Override
    public TotalInfo selectRTHStkIoBillListTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectRTHStkIoBillListTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectCTKStkIoBillList(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectCTKStkIoBillList(stkIoBill);
    }
    @Override
    public List<Map<String, Object>> selectOutboundSummaryByDepartment(String yearMonth) {
        return stkIoBillMapper.selectOutboundSummaryByDepartment(resolveBiScreenYearMonth(yearMonth));
    }

    @Override
    public List<Map<String, Object>> selectBiScreenInboundSupplierTop10(String yearMonth) {
        return stkIoBillMapper.selectBiScreenInboundSupplierTop10(resolveBiScreenYearMonth(yearMonth));
    }

    @Override
    public List<Map<String, Object>> selectBiScreenInboundDailyHighLowValue(String yearMonth) {
        return stkIoBillMapper.selectBiScreenInboundDailyHighLowValue(resolveBiScreenYearMonth(yearMonth));
    }

    @Override
    public List<Map<String, Object>> selectBiScreenOutboundMaterialMonthTop(String yearMonth) {
        return stkIoBillMapper.selectBiScreenOutboundMaterialMonthTop(resolveBiScreenYearMonth(yearMonth));
    }

    @Override
    public List<Map<String, Object>> selectBiScreenInboundFinanceCategoryMonth(String yearMonth) {
        return stkIoBillMapper.selectBiScreenInboundFinanceCategoryMonth(resolveBiScreenYearMonth(yearMonth));
    }

    @Override
    public List<Map<String, Object>> selectBiScreenOutboundFinanceCategoryMonth(String yearMonth) {
        return stkIoBillMapper.selectBiScreenOutboundFinanceCategoryMonth(resolveBiScreenYearMonth(yearMonth));
    }

    @Override
    public List<Map<String, Object>> selectBiScreenOutboundWarehouseCategoryMonth(String yearMonth) {
        return stkIoBillMapper.selectBiScreenOutboundWarehouseCategoryMonth(resolveBiScreenYearMonth(yearMonth));
    }

    @Override
    public Map<String, Object> selectBiScreenTodayInboundOutboundBillCount(String yearMonth) {
        String ym = resolveBiScreenYearMonth(yearMonth);
        String currentYm = new java.text.SimpleDateFormat("yyyy-MM").format(new java.util.Date());
        String statDay = ym.equals(currentYm)
            ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date())
            : null;
        return stkIoBillMapper.selectBiScreenTodayInboundOutboundBillCount(ym, statDay);
    }

    @Override
    public List<Map<String, Object>> selectBiScreenYearInboundReturnByMonth(Integer statYear) {
        int year = (statYear != null && statYear >= 2000 && statYear <= 2100)
            ? statYear
            : java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
        return stkIoBillMapper.selectBiScreenYearInboundReturnByMonth(year);
    }

    /** 大屏月份参数：合法 yyyy-MM，否则取当前月 */
    private String resolveBiScreenYearMonth(String yearMonth) {
        if (StringUtils.isNotEmpty(yearMonth) && yearMonth.matches("^\\d{4}-\\d{2}$")) {
            return yearMonth;
        }
        return new java.text.SimpleDateFormat("yyyy-MM").format(new java.util.Date());
    }

    public List<Map<String, Object>> selectRTHStkIoBillSummaryList(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectRTHStkIoBillSummaryList(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectCTKStkIoBillListSummary(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectCTKStkIoBillListSummary(stkIoBill);
    }

    @Override
    public TotalInfo selectCTKStkIoBillListTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectCTKStkIoBillListTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHomeWarehousePurchaseMonthAgg(java.util.Date beginDate, java.util.Date endDate,
        List<Long> warehouseIds)
    {
        if (warehouseIds == null || warehouseIds.isEmpty() || beginDate == null || endDate == null)
        {
            return new java.util.ArrayList<>();
        }
        return stkIoBillMapper.selectHomeWarehousePurchaseMonthAgg(beginDate, endDate, warehouseIds);
    }

    @Override
    public List<Map<String, Object>> selectHomeDepartmentReceiveYearMonthAgg(Date beginDate, Date endDate)
    {
        if (beginDate == null || endDate == null)
        {
            return new java.util.ArrayList<>();
        }
        return stkIoBillMapper.selectHomeDepartmentReceiveYearMonthAgg(beginDate, endDate);
    }

    @Override
    public TotalInfo selectCTKStkIoBillListSummaryTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectCTKStkIoBillListSummaryTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHistoryInventory(String previousDateString) {
        return stkIoBillMapper.selectHistoryInventory(previousDateString);
    }

    /**
     * 查询进销存明细列表
     * @param stkIoBill
     * @return
     */
    @Override
    public List<Map<String, Object>> selectListPurInventory(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectListPurInventory(stkIoBill);
    }

    @Override
    public TotalInfo selectListPurInventoryTotal(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectListPurInventoryTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectPurchaseSummaryBySupplier(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectPurchaseSummaryBySupplier(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectPurchaseInboundByCategory(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectPurchaseInboundByCategory(stkIoBill);
    }

    @Override
    public Map<String, Object> selectPurchaseInboundByCategoryTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectPurchaseInboundByCategoryTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectPurchaseInboundBySupplier(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectPurchaseInboundBySupplier(stkIoBill);
    }

    @Override
    public Map<String, Object> selectPurchaseInboundBySupplierTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectPurchaseInboundBySupplierTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectDeptConsumeByCategory(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectDeptConsumeByCategory(stkIoBill);
    }

    @Override
    public Map<String, Object> selectDeptConsumeByCategoryTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectDeptConsumeByCategoryTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectDeptConsumeSummary(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectDeptConsumeSummary(stkIoBill);
    }

    @Override
    public Map<String, Object> selectDeptConsumeSummaryTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectDeptConsumeSummaryTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHospitalInboundDetail(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectHospitalInboundDetail(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalInboundDetailTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectHospitalInboundDetailTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHospitalInboundByMaterial(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectHospitalInboundByMaterial(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalInboundByMaterialTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectHospitalInboundByMaterialTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHospitalProductPurchaseRank(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectHospitalProductPurchaseRank(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalProductPurchaseRankTotal(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectHospitalProductPurchaseRankTotal(stkIoBill);
    }

    private void fillTenantId(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
    }

    @Override
    public List<Map<String, Object>> selectHospitalOutboundByDept(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundByDept(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalOutboundByDeptTotal(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundByDeptTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHospitalOutboundByFinance(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundByFinance(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalOutboundByFinanceTotal(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundByFinanceTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHospitalOutboundByWarehouseCategory(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundByWarehouseCategory(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalOutboundByWarehouseCategoryTotal(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundByWarehouseCategoryTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHospitalOutboundDetail(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundDetail(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalOutboundDetailTotal(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalOutboundDetailTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHospitalDeptConsumeRank(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalDeptConsumeRank(stkIoBill);
    }

    @Override
    public Map<String, Object> selectHospitalDeptConsumeRankTotal(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectHospitalDeptConsumeRankTotal(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectDeptAnnualConsume(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectDeptAnnualConsume(stkIoBill);
    }

    @Override
    public Map<String, Object> selectDeptAnnualConsumeTotal(StkIoBill stkIoBill) {
        fillTenantId(stkIoBill);
        return stkIoBillMapper.selectDeptAnnualConsumeTotal(stkIoBill);
    }

    @Override
    public List<com.spd.warehouse.domain.StkMaterialUsageRankVo> selectMaterialUsageRank(StkIoBill stkIoBill) {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        List<com.spd.warehouse.domain.StkMaterialUsageRankVo> list = stkIoBillMapper.selectMaterialUsageRank(stkIoBill);
        if (list == null || list.isEmpty()) {
            return list;
        }
        java.math.BigDecimal totalAmt = java.math.BigDecimal.ZERO;
        for (com.spd.warehouse.domain.StkMaterialUsageRankVo row : list) {
            if (row.getAmount() != null) {
                totalAmt = totalAmt.add(row.getAmount());
            }
        }
        if (totalAmt.compareTo(java.math.BigDecimal.ZERO) > 0) {
            for (com.spd.warehouse.domain.StkMaterialUsageRankVo row : list) {
                java.math.BigDecimal amt = row.getAmount() != null ? row.getAmount() : java.math.BigDecimal.ZERO;
                row.setRatioPercent(amt.multiply(new java.math.BigDecimal("100"))
                    .divide(totalAmt, 2, java.math.RoundingMode.HALF_UP));
            }
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> selectMonthInitDataList(String beginDate, String endDate, String toStatDate, String toEndDate, Long warehouseId) {
        return stkIoBillMapper.selectMonthInitDataList(beginDate, endDate, toStatDate, toEndDate, warehouseId);
    }

    @Override
    public List<StkIoBill> getMonthHandleDataList(String beginDate, String endDate) {
        return stkIoBillMapper.getMonthHandleDataList(beginDate,endDate);
    }

    /**
     * 新增退库明细信息
     *
     * @param stkIoBill 出库对象
     */
    public void insertTKStkIoBillEntry(StkIoBill stkIoBill)
    {
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            String tenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
            Long[] tkCons = resolveTk401WarehouseDepartmentConsensus(stkIoBill);
            validateTKStkIoBillEntries(tkCons[0], tkCons[1], stkIoBillEntryList);
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList)
            {
                if (stkIoBillEntry.getDepInventoryId() == null && stkIoBillEntry.getStkInventoryId() == null && stkIoBillEntry.getKcNo() != null) {
                    stkIoBillEntry.setDepInventoryId(stkIoBillEntry.getKcNo());
                    stkIoBillEntry.setKcNo(null);
                }
                stkIoBillEntry.setWarehouseId(tkCons[0]);
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                stkIoBillEntry.setDelFlag(0);
                fillTk401EntryFromDepInventory(stkIoBill, stkIoBillEntry);
                stkIoBillEntry.setTenantId(tenantId);
                fillEntryMaterialSnapshot(stkIoBillEntry, tenantId);
                applyStkIoBillEntryRefSnapshots(stkIoBill, stkIoBillEntry, 401);
                list.add(stkIoBillEntry);
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
    }

    /**
     * 出库(201)：明细关联的仓库库存归属仓库须与表头一致。
     * 退货(301)：各明细指向的仓库库存须归属同一仓库、同一供应商；主表仓库、供应商须与该共识一致（以明细为准）。
     */
    private void assertWarehouseStockEntriesMatchBillHeader(StkIoBill bill, boolean checkSupplier) {
        Long headerWh = bill.getWarehouseId();
        Long headerSup = bill.getSupplerId();
        List<StkIoBillEntry> list = bill.getStkIoBillEntryList();
        if (list == null || list.isEmpty()) {
            return;
        }
        List<String> errors = new ArrayList<>();
        Long consensusWh = null;
        Long consensusSup = null;
        boolean consensusWhSet = false;
        boolean consensusSupSet = false;
        for (int i = 0; i < list.size(); i++) {
            StkIoBillEntry e = list.get(i);
            if (e == null) {
                continue;
            }
            int row = i + 1;
            StkInventory inv = resolveStkInventoryForOutboundLine(bill, e);
            if (inv == null) {
                Long whKey = e.resolveStkInventoryKeyForWarehouseOps();
                if (whKey != null) {
                    errors.add("第" + row + "行：仓库库存明细不存在(stk_inventory_id/kc_no=" + whKey + ")");
                } else {
                    errors.add("第" + row + "行：缺少库存关联(stk_inventory_id/批次)，无法校验仓库库存归属");
                }
                continue;
            }
            if (!checkSupplier) {
                if (headerWh != null && !headerWh.equals(inv.getWarehouseId())) {
                    errors.add("第" + row + "行：仓库库存归属仓库与单据仓库不一致");
                }
            } else {
                Long iw = inv.getWarehouseId();
                Long isup = inv.getSupplierId();
                if (iw == null) {
                    errors.add("第" + row + "行：仓库库存归属仓库为空，无法校验退货明细");
                    continue;
                }
                if (!consensusWhSet) {
                    consensusWh = iw;
                    consensusWhSet = true;
                } else if (!consensusWh.equals(iw)) {
                    errors.add("第" + row + "行：退货明细关联的仓库库存归属仓库不一致（须全部相同）");
                }
                if (!consensusSupSet) {
                    consensusSup = isup;
                    consensusSupSet = true;
                } else if (!Objects.equals(consensusSup, isup)) {
                    errors.add("第" + row + "行：退货明细关联的仓库库存供应商不一致（须全部相同）");
                }
            }
        }
        if (checkSupplier) {
            if (consensusWhSet && headerWh != null && consensusWh != null && !headerWh.equals(consensusWh)) {
                errors.add("退货主表仓库与明细仓库库存归属仓库不一致，禁止保存或审核");
            }
            if (consensusSupSet && headerSup != null && !headerSup.equals(consensusSup)) {
                errors.add("退货主表供应商与明细仓库库存供应商不一致，禁止保存或审核");
            }
        }
        if (!errors.isEmpty()) {
            throw new ServiceException(String.join("；", errors));
        }
    }

    /**
     * 退库(401)：以明细科室库存行为准，各明细须指向同一仓库、同一科室；主表仓库、科室须与该共识一致。
     */
    private void assertTkDepInventoryEntriesMatchBillHeader(StkIoBill bill) {
        resolveTk401WarehouseDepartmentConsensus(bill);
    }

    /**
     * @return [consensusWarehouseId, consensusDepartmentId]，无明细或空列表时返回 null
     */
    private Long[] resolveTk401WarehouseDepartmentConsensus(StkIoBill bill) {
        if (bill == null) {
            return null;
        }
        List<StkIoBillEntry> list = bill.getStkIoBillEntryList();
        if (list == null || list.isEmpty()) {
            return null;
        }
        List<String> errors = new ArrayList<>();
        Long consensusWh = null;
        Long consensusDept = null;
        for (int i = 0; i < list.size(); i++) {
            StkIoBillEntry e = list.get(i);
            if (e == null) {
                continue;
            }
            int row = i + 1;
            Long depKeyTk = e.resolveDepInventoryKeyForDepOps();
            if (depKeyTk != null) {
                StkDepInventory di = stkDepInventoryMapper.selectStkDepInventoryById(depKeyTk);
                if (di == null) {
                    errors.add("第" + row + "行：科室库存明细不存在(dep_inventory_id/kc_no=" + depKeyTk + ")");
                    continue;
                }
                Long w = di.getWarehouseId();
                Long d = di.getDepartmentId();
                if (w == null) {
                    errors.add("第" + row + "行：科室库存归属仓库为空");
                    continue;
                }
                if (consensusWh == null) {
                    consensusWh = w;
                } else if (!consensusWh.equals(w)) {
                    errors.add("退库明细科室库存归属仓库不一致（须全部相同）");
                }
                if (consensusDept == null) {
                    consensusDept = d;
                } else if (!java.util.Objects.equals(consensusDept, d)) {
                    errors.add("退库明细科室库存归属科室不一致（须全部相同）");
                }
            }
        }
        if (consensusWh == null) {
            for (int i = 0; i < list.size(); i++) {
                StkIoBillEntry e = list.get(i);
                if (e == null || e.resolveDepInventoryKeyForDepOps() != null) {
                    continue;
                }
                int row = i + 1;
                if (StringUtils.isEmpty(e.getBatchNo())) {
                    errors.add("第" + row + "行：退库须指定科室库存或批次号");
                    continue;
                }
                if (bill.getWarehouseId() == null || bill.getDepartmentId() == null) {
                    errors.add("第" + row + "行：无科室库存ID时，主表仓库与科室不能为空");
                    continue;
                }
                StkDepInventory probe = new StkDepInventory();
                probe.setBatchNo(e.getBatchNo().trim());
                probe.setWarehouseId(bill.getWarehouseId());
                probe.setDepartmentId(bill.getDepartmentId());
                List<StkDepInventory> matches = stkDepInventoryMapper.selectStkDepInventoryList(probe);
                if (matches == null || matches.isEmpty()) {
                    errors.add("第" + row + "行：批次「" + e.getBatchNo() + "」在单据仓库、科室下无对应科室库存");
                }
            }
            if (!errors.isEmpty()) {
                throw new ServiceException(String.join("；", errors));
            }
            assertTk401HeaderMatchesConsensus(bill, bill.getWarehouseId(), bill.getDepartmentId());
            return new Long[] { bill.getWarehouseId(), bill.getDepartmentId() };
        }
        for (int i = 0; i < list.size(); i++) {
            StkIoBillEntry e = list.get(i);
            if (e == null || e.resolveDepInventoryKeyForDepOps() != null) {
                continue;
            }
            int row = i + 1;
            if (StringUtils.isEmpty(e.getBatchNo())) {
                errors.add("第" + row + "行：请先维护科室库存ID，或填写批次号");
                continue;
            }
            StkDepInventory probe = new StkDepInventory();
            probe.setBatchNo(e.getBatchNo().trim());
            probe.setWarehouseId(consensusWh);
            probe.setDepartmentId(consensusDept);
            List<StkDepInventory> matches = stkDepInventoryMapper.selectStkDepInventoryList(probe);
            if (matches == null || matches.isEmpty()) {
                errors.add("第" + row + "行：批次「" + e.getBatchNo() + "」与明细共识仓库、科室下无对应科室库存");
            }
        }
        if (!errors.isEmpty()) {
            throw new ServiceException(String.join("；", errors));
        }
        assertTk401HeaderMatchesConsensus(bill, consensusWh, consensusDept);
        return new Long[] { consensusWh, consensusDept };
    }

    private void assertTk401HeaderMatchesConsensus(StkIoBill bill, Long consensusWh, Long consensusDept) {
        if (bill == null) {
            return;
        }
        if (bill.getWarehouseId() != null && consensusWh != null && !bill.getWarehouseId().equals(consensusWh)) {
            throw new ServiceException("退库主表仓库与明细科室库存归属仓库不一致，禁止保存或审核");
        }
        if (bill.getDepartmentId() != null && consensusDept != null && !bill.getDepartmentId().equals(consensusDept)) {
            throw new ServiceException("退库主表科室与明细科室库存归属科室不一致，禁止保存或审核");
        }
    }

    /**
     * 退库保存前校验：有科室库存主键时按行汇总与该行库存比；否则按批次号汇总与批次总库存比（兼容旧数据）
     */
    private void validateTKStkIoBillEntries(Long warehouseId, Long departmentId, List<StkIoBillEntry> stkIoBillEntryList) {
        if (stkIoBillEntryList == null || warehouseId == null) {
            return;
        }
        Map<Long, BigDecimal> qtyByDepInvId = new HashMap<>();
        for (StkIoBillEntry e : stkIoBillEntryList) {
            if (e == null || e.getQty() == null) {
                continue;
            }
            Long depKey = e.resolveDepInventoryKeyForDepOps();
            if (depKey != null) {
                qtyByDepInvId.merge(depKey, e.getQty(), BigDecimal::add);
            }
        }
        for (Map.Entry<Long, BigDecimal> en : qtyByDepInvId.entrySet()) {
            StkDepInventory di = stkDepInventoryMapper.selectStkDepInventoryById(en.getKey());
            if (di == null) {
                throw new ServiceException(String.format("科室库存不存在或无权访问，id=%s", en.getKey()));
            }
            if (!warehouseId.equals(di.getWarehouseId())) {
                throw new ServiceException(String.format("科室库存id：%s 与退库仓库不一致", en.getKey()));
            }
            if (departmentId != null && di.getDepartmentId() != null && !departmentId.equals(di.getDepartmentId())) {
                throw new ServiceException(String.format("科室库存id：%s 与退库科室不一致", en.getKey()));
            }
            if (di.getReceiptConfirmStatus() == null || di.getReceiptConfirmStatus() != 1) {
                throw new ServiceException(String.format("科室库存id：%s 未收货确认，不能退库", en.getKey()));
            }
            BigDecimal invQty = di.getQty() != null ? di.getQty() : BigDecimal.ZERO;
            if (en.getValue().compareTo(invQty) > 0) {
                throw new ServiceException(String.format("科室库存不足！申请退库数量：%s，科室库存：%s（库存id=%s）", en.getValue(), invQty, en.getKey()));
            }
        }
        Map<String, BigDecimal> qtyByBatch = new HashMap<>();
        for (StkIoBillEntry e : stkIoBillEntryList) {
            if (e == null || e.getQty() == null || e.resolveDepInventoryKeyForDepOps() != null) {
                continue;
            }
            String bn = e.getBatchNo();
            if (StringUtils.isEmpty(bn)) {
                throw new ServiceException("退库明细缺少科室库存id时，批次号不能为空");
            }
            qtyByBatch.merge(bn.trim(), e.getQty(), BigDecimal::add);
        }
        for (Map.Entry<String, BigDecimal> en : qtyByBatch.entrySet()) {
            BigDecimal inventoryQty = stkDepInventoryMapper.selectTKStkInvntoryByBatchNo(en.getKey(), warehouseId);
            if (inventoryQty == null) {
                inventoryQty = BigDecimal.ZERO;
            }
            if (en.getValue().compareTo(inventoryQty) > 0) {
                throw new ServiceException(String.format("科室库存不足！退库数量：%s，批次「%s」实际库存：%s", en.getValue(), en.getKey(), inventoryQty));
            }
        }
    }

    /**
     * 新增出库明细信息
     *
     * @param stkIoBill 出库对象
     */
    public int insertOutStkIoBillEntry(StkIoBill stkIoBill)
    {
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        Integer outBt = stkIoBill.getBillType();
        int filteredCount = 0;
        if (outBt != null && (outBt == 201 || outBt == 301)) {
            assertWarehouseStockEntriesMatchBillHeader(stkIoBill, outBt == 301);
        }
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            String tenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            Set<String> dedupKeys = new HashSet<>();
            for (int idx = 0; idx < stkIoBillEntryList.size(); idx++)
            {
                StkIoBillEntry stkIoBillEntry = stkIoBillEntryList.get(idx);
                if (stkIoBillEntry == null) {
                    continue;
                }
                if (stkIoBillEntry.getStkInventoryId() == null && stkIoBillEntry.getDepInventoryId() == null && stkIoBillEntry.getKcNo() != null) {
                    stkIoBillEntry.setStkInventoryId(stkIoBillEntry.getKcNo());
                    stkIoBillEntry.setKcNo(null);
                }
                Long validateWhId = stkIoBill.getWarehouseId();
                if (outBt != null && outBt == 301) {
                    StkInventory inv301 = resolveStkInventoryForOutboundLine(stkIoBill, stkIoBillEntry);
                    if (inv301 == null) {
                        throw new ServiceException("退货明细无法解析仓库库存，请检查批次或库存关联");
                    }
                    stkIoBillEntry.setWarehouseId(inv301.getWarehouseId());
                    if (inv301.getSupplierId() != null) {
                        stkIoBillEntry.setSupplerId(String.valueOf(inv301.getSupplierId()));
                    }
                    validateWhId = inv301.getWarehouseId();
                } else {
                    stkIoBillEntry.setWarehouseId(stkIoBill.getWarehouseId());
                }
                String dedupKey = buildOutboundEntryDedupKey(stkIoBillEntry);
                if (StringUtils.isNotEmpty(dedupKey) && dedupKeys.contains(dedupKey)) {
                    filteredCount++;
                    continue;
                }
                validateInventory(stkIoBillEntry, validateWhId, stkIoBillEntryList, idx + 1);
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                stkIoBillEntry.setDelFlag(0);
                if (outBt == null || outBt != 301) {
                    fillOutboundEntrySupplerIdFromWarehouse(stkIoBill, stkIoBillEntry);
                }
                stkIoBillEntry.setTenantId(tenantId);
                fillEntryMaterialSnapshot(stkIoBillEntry, tenantId);
                if (outBt != null) {
                    applyStkIoBillEntryRefSnapshots(stkIoBill, stkIoBillEntry, outBt);
                }
                list.add(stkIoBillEntry);
                if (StringUtils.isNotEmpty(dedupKey)) {
                    dedupKeys.add(dedupKey);
                }
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
        return filteredCount;
    }

    /**
     * 引用单据防重键：优先来源明细ID（whApplyEntryId），其次库存来源键，最后批次+耗材键。
     */
    private String buildOutboundEntryDedupKey(StkIoBillEntry e) {
        if (e == null) {
            return null;
        }
        if (StringUtils.isNotEmpty(e.getWhApplyEntryId())) {
            if (e.getStkInventoryId() != null) {
                return "WHAPPLY#" + e.getWhApplyEntryId().trim() + "#STK#" + e.getStkInventoryId();
            }
            if (StringUtils.isNotEmpty(e.getBatchNo())) {
                return "WHAPPLY#" + e.getWhApplyEntryId().trim() + "#BATCH#" + e.getBatchNo().trim();
            }
            return "WHAPPLY#" + e.getWhApplyEntryId().trim();
        }
        if (e.getStkInventoryId() != null) {
            return "STK_INV#" + e.getStkInventoryId();
        }
        if (e.getDepInventoryId() != null) {
            return "DEP_INV#" + e.getDepInventoryId();
        }
        if (e.getKcNo() != null) {
            return "KCNO#" + e.getKcNo();
        }
        if (e.getMaterialId() != null && StringUtils.isNotEmpty(e.getBatchNo())) {
            return "MAT_BATCH#" + e.getMaterialId() + "#" + e.getBatchNo().trim();
        }
        return null;
    }

    private void validateInventory(StkIoBillEntry currentEntry, Long oldWarehouseId, List<StkIoBillEntry> stkIoBillEntryList){
        validateInventory(currentEntry, oldWarehouseId, stkIoBillEntryList, 0);
    }

    /** 出库/退货保存：明细数量须大于 0 */
    private void assertOutBillEntriesQtyPositive(List<StkIoBillEntry> entries) {
        if (entries == null) {
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            StkIoBillEntry e = entries.get(i);
            if (e == null || e.getMaterialId() == null) {
                continue;
            }
            if (e.getDelFlag() != null && e.getDelFlag() == 1) {
                continue;
            }
            BigDecimal qty = e.getQty();
            if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException(buildZeroQtyErrorMessage(i + 1, e));
            }
        }
    }

    private String buildZeroQtyErrorMessage(int rowNo, StkIoBillEntry entry) {
        String rowLabel = formatChineseRowNo(rowNo);
        String materialCode = resolveEntryMaterialCode(entry);
        String materialName = resolveEntryMaterialName(entry);
        if (StringUtils.isEmpty(materialName)) {
            materialName = "--";
        }
        String batchNo = entry != null ? entry.getBatchNo() : null;
        if (StringUtils.isEmpty(batchNo)) {
            batchNo = "--";
        }
        return String.format("数量不能为0！%s产品%s（%s）批次为%s。", rowLabel, materialCode, materialName, batchNo);
    }

    private String formatChineseRowNo(int rowNo) {
        String[] cn = {"一", "二", "三", "四", "五", "六", "七", "八", "九", "十"};
        if (rowNo >= 1 && rowNo <= cn.length) {
            return "第" + cn[rowNo - 1] + "行";
        }
        return "第" + rowNo + "行";
    }

    /**
     * Validate warehouse inventory (batchNo + warehouseId).
     * displayRowNo 为界面明细行号（1-based）；同一批次多行合计超库存时提示该行产品。
     */
    private void validateInventory(StkIoBillEntry currentEntry, Long oldWarehouseId, List<StkIoBillEntry> stkIoBillEntryList, int displayRowNo){
        if (oldWarehouseId == null) {
            throw new ServiceException("单据仓库不能为空，无法校验库存");
        }
        if (currentEntry == null || stkIoBillEntryList == null) {
            return;
        }
        String oldBatchNo = currentEntry.getBatchNo();
        if (oldBatchNo == null) {
            return;
        }
        BigDecimal sumQty = BigDecimal.ZERO;
        for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList) {
            if (stkIoBillEntry == null) {
                continue;
            }
            String batchNo = stkIoBillEntry.getBatchNo();
            BigDecimal qty = stkIoBillEntry.getQty();
            if (batchNo == null || qty == null) {
                continue;
            }
            if (!oldBatchNo.equals(batchNo)) {
                continue;
            }
            Long entryWarehouseId = stkIoBillEntry.getWarehouseId();
            if (entryWarehouseId != null && !oldWarehouseId.equals(entryWarehouseId)) {
                continue;
            }
            sumQty = sumQty.add(qty);
        }
        if (sumQty.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        StkInventory inventory = null;
        Long whKey = currentEntry.resolveStkInventoryKeyForWarehouseOps();
        if (whKey != null) {
            inventory = stkInventoryMapper.selectStkInventoryRowById(whKey);
        }
        if (inventory == null) {
            inventory = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(oldBatchNo, oldWarehouseId);
        }
        if (inventory == null) {
            inventory = stkInventoryMapper.selectStkInventoryOne(oldBatchNo);
        }
        if (inventory == null) {
            throw new ServiceException(String.format("批次「%s」无对应仓库库存，无法出库", oldBatchNo));
        }
        BigDecimal inventoryQty = inventory.getQty() != null ? inventory.getQty() : BigDecimal.ZERO;
        if (inventoryQty.compareTo(sumQty) < 0) {
            int rowNo = displayRowNo > 0 ? displayRowNo : resolveEntryDisplayRowNo(currentEntry, stkIoBillEntryList);
            String materialCode = resolveEntryMaterialCode(currentEntry);
            String materialName = resolveEntryMaterialName(currentEntry);
            if (StringUtils.isEmpty(materialName)) {
                materialName = "--";
            }
            if (StringUtils.isEmpty(materialCode)) {
                materialCode = "--";
            }
            throw new ServiceException(String.format(
                    "仓库库存不足！本单第%d行产品%s（%s）库存不足，当前库存为%s，批次为%s",
                    rowNo,
                    materialCode,
                    materialName,
                    fmtQty(inventoryQty),
                    oldBatchNo));
        }
    }

    private int resolveEntryDisplayRowNo(StkIoBillEntry currentEntry, List<StkIoBillEntry> list) {
        if (currentEntry == null || list == null || list.isEmpty()) {
            return 1;
        }
        for (int i = 0; i < list.size(); i++) {
            StkIoBillEntry e = list.get(i);
            if (e == null) {
                continue;
            }
            if (e == currentEntry) {
                return i + 1;
            }
            if (currentEntry.getId() != null && currentEntry.getId().equals(e.getId())) {
                return i + 1;
            }
        }
        String batchNo = currentEntry.getBatchNo();
        Long materialId = currentEntry.getMaterialId();
        Long invId = currentEntry.resolveStkInventoryKeyForWarehouseOps();
        if (invId != null) {
            for (int i = 0; i < list.size(); i++) {
                StkIoBillEntry e = list.get(i);
                if (e != null && invId.equals(e.resolveStkInventoryKeyForWarehouseOps())) {
                    return i + 1;
                }
            }
        }
        if (materialId != null) {
            for (int i = 0; i < list.size(); i++) {
                StkIoBillEntry e = list.get(i);
                if (e == null || batchNo == null || !batchNo.equals(e.getBatchNo())) {
                    continue;
                }
                if (materialId.equals(e.getMaterialId())) {
                    return i + 1;
                }
            }
        }
        return 1;
    }
    @Override
    public StkIoBill createCkEntriesByDApply(String dApplyId) {
        BasApply basApply = this.basApplyMapper.selectBasApplyById(Long.valueOf(dApplyId));
        if (basApply == null) {
            throw new ServiceException(String.format("科室申领ID：%s，不存在!", dApplyId));
        }
        if (basApply.getApplyBillStatus() != 2) {
            throw new ServiceException(String.format("科室申领ID：%s，未审核，不能生成出库单!", dApplyId));
        }
        StkIoBill stkIoBill = new StkIoBill();
        stkIoBill.setDApplyId(dApplyId);
        stkIoBill.setDepartmentId(basApply.getDepartmentId());
        stkIoBill.setWarehouseId(basApply.getWarehouseId());
        stkIoBill.setBillType(201);
        stkIoBill.setBillStatus(1);
        // 设置引用单号为科室申请单号
        stkIoBill.setRefBillNo(basApply.getApplyBillNo());
        List<BasApplyEntry> list = basApply.getBasApplyEntryList();
        if (list == null || list.size() == 0) {
            throw new ServiceException(String.format("科室申领ID：%s，明细不存在!", dApplyId));
        }
        List<StkIoBillEntry> entryList = new ArrayList<>();
        for (BasApplyEntry basApplyEntry : list) {
            StkIoBillEntry stkIoBillEntry = new StkIoBillEntry();
            stkIoBillEntry.setMaterialId(basApplyEntry.getMaterialId());
            stkIoBillEntry.setQty(basApplyEntry.getQty());
            stkIoBillEntry.setUnitPrice(basApplyEntry.getUnitPrice());
            stkIoBillEntry.setAmt(basApplyEntry.getAmt());
            // 加载完整的material对象
            if (basApplyEntry.getMaterialId() != null) {
                FdMaterial material = fdMaterialMapper.selectFdMaterialById(basApplyEntry.getMaterialId());
                stkIoBillEntry.setMaterial(material);
            }
            entryList.add(stkIoBillEntry);
        }
        stkIoBill.setStkIoBillEntryList(entryList);
        stkIoBill.setDepartmentId(basApply.getDepartmentId());
        return stkIoBill;
    }

    @Override
    public StkIoBill createCkEntriesByWhApply(String whWarehouseApplyId) {
        if (StringUtils.isEmpty(whWarehouseApplyId)) {
            throw new ServiceException("仓库申请单ID不能为空");
        }
        WhWarehouseApply wh = whWarehouseApplyService.selectWhWarehouseApplyById(whWarehouseApplyId);
        if (wh == null) {
            throw new ServiceException(String.format("仓库申请单ID：%s 不存在", whWarehouseApplyId));
        }
        if (wh.getBillStatus() == null || wh.getBillStatus() != 2) {
            throw new ServiceException("仓库申请单未生效，不能生成出库单");
        }
        if (Integer.valueOf(1).equals(wh.getVoidWholeFlag())) {
            throw new ServiceException("库房申请单已整单作废，不能生成出库单");
        }
        assertBasApplyApprovedForOutbound(wh.getBasApplyId());
        List<WhWarehouseApplyEntry> list = wh.getEntryList();
        if (list == null || list.isEmpty()) {
            throw new ServiceException(String.format("仓库申请单ID：%s 无明细", whWarehouseApplyId));
        }
        BigDecimal sumLinkedCk = BigDecimal.ZERO;
        BigDecimal sumLineVoidQty = BigDecimal.ZERO;
        for (WhWarehouseApplyEntry we0 : list) {
            if (we0 == null) {
                continue;
            }
            if (we0.getLinkedCkQty() != null) {
                sumLinkedCk = sumLinkedCk.add(we0.getLinkedCkQty());
            }
            if (we0.getLineVoidQty() != null) {
                sumLineVoidQty = sumLineVoidQty.add(we0.getLineVoidQty());
            }
        }
        if (sumLinkedCk.compareTo(BigDecimal.ZERO) > 0 && sumLineVoidQty.compareTo(BigDecimal.ZERO) > 0) {
            throw new ServiceException("该库房申请单已存在出库引用且发生过明细作废（部分作废），不允许再次引用生成出库单");
        }
        StkIoBill stkIoBill = new StkIoBill();
        stkIoBill.setWarehouseId(wh.getWarehouseId());
        stkIoBill.setDepartmentId(wh.getDepartmentId());
        stkIoBill.setBillType(201);
        stkIoBill.setBillStatus(1);
        stkIoBill.setRefBillNo(wh.getApplyBillNo());
        stkIoBill.setDApplyId(wh.getBasApplyId());
        stkIoBill.setWhWarehouseApplyId(wh.getId());
        stkIoBill.setWhWarehouseApplyBillNo(wh.getApplyBillNo());
        fillRecipientNameFromBasApplyId(stkIoBill, wh.getBasApplyId());
        String tenantId = StringUtils.isNotEmpty(wh.getTenantId())
            ? wh.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        List<StkIoBillEntry> entryList = new ArrayList<>();
        boolean anyPending = false;
        for (WhWarehouseApplyEntry we : list) {
            if (we == null) {
                continue;
            }
            BigDecimal pend = we.getPendingOutboundQty();
            if (pend == null || pend.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            anyPending = true;
            Long lineWhId = we.getWarehouseId() != null ? we.getWarehouseId() : wh.getWarehouseId();
            if (we.getMaterialId() == null || lineWhId == null) {
                throw new ServiceException("库房申请明细缺少耗材或仓库，无法按近效期分配批次");
            }
            FdMaterial material = we.getMaterial() != null ? we.getMaterial()
                : fdMaterialMapper.selectFdMaterialById(we.getMaterialId());
            List<StkInventory> invLines = stkInventoryMapper.selectStkInventoryFefoForOutboundAlloc(
                tenantId, we.getMaterialId(), lineWhId);
            BigDecimal need = pend;
            for (StkInventory inv : invLines) {
                if (need.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                if (inv == null) {
                    continue;
                }
                BigDecimal rowQty = inv.getQty() != null ? inv.getQty() : BigDecimal.ZERO;
                if (rowQty.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal take = need.min(rowQty);
                StkIoBillEntry stkIoBillEntry = new StkIoBillEntry();
                stkIoBillEntry.setMaterialId(we.getMaterialId());
                stkIoBillEntry.setQty(take);
                BigDecimal up = inv.getUnitPrice() != null ? inv.getUnitPrice() : we.getUnitPrice();
                stkIoBillEntry.setUnitPrice(up);
                if (up != null) {
                    stkIoBillEntry.setAmt(up.multiply(take).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
                } else {
                    stkIoBillEntry.setAmt(null);
                }
                stkIoBillEntry.setBatchNo(inv.getBatchNo());
                stkIoBillEntry.setBatchNumber(inv.getBatchNumber());
                stkIoBillEntry.setBeginTime(inv.getBeginTime());
                stkIoBillEntry.setEndTime(inv.getEndTime());
                stkIoBillEntry.setWarehouseId(lineWhId);
                if (inv.getId() != null) {
                    stkIoBillEntry.setStkInventoryId(inv.getId());
                    stkIoBillEntry.setKcNo(inv.getId());
                }
                stkIoBillEntry.setWhApplyEntryId(we.getId());
                if (inv.getSupplierId() != null) {
                    stkIoBillEntry.setSupplerId(String.valueOf(inv.getSupplierId()));
                }
                stkIoBillEntry.setMaterial(material);
                entryList.add(stkIoBillEntry);
                need = need.subtract(take);
            }
            /* 申请大于库存时：已按近效期带出全部可用批次，剩余不足部分不再生成明细、不抛错（部分引用） */
        }
        if (entryList.isEmpty()) {
            if (!anyPending) {
                throw new ServiceException("无可出库数量（可能已全部作废或已下推出库单）");
            }
            throw new ServiceException("待出库明细在目标仓库无可用库存（请核对仓库库存数量）");
        }
        stkIoBill.setStkIoBillEntryList(entryList);
        syncBillHeaderSupplerFromUniformEntries(stkIoBill);
        return stkIoBill;
    }

    @Override
    public StkIoBill createCkEntriesByDepPurchaseApply(Long depPurchaseApplyId) {
        if (depPurchaseApplyId == null) {
            throw new ServiceException("科室申购单ID不能为空");
        }
        DepPurchaseApply dep = depPurchaseApplyService.selectDepPurchaseApplyByIdForOutboundCk(depPurchaseApplyId);
        if (dep == null) {
            throw new ServiceException(String.format("科室申购单ID：%s 不存在", depPurchaseApplyId));
        }
        if (dep.getPurchaseBillStatus() == null || dep.getPurchaseBillStatus() != 2) {
            throw new ServiceException("科室申购单未审核，不能生成出库单");
        }
        if (Integer.valueOf(1).equals(dep.getVoidWholeFlag())) {
            throw new ServiceException("科室申购单已整单作废，不能生成出库单");
        }
        List<DepPurchaseApplyEntry> list = dep.getDepPurchaseApplyEntryList();
        if (list == null || list.isEmpty()) {
            throw new ServiceException(String.format("科室申购单ID：%s 无明细", depPurchaseApplyId));
        }
        BigDecimal sumLinkedCk = BigDecimal.ZERO;
        BigDecimal sumLineVoidQty = BigDecimal.ZERO;
        for (DepPurchaseApplyEntry pe0 : list) {
            if (pe0 == null) {
                continue;
            }
            if (pe0.getLinkedCkQty() != null) {
                sumLinkedCk = sumLinkedCk.add(pe0.getLinkedCkQty());
            }
            if (pe0.getLineVoidQty() != null) {
                sumLineVoidQty = sumLineVoidQty.add(pe0.getLineVoidQty());
            }
        }
        if (sumLinkedCk.compareTo(BigDecimal.ZERO) > 0 && sumLineVoidQty.compareTo(BigDecimal.ZERO) > 0) {
            throw new ServiceException("该科室申购单已存在出库引用且发生过明细作废（部分作废），不允许再次引用生成出库单");
        }
        StkIoBill stkIoBill = new StkIoBill();
        stkIoBill.setWarehouseId(dep.getWarehouseId());
        stkIoBill.setDepartmentId(dep.getDepartmentId());
        stkIoBill.setBillType(201);
        stkIoBill.setBillStatus(1);
        stkIoBill.setRefBillNo(dep.getPurchaseBillNo());
        stkIoBill.setDepPurchaseApplyId(dep.getId());
        stkIoBill.setDepPurchaseApplyBillNo(dep.getPurchaseBillNo());
        String tenantId = StringUtils.isNotEmpty(dep.getTenantId())
            ? dep.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        List<StkIoBillEntry> entryList = new ArrayList<>();
        boolean anyPending = false;
        for (DepPurchaseApplyEntry pe : list) {
            if (pe == null) {
                continue;
            }
            BigDecimal pend = pe.getPendingOutboundQty();
            if (pend == null || pend.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            anyPending = true;
            Long lineWhId = dep.getWarehouseId();
            if (pe.getMaterialId() == null || lineWhId == null) {
                throw new ServiceException("科室申购明细缺少耗材或仓库，无法按近效期分配批次");
            }
            FdMaterial material = pe.getMaterial() != null ? pe.getMaterial()
                : fdMaterialMapper.selectFdMaterialById(pe.getMaterialId());
            List<StkInventory> invLines = stkInventoryMapper.selectStkInventoryFefoForOutboundAlloc(
                tenantId, pe.getMaterialId(), lineWhId);
            BigDecimal need = pend;
            for (StkInventory inv : invLines) {
                if (need.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                if (inv == null) {
                    continue;
                }
                BigDecimal rowQty = inv.getQty() != null ? inv.getQty() : BigDecimal.ZERO;
                if (rowQty.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal take = need.min(rowQty);
                StkIoBillEntry stkIoBillEntry = new StkIoBillEntry();
                stkIoBillEntry.setMaterialId(pe.getMaterialId());
                stkIoBillEntry.setQty(take);
                BigDecimal up = inv.getUnitPrice() != null ? inv.getUnitPrice() : pe.getUnitPrice();
                stkIoBillEntry.setUnitPrice(up);
                if (up != null) {
                    stkIoBillEntry.setAmt(up.multiply(take).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
                }
                stkIoBillEntry.setBatchNo(inv.getBatchNo());
                stkIoBillEntry.setBatchNumber(inv.getBatchNumber());
                stkIoBillEntry.setBeginTime(inv.getBeginTime());
                stkIoBillEntry.setEndTime(inv.getEndTime());
                stkIoBillEntry.setWarehouseId(lineWhId);
                if (inv.getId() != null) {
                    stkIoBillEntry.setStkInventoryId(inv.getId());
                    stkIoBillEntry.setKcNo(inv.getId());
                }
                stkIoBillEntry.setDepPurApplyEntryId(pe.getId());
                if (inv.getSupplierId() != null) {
                    stkIoBillEntry.setSupplerId(String.valueOf(inv.getSupplierId()));
                }
                stkIoBillEntry.setMaterial(material);
                entryList.add(stkIoBillEntry);
                need = need.subtract(take);
            }
        }
        if (entryList.isEmpty()) {
            if (!anyPending) {
                throw new ServiceException("无可出库数量（可能已全部作废或已下推出库单）");
            }
            throw new ServiceException("待出库明细在目标仓库无可用库存（请核对仓库库存数量）");
        }
        stkIoBill.setStkIoBillEntryList(entryList);
        syncBillHeaderSupplerFromUniformEntries(stkIoBill);
        return stkIoBill;
    }

    @Override
    public StkIoBill createCkEntriesByRkApply(String rkApplyId) {
        StkIoBill rkBill = this.selectStkIoBillById(Long.valueOf(rkApplyId));
        if (rkBill == null) {
            throw new ServiceException(String.format("入库单ID：%s，不存在!", rkApplyId));
        }
        if (rkBill.getBillStatus() != 2) {
            throw new ServiceException(String.format("入库单ID：%s，未审核，不能生成出库单!", rkApplyId));
        }

        List<StkIoBillEntry> list = rkBill.getStkIoBillEntryList();
        if (list == null || list.size() == 0) {
            throw new ServiceException(String.format("入库单ID：%s，明细不存在!", rkApplyId));
        }

        String tenantId = StringUtils.isNotEmpty(rkBill.getTenantId()) ? rkBill.getTenantId() : SecurityUtils.getCustomerId();
        Map<String, BigDecimal> usedMap = hcDocBillRefService.sumRefQtyBySrcBillIdAndRefType(tenantId,
            String.valueOf(rkBill.getId()), HcDocBillRefType.RK_TO_CK);

        StkIoBill ckBill = new StkIoBill();
        ckBill.setWarehouseId(rkBill.getWarehouseId());
        ckBill.setDepartmentId(rkBill.getDepartmentId());
        ckBill.setBillType(201);
        ckBill.setRefBillNo(rkBill.getBillNo());
        List<StkIoBillEntry> entryList = new ArrayList<>();
        List<HcDocBillRef> docRefList = new ArrayList<>();
        int rkLine = 0;
        boolean anyRefable = false;
        boolean skippedNoStock = false;
        for (StkIoBillEntry rkEntry : list) {
            rkLine++;
            if (rkEntry == null || (rkEntry.getDelFlag() != null && rkEntry.getDelFlag() == 1)) {
                continue;
            }
            if (rkEntry.getId() == null) {
                continue;
            }
            BigDecimal rawQty = rkEntry.getQty() != null ? rkEntry.getQty() : BigDecimal.ZERO;
            BigDecimal lineQty = rkEntry.effectiveQtyAfterVoid();
            BigDecimal used = usedMap.getOrDefault(String.valueOf(rkEntry.getId()), BigDecimal.ZERO);
            BigDecimal refable = lineQty.subtract(used);
            if (refable.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            anyRefable = true;
            StkIoBillEntry ckEntry = new StkIoBillEntry();
            ckEntry.setMaterialId(rkEntry.getMaterialId());
            ckEntry.setQty(refable);
            BigDecimal unitPrice = rkEntry.getUnitPrice();
            if (unitPrice == null && rkEntry.getPrice() != null) {
                unitPrice = rkEntry.getPrice();
            }
            ckEntry.setUnitPrice(unitPrice);
            if (unitPrice != null) {
                ckEntry.setAmt(unitPrice.multiply(refable).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else if (rkEntry.getAmt() != null && rawQty.compareTo(BigDecimal.ZERO) > 0) {
                ckEntry.setAmt(rkEntry.getAmt().multiply(refable).divide(rawQty, MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else {
                ckEntry.setAmt(BigDecimal.ZERO);
            }
            ckEntry.setBatchNo(rkEntry.getBatchNo());
            ckEntry.setBatchNumber(rkEntry.getBatchNumber());
            ckEntry.setBeginTime(rkEntry.getBeginTime());
            ckEntry.setEndTime(rkEntry.getEndTime());
            ckEntry.setSupplerId(rkEntry.getSupplerId());
            if (rkEntry.getMaterialId() != null) {
                FdMaterial material = fdMaterialMapper.selectFdMaterialById(rkEntry.getMaterialId());
                ckEntry.setMaterial(material);
            }
            copyInboundRefDisplayFromRkLine(rkEntry, ckEntry);
            if (!finalizeRefWarehouseOutboundLine(ckBill, rkEntry, ckEntry)) {
                skippedNoStock = true;
                continue;
            }
            entryList.add(ckEntry);
            docRefList.add(newSrcDocRef(HcDocBillRefType.RK_TO_CK, "101", rkBill, rkEntry, rkLine));
        }
        if (entryList.isEmpty()) {
            if (skippedNoStock && anyRefable) {
                throw new ServiceException("该入库单对应仓库库存已为0，无法再引用出库（可能已出完或已由其它单据出库）");
            }
            throw new ServiceException("该入库单已全部被引用或无可再引用的数量");
        }
        ckBill.setStkIoBillEntryList(entryList);
        ckBill.setDocRefList(docRefList);
        syncBillHeaderSupplerFromUniformEntries(ckBill);
        return ckBill;
    }

    @Override
    public StkIoBill createRkEntriesByDingdan(String dingdanId) {
        PurchaseOrder purchaseOrder = this.purchaseOrderMapper.selectPurchaseOrderById(Long.valueOf(dingdanId));
        if (purchaseOrder == null) {
            throw new ServiceException(String.format("采购订单ID：%s，不存在!", dingdanId));
        }
        if (!"2".equals(purchaseOrder.getOrderStatus())) {
            throw new ServiceException(String.format("采购订单ID：%s，未审核，不能生成入库单!", dingdanId));
        }
        // 手动查询采购订单明细数据
        List<PurchaseOrderEntry> list = purchaseOrderMapper.selectPurchaseOrderEntryByParentId(Long.valueOf(dingdanId));
        if (list == null || list.size() == 0) {
            throw new ServiceException(String.format("采购订单ID：%s，明细不存在!", dingdanId));
        }
        StkIoBill stkIoBill = new StkIoBill();
        stkIoBill.setWarehouseId(purchaseOrder.getWarehouseId());
        stkIoBill.setSupplerId(purchaseOrder.getSupplierId());
        stkIoBill.setBillType(101);
        // 设置引用单号为采购订单号
        stkIoBill.setRefBillNo(purchaseOrder.getOrderNo());
        List<StkIoBillEntry> entryList = new ArrayList<>();
        for (PurchaseOrderEntry purchaseOrderEntry : list) {
            if (purchaseOrderEntry == null || "1".equals(purchaseOrderEntry.getDelFlag())) {
                continue;
            }
            StkIoBillEntry stkIoBillEntry = new StkIoBillEntry();
            stkIoBillEntry.setMaterialId(purchaseOrderEntry.getMaterialId());
            stkIoBillEntry.setWarehouseId(purchaseOrder.getWarehouseId());
            if (purchaseOrder.getSupplierId() != null) {
                stkIoBillEntry.setSupplerId(String.valueOf(purchaseOrder.getSupplierId()));
            }
            stkIoBillEntry.setQty(purchaseOrderEntry.getOrderQty());
            stkIoBillEntry.setUnitPrice(purchaseOrderEntry.getUnitPrice());
            // 计算金额，添加null检查避免空指针异常
            if (purchaseOrderEntry.getOrderQty() != null && purchaseOrderEntry.getUnitPrice() != null) {
                stkIoBillEntry.setAmt(purchaseOrderEntry.getOrderQty().multiply(purchaseOrderEntry.getUnitPrice()));
            } else {
                stkIoBillEntry.setAmt(BigDecimal.ZERO);
            }
            // 加载耗材详细信息，前端表格需要显示耗材的名称、规格等信息
            if (purchaseOrderEntry.getMaterialId() != null) {
                FdMaterial material = fdMaterialMapper.selectFdMaterialById(purchaseOrderEntry.getMaterialId());
                stkIoBillEntry.setMaterial(material);
            }
            entryList.add(stkIoBillEntry);
        }
        if (entryList.isEmpty()) {
            throw new ServiceException(String.format("采购订单ID：%s，无可用明细!", dingdanId));
        }
        stkIoBill.setStkIoBillEntryList(entryList);
        return stkIoBill;
    }

    @Override
    public StkIoBill createRkEntriesByDeliveryNo(String deliveryNo) {
        if (StringUtils.isEmpty(deliveryNo)) {
            throw new ServiceException("配送单号不能为空");
        }
        String no = deliveryNo.trim();
        String xml = fetchDeliveryXml(no);
        Document deliveryDoc = parseDeliveryXmlDocument(xml);
        Map<String, String> deliveryRefMeta = extractDeliveryRefMeta(deliveryDoc);
        List<Map<String, Object>> groupedRows = parseDeliveryXmlAndGroup(deliveryDoc);
        if (groupedRows.isEmpty()) {
            throw new ServiceException("配送单无可用明细数据：" + no);
        }

        String tenantId = StringUtils.isNotEmpty(SecurityUtils.getCustomerId())
            ? SecurityUtils.getCustomerId() : SecurityUtils.requiredScopedTenantIdForSql();
        for (Map<String, Object> row : groupedRows) {
            String lineSign = String.valueOf(row.getOrDefault("lineSign", ""));
            BigDecimal xmlLineQty = toBigDecimal(row.get("qty"));
            if (StringUtils.isNotEmpty(lineSign) && xmlLineQty.compareTo(BigDecimal.ZERO) > 0) {
                StkDeliveryLineCap capRow = new StkDeliveryLineCap();
                capRow.setId(UUID7.generateUUID7());
                capRow.setTenantId(tenantId);
                capRow.setDeliveryNo(no);
                capRow.setLineSign(lineSign);
                capRow.setQtyCap(xmlLineQty);
                stkDeliveryLineCapMapper.upsertMaxCap(capRow);
            }
        }

        StkIoBill stkIoBill = new StkIoBill();
        stkIoBill.setBillType(101);
        stkIoBill.setRefBillNo(no);
        applyDeliveryRefMetaToInboundHeader(stkIoBill, deliveryRefMeta);
        List<StkIoBillEntry> entryList = new ArrayList<>();
        List<String> missCodes = new ArrayList<>();
        List<String> exhaustedCodes = new ArrayList<>();
        for (Map<String, Object> row : groupedRows) {
            String code = String.valueOf(row.get("code"));
            if (StringUtils.isEmpty(code)) {
                continue;
            }
            FdMaterial material = fdMaterialMapper.selectFdMaterialByMainBarcode(code);
            if (material == null) {
                missCodes.add(code);
                continue;
            }
            String lineSign = String.valueOf(row.getOrDefault("lineSign", ""));
            BigDecimal xmlLineQty = toBigDecimal(row.get("qty"));
            BigDecimal unitPrice = toBigDecimal(row.get("unitPrice"));
            if (unitPrice.compareTo(BigDecimal.ZERO) == 0 && material.getPrice() != null) {
                unitPrice = material.getPrice();
            }
            StkDeliveryLineCap capRow = StringUtils.isNotEmpty(lineSign)
                ? stkDeliveryLineCapMapper.selectByUk(tenantId, no, lineSign) : null;
            BigDecimal cap = capRow != null && capRow.getQtyCap() != null ? capRow.getQtyCap() : xmlLineQty;
            BigDecimal used = StringUtils.isNotEmpty(lineSign)
                ? stkIoBillMapper.sumInboundQtyByDeliveryLine(tenantId, no, lineSign, null) : BigDecimal.ZERO;
            if (used == null) {
                used = BigDecimal.ZERO;
            }
            BigDecimal remaining = cap.subtract(used);
            BigDecimal takeQty = xmlLineQty.min(remaining);
            if (takeQty.compareTo(BigDecimal.ZERO) <= 0) {
                exhaustedCodes.add(code);
                continue;
            }
            StkIoBillEntry e = new StkIoBillEntry();
            e.setMaterialId(material.getId());
            e.setMaterial(material);
            e.setQty(takeQty);
            e.setUnitPrice(unitPrice);
            e.setAmt(takeQty.multiply(unitPrice).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            e.setBatchNumber(String.valueOf(row.getOrDefault("batchNumber", "")));
            if (StringUtils.isNotEmpty(lineSign)) {
                e.setDeliveryLineSign(lineSign);
                e.setDeliveryLineQtyCap(cap);
            }
            Object beginTimeVal = row.get("beginTime");
            if (beginTimeVal != null && StringUtils.isNotEmpty(String.valueOf(beginTimeVal))
                && !"null".equalsIgnoreCase(String.valueOf(beginTimeVal)))
            {
                e.setBeginTime(DateUtils.parseDate(beginTimeVal));
            }
            Object endTimeVal = row.get("endTime");
            if (endTimeVal != null && StringUtils.isNotEmpty(String.valueOf(endTimeVal))
                && !"null".equalsIgnoreCase(String.valueOf(endTimeVal)))
            {
                e.setEndTime(DateUtils.parseDate(endTimeVal));
            }
            entryList.add(e);
        }
        if (entryList.isEmpty()) {
            throw new ServiceException("配送单明细未匹配到本地耗材档案或各行可入数量已满，无法生成入库明细");
        }
        stkIoBill.setStkIoBillEntryList(entryList);
        List<String> remarkParts = new ArrayList<>();
        if (!missCodes.isEmpty()) {
            remarkParts.add("以下编码未匹配本地耗材档案并已跳过：" + missCodes.stream().distinct().collect(Collectors.joining(",")));
        }
        if (!exhaustedCodes.isEmpty()) {
            remarkParts.add("以下编码对应配送行可入数量已满并已跳过：" + exhaustedCodes.stream().distinct().collect(Collectors.joining(",")));
        }
        if (!remarkParts.isEmpty()) {
            stkIoBill.setRemark(String.join("；", remarkParts));
        }
        return stkIoBill;
    }

    /**
     * 修改入库单时补全前端未回传的配送行元数据，便于按行校验可入上限。
     */
    private void mergeDeliveryLineMetaFromDb(StkIoBill stkIoBill, List<StkIoBillEntry> entryList) {
        if (stkIoBill.getId() == null) {
            return;
        }
        StkIoBill db = stkIoBillMapper.selectStkIoBillById(stkIoBill.getId());
        if (db == null || db.getStkIoBillEntryList() == null) {
            return;
        }
        Map<Long, StkIoBillEntry> old = db.getStkIoBillEntryList().stream()
            .collect(Collectors.toMap(StkIoBillEntry::getId, e -> e, (a, b) -> a));
        for (StkIoBillEntry e : entryList) {
            if (e == null || e.getId() == null) {
                continue;
            }
            StkIoBillEntry o = old.get(e.getId());
            if (o == null) {
                continue;
            }
            if (StringUtils.isEmpty(e.getDeliveryLineSign()) && StringUtils.isNotEmpty(o.getDeliveryLineSign())) {
                e.setDeliveryLineSign(o.getDeliveryLineSign());
            }
            if (e.getDeliveryLineQtyCap() == null && o.getDeliveryLineQtyCap() != null) {
                e.setDeliveryLineQtyCap(o.getDeliveryLineQtyCap());
            }
        }
        if (StringUtils.isEmpty(stkIoBill.getRefBillNo()) && StringUtils.isNotEmpty(db.getRefBillNo())) {
            stkIoBill.setRefBillNo(db.getRefBillNo());
        }
    }

    /**
     * 校验引用同一配送单、同一拆分行签名的入库明细累计数量不超过上限（支持一单多次拆入）。
     */
    private void assertInboundDeliveryLineQtyWithinCap(StkIoBill bill, Long excludeBillId) {
        if (bill == null || bill.getBillType() == null || bill.getBillType() != 101) {
            return;
        }
        String deliveryNo = bill.getRefBillNo();
        if (StringUtils.isEmpty(deliveryNo)) {
            return;
        }
        List<StkIoBillEntry> entries = bill.getStkIoBillEntryList();
        if (entries == null || entries.isEmpty()) {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(bill.getTenantId())
            ? bill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        Map<String, BigDecimal> qtyByLine = new LinkedHashMap<>();
        Map<String, BigDecimal> capByLine = new LinkedHashMap<>();
        for (StkIoBillEntry e : entries) {
            if (e == null || (e.getDelFlag() != null && e.getDelFlag() == 1)) {
                continue;
            }
            String sign = e.getDeliveryLineSign();
            if (StringUtils.isEmpty(sign)) {
                continue;
            }
            BigDecimal q = e.getQty() != null ? e.getQty() : BigDecimal.ZERO;
            qtyByLine.merge(sign, q, BigDecimal::add);
            if (e.getDeliveryLineQtyCap() != null) {
                capByLine.merge(sign, e.getDeliveryLineQtyCap(), BigDecimal::max);
            }
        }
        if (qtyByLine.isEmpty()) {
            return;
        }
        String dn = deliveryNo.trim();
        for (Map.Entry<String, BigDecimal> en : qtyByLine.entrySet()) {
            String sign = en.getKey();
            BigDecimal requestSum = en.getValue();
            StkDeliveryLineCap capRow = stkDeliveryLineCapMapper.selectByUk(tenantId, dn, sign);
            BigDecimal cap = capRow != null && capRow.getQtyCap() != null ? capRow.getQtyCap() : capByLine.get(sign);
            if (cap == null) {
                continue;
            }
            BigDecimal used = stkIoBillMapper.sumInboundQtyByDeliveryLine(tenantId, dn, sign, excludeBillId);
            if (used == null) {
                used = BigDecimal.ZERO;
            }
            if (used.add(requestSum).compareTo(cap) > 0) {
                throw new ServiceException(String.format(
                    "配送单「%s」存在拆分行已超过可入上限：其他单已占 %s，本单合计 %s，上限 %s",
                    dn, used.toPlainString(), requestSum.toPlainString(), cap.toPlainString()));
            }
        }
    }

    private String fetchDeliveryXml(String deliveryNo) {
        try {
            String url = buildInterfaceBaseUrl() + "/api/spd/delivery/download";
            String param = "deliveryNo=" + URLEncoder.encode(deliveryNo, "UTF-8");
            String tenantId = StringUtils.isNotEmpty(SecurityUtils.getCustomerId())
                ? SecurityUtils.getCustomerId() : SecurityUtils.requiredScopedTenantIdForSql();
            if (StringUtils.isNotEmpty(tenantId)) {
                param += "&spdTenantId=" + URLEncoder.encode(tenantId.trim(), "UTF-8");
            }
            String xml = HttpUtils.sendGet(url, param, "UTF-8");
            if (StringUtils.isEmpty(xml) || !xml.contains("<LIST>")) {
                throw new ServiceException("未获取到有效配送单明细数据：" + deliveryNo);
            }
            return xml;
        } catch (Exception e) {
            throw new ServiceException("获取配送单明细失败：" + e.getMessage());
        }
    }

    private String buildInterfaceBaseUrl()
    {
        String ip = StringUtils.trim(sysConfigService.selectConfigByKey("spd.interface.ip"));
        String port = StringUtils.trim(sysConfigService.selectConfigByKey("spd.interface.port"));
        if (StringUtils.isEmpty(ip)) {
            ip = DEFAULT_INTERFACE_IP;
        }
        if (!port.matches("\\d{1,5}")) {
            port = DEFAULT_INTERFACE_PORT;
        }
        int portNum = Integer.parseInt(port);
        if (portNum < 1 || portNum > 65535) {
            port = DEFAULT_INTERFACE_PORT;
        }
        return "http://" + ip + ":" + port;
    }

    private static Document parseDeliveryXmlDocument(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setExpandEntityReferences(false);
            factory.setNamespaceAware(false);
            return factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new ServiceException("解析配送单数据失败：" + e.getMessage());
        }
    }

    /**
     * 从配送单 XML 的 {@code HEADER} 或首行 {@code LIST} 提取仓库/供应商/科室引用快照。
     */
    private static Map<String, String> extractDeliveryRefMeta(Document doc) {
        Map<String, String> m = new LinkedHashMap<>();
        if (doc == null) {
            return m;
        }
        NodeList headers = doc.getElementsByTagName("HEADER");
        Element scope = headers.getLength() > 0 ? (Element) headers.item(0) : null;
        if (scope == null) {
            NodeList lists = doc.getElementsByTagName("LIST");
            if (lists.getLength() > 0) {
                scope = (Element) lists.item(0);
            }
        }
        if (scope == null) {
            return m;
        }
        putXmlChildText(scope, m, "SRC_WH_ID");
        putXmlChildText(scope, m, "SRC_WH_NAME");
        putXmlChildText(scope, m, "SRC_SUP_ID");
        putXmlChildText(scope, m, "SRC_SUP_NAME");
        putXmlChildText(scope, m, "SRC_DEPT_ID");
        putXmlChildText(scope, m, "SRC_DEPT_NAME");
        return m;
    }

    private static void putXmlChildText(Element parent, Map<String, String> out, String tag) {
        NodeList nl = parent.getElementsByTagName(tag);
        if (nl == null || nl.getLength() == 0 || nl.item(0) == null) {
            return;
        }
        String t = nl.item(0).getTextContent();
        if (t == null) {
            return;
        }
        t = t.trim();
        if (!t.isEmpty()) {
            out.put(tag, t);
        }
    }

    private void applyDeliveryRefMetaToInboundHeader(StkIoBill bill, Map<String, String> ref) {
        if (bill == null || ref == null || ref.isEmpty()) {
            return;
        }
        bill.setDeliveryRefWarehouseId(trimToNull(ref.get("SRC_WH_ID")));
        bill.setDeliveryRefWarehouseName(trimToNull(ref.get("SRC_WH_NAME")));
        bill.setDeliveryRefSupplierId(trimToNull(ref.get("SRC_SUP_ID")));
        bill.setDeliveryRefSupplierName(trimToNull(ref.get("SRC_SUP_NAME")));
        bill.setDeliveryRefDeptId(trimToNull(ref.get("SRC_DEPT_ID")));
        bill.setDeliveryRefDeptName(trimToNull(ref.get("SRC_DEPT_NAME")));
        Long wid = parseLongSafe(ref.get("SRC_WH_ID"));
        if (wid != null) {
            bill.setWarehouseId(wid);
        }
        Long sid = parseLongSafe(ref.get("SRC_SUP_ID"));
        if (sid != null) {
            bill.setSupplerId(sid);
        }
        Long did = parseLongSafe(ref.get("SRC_DEPT_ID"));
        if (did != null) {
            bill.setDepartmentId(did);
        }
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private List<Map<String, Object>> parseDeliveryXmlAndGroup(Document doc) {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            NodeList rows = doc.getElementsByTagName("LIST");
            Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
            for (int i = 0; i < rows.getLength(); i++) {
                Element row = (Element) rows.item(i);
                String code = xmlTagValue(row, "CODE");
                if (StringUtils.isEmpty(code)) {
                    continue;
                }
                BigDecimal qty = toBigDecimal(xmlTagValue(row, "SL"));
                BigDecimal unitPrice = toBigDecimal(xmlTagValue(row, "DJ"));
                String batchNumber = xmlTagValue(row, "PH");
                String endTime = xmlTagValue(row, "YXQ");
                String beginTime = xmlTagValue(row, "SCRQ");
                String orderDetailId = xmlTagValue(row, "SCM_ORDER_DETAIL_ID");
                String spdEntryId = xmlTagValue(row, "SPD_ENTRY_ID");
                String scmDetailId = xmlTagValue(row, "SCM_DETAIL_ID");
                String key;
                if (StringUtils.isNotEmpty(orderDetailId)) {
                    key = "od:" + orderDetailId + "|" + batchNumber + "|" + endTime + "|" + beginTime;
                } else if (StringUtils.isNotEmpty(spdEntryId)) {
                    key = "se:" + spdEntryId + "|" + batchNumber + "|" + endTime + "|" + beginTime;
                } else if (StringUtils.isNotEmpty(scmDetailId)) {
                    key = "dd:" + scmDetailId + "|" + batchNumber + "|" + endTime + "|" + beginTime;
                } else {
                    key = code + "|" + unitPrice.toPlainString() + "|" + batchNumber + "|" + endTime + "|" + beginTime;
                }
                Map<String, Object> agg = grouped.get(key);
                if (agg == null) {
                    agg = new HashMap<>();
                    agg.put("lineSign", key);
                    agg.put("code", code);
                    agg.put("qty", BigDecimal.ZERO);
                    agg.put("unitPrice", unitPrice);
                    agg.put("batchNumber", batchNumber);
                    agg.put("endTime", endTime);
                    agg.put("beginTime", beginTime);
                    grouped.put(key, agg);
                }
                BigDecimal sum = toBigDecimal(agg.get("qty")).add(qty);
                agg.put("qty", sum);
            }
            result.addAll(grouped.values());
            return result;
        } catch (Exception e) {
            throw new ServiceException("解析配送单数据失败：" + e.getMessage());
        }
    }

    private static String xmlTagValue(Element row, String tagName) {
        NodeList nodes = row.getElementsByTagName(tagName);
        if (nodes == null || nodes.getLength() == 0 || nodes.item(0) == null) {
            return "";
        }
        String val = nodes.item(0).getTextContent();
        return val == null ? "" : val.trim();
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        String txt = String.valueOf(value).trim();
        if (txt.isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(txt);
        } catch (Exception ignore) {
            return BigDecimal.ZERO;
        }
    }

    @Override
    public StkIoBill createThEntriesByRkApply(String rkApplyId) {
        StkIoBill rkBill = this.selectStkIoBillById(Long.valueOf(rkApplyId));
        if (rkBill == null) {
            throw new ServiceException(String.format("入库单ID：%s，不存在!", rkApplyId));
        }
        if (rkBill.getBillStatus() != 2) {
            throw new ServiceException(String.format("入库单ID：%s，未审核，不能生成退货单!", rkApplyId));
        }

        List<StkIoBillEntry> list = rkBill.getStkIoBillEntryList();
        if (list == null || list.size() == 0) {
            throw new ServiceException(String.format("入库单ID：%s，明细不存在!", rkApplyId));
        }
        String tenantId = StringUtils.isNotEmpty(rkBill.getTenantId()) ? rkBill.getTenantId() : SecurityUtils.getCustomerId();
        Map<String, BigDecimal> usedMap = hcDocBillRefService.sumRefQtyBySrcBillIdAndRefType(tenantId,
            String.valueOf(rkBill.getId()), HcDocBillRefType.RK_TO_TH);

        java.util.LinkedHashSet<Long> rkSupSet = new java.util.LinkedHashSet<>();
        for (StkIoBillEntry x : list) {
            if (x == null || (x.getDelFlag() != null && x.getDelFlag() == 1)) {
                continue;
            }
            Long sid = parseSupplerIdString(x.getSupplerId());
            if (sid != null) {
                rkSupSet.add(sid);
            }
        }
        if (rkSupSet.size() > 1) {
            throw new ServiceException("入库单明细供应商不唯一，不能生成退货单");
        }

        StkIoBill thBill = new StkIoBill();
        thBill.setWarehouseId(rkBill.getWarehouseId());
        thBill.setDepartmentId(rkBill.getDepartmentId());
        if (rkSupSet.size() == 1) {
            thBill.setSupplerId(rkSupSet.iterator().next());
        } else {
            thBill.setSupplerId(rkBill.getSupplerId());
        }
        // 前端引用后有明细会只读展示供应商名，依赖嵌套 supplier.name
        if (rkBill.getSupplier() != null) {
            thBill.setSupplier(rkBill.getSupplier());
        }
        thBill.setBillType(301);
        thBill.setRefBillNo(rkBill.getBillNo());
        List<StkIoBillEntry> entryList = new ArrayList<>();
        List<HcDocBillRef> docRefList = new ArrayList<>();
        int rkLine = 0;
        boolean anyRefable = false;
        boolean skippedNoStock = false;
        for (StkIoBillEntry srcEntry : list) {
            rkLine++;
            if (srcEntry == null || (srcEntry.getDelFlag() != null && srcEntry.getDelFlag() == 1)) {
                continue;
            }
            if (srcEntry.getId() == null) {
                continue;
            }
            BigDecimal rawQty = srcEntry.getQty() != null ? srcEntry.getQty() : BigDecimal.ZERO;
            BigDecimal lineQty = srcEntry.effectiveQtyAfterVoid();
            BigDecimal used = usedMap.getOrDefault(String.valueOf(srcEntry.getId()), BigDecimal.ZERO);
            BigDecimal refable = lineQty.subtract(used);
            if (refable.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            anyRefable = true;
            StkIoBillEntry thEntry = new StkIoBillEntry();
            thEntry.setMaterialId(srcEntry.getMaterialId());
            thEntry.setQty(refable);
            thEntry.setUnitPrice(srcEntry.getUnitPrice());
            if (srcEntry.getUnitPrice() != null) {
                thEntry.setAmt(srcEntry.getUnitPrice().multiply(refable).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else if (srcEntry.getAmt() != null && rawQty.compareTo(BigDecimal.ZERO) > 0) {
                thEntry.setAmt(srcEntry.getAmt().multiply(refable).divide(rawQty, MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else {
                thEntry.setAmt(BigDecimal.ZERO);
            }
            thEntry.setBatchNo(srcEntry.getBatchNo());
            thEntry.setBatchNumber(srcEntry.getBatchNumber());
            thEntry.setBeginTime(srcEntry.getBeginTime());
            thEntry.setEndTime(srcEntry.getEndTime());
            thEntry.setSupplerId(srcEntry.getSupplerId());
            if (srcEntry.getMaterialId() != null) {
                FdMaterial material = fdMaterialMapper.selectFdMaterialById(srcEntry.getMaterialId());
                thEntry.setMaterial(material);
            }
            copyInboundRefDisplayFromRkLine(srcEntry, thEntry);
            if (!finalizeRefWarehouseOutboundLine(thBill, srcEntry, thEntry)) {
                skippedNoStock = true;
                continue;
            }
            entryList.add(thEntry);
            docRefList.add(newSrcDocRef(HcDocBillRefType.RK_TO_TH, "101", rkBill, srcEntry, rkLine));
        }
        if (entryList.isEmpty()) {
            if (skippedNoStock && anyRefable) {
                throw new ServiceException("该入库单对应仓库库存已为0，无法再引用退货（可能已出完或已由其它单据出库）");
            }
            throw new ServiceException("该入库单已全部被引用或无可再引用的数量");
        }
        thBill.setStkIoBillEntryList(entryList);
        thBill.setDocRefList(docRefList);
        syncBillHeaderSupplerFromUniformEntries(thBill);
        fillBillSupplierSnapshot(thBill);
        syncBillTotalAmountFromEntries(thBill);
        return thBill;
    }

    @Override
    public StkIoBill createTkEntriesByCkApply(String ckApplyId) {
        StkIoBill ckBill = this.selectStkIoBillById(Long.valueOf(ckApplyId));
        if (ckBill == null) {
            throw new ServiceException(String.format("出库单ID：%s，不存在!", ckApplyId));
        }
        if (ckBill.getBillStatus() != 2) {
            throw new ServiceException(String.format("出库单ID：%s，未审核，不能生成退库单!", ckApplyId));
        }

        List<StkIoBillEntry> list = ckBill.getStkIoBillEntryList();
        if (list == null || list.size() == 0) {
            throw new ServiceException(String.format("出库单ID：%s，明细不存在!", ckApplyId));
        }

        String tenantId = StringUtils.isNotEmpty(ckBill.getTenantId()) ? ckBill.getTenantId() : SecurityUtils.getCustomerId();
        Map<String, BigDecimal> usedMap = hcDocBillRefService.sumRefQtyBySrcBillIdAndRefType(tenantId,
            String.valueOf(ckBill.getId()), HcDocBillRefType.CK_TO_TK);

        StkIoBill tkBill = new StkIoBill();
        tkBill.setWarehouseId(ckBill.getWarehouseId());
        tkBill.setDepartmentId(ckBill.getDepartmentId());
        tkBill.setBillType(401);
        tkBill.setRefBillNo(ckBill.getBillNo());
        List<StkIoBillEntry> entryList = new ArrayList<>();
        List<HcDocBillRef> docRefList = new ArrayList<>();
        int ckLine = 0;
        for (StkIoBillEntry srcEntry : list) {
            ckLine++;
            if (srcEntry == null || (srcEntry.getDelFlag() != null && srcEntry.getDelFlag() == 1)) {
                continue;
            }
            if (srcEntry.getId() == null) {
                continue;
            }
            BigDecimal rawQty = srcEntry.getQty() != null ? srcEntry.getQty() : BigDecimal.ZERO;
            BigDecimal lineQty = srcEntry.effectiveQtyAfterVoid();
            BigDecimal used = usedMap.getOrDefault(String.valueOf(srcEntry.getId()), BigDecimal.ZERO);
            BigDecimal refable = lineQty.subtract(used);
            if (refable.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            StkIoBillEntry tkEntry = new StkIoBillEntry();
            tkEntry.setMaterialId(srcEntry.getMaterialId());
            tkEntry.setQty(refable);
            tkEntry.setUnitPrice(srcEntry.getUnitPrice());
            if (srcEntry.getUnitPrice() != null) {
                tkEntry.setAmt(srcEntry.getUnitPrice().multiply(refable).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else if (srcEntry.getAmt() != null && rawQty.compareTo(BigDecimal.ZERO) > 0) {
                tkEntry.setAmt(srcEntry.getAmt().multiply(refable).divide(rawQty, MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else {
                tkEntry.setAmt(BigDecimal.ZERO);
            }
            tkEntry.setBatchNo(srcEntry.getBatchNo());
            tkEntry.setBatchNumber(srcEntry.getBatchNumber());
            tkEntry.setBeginTime(srcEntry.getBeginTime());
            tkEntry.setEndTime(srcEntry.getEndTime());
            tkEntry.setWarehouseId(srcEntry.getWarehouseId() != null ? srcEntry.getWarehouseId() : ckBill.getWarehouseId());
            tkEntry.setStkInventoryId(srcEntry.getStkInventoryId());
            tkEntry.setDepInventoryId(srcEntry.getDepInventoryId());
            tkEntry.setKcNo(srcEntry.getDepInventoryId() != null ? srcEntry.getDepInventoryId() : srcEntry.getKcNo());
            tkEntry.setSupplerId(srcEntry.getSupplerId());
            tkEntry.setMainBarcode(srcEntry.getMainBarcode());
            tkEntry.setSubBarcode(srcEntry.getSubBarcode());
            if (srcEntry.getMaterialId() != null) {
                FdMaterial material = fdMaterialMapper.selectFdMaterialById(srcEntry.getMaterialId());
                tkEntry.setMaterial(material);
            }
            entryList.add(tkEntry);
            docRefList.add(newSrcDocRef(HcDocBillRefType.CK_TO_TK, "201", ckBill, srcEntry, ckLine));
        }
        if (entryList.isEmpty()) {
            throw new ServiceException("该出库单已全部被引用或无可再引用的数量");
        }
        tkBill.setStkIoBillEntryList(entryList);
        tkBill.setDocRefList(docRefList);
        syncBillHeaderSupplerFromUniformEntries(tkBill);
        return tkBill;
    }


    @Override
    public StkIoBill createThEntriesByTkApply(String tkApplyId) {
        StkIoBill tkBill = this.selectStkIoBillById(Long.valueOf(tkApplyId));
        if (tkBill == null) {
            throw new ServiceException(String.format("科室退库单ID：%s，不存在!", tkApplyId));
        }
        if (tkBill.getBillStatus() != 2) {
            throw new ServiceException(String.format("科室退库单ID：%s，未审核，不能生成退货单!", tkApplyId));
        }

        List<StkIoBillEntry> list = tkBill.getStkIoBillEntryList();
        if (list == null || list.size() == 0) {
            throw new ServiceException(String.format("科室退库单ID：%s，明细不存在!", tkApplyId));
        }
        String tenantId = StringUtils.isNotEmpty(tkBill.getTenantId()) ? tkBill.getTenantId() : SecurityUtils.getCustomerId();
        Map<String, BigDecimal> usedMap = hcDocBillRefService.sumRefQtyBySrcBillIdAndRefType(tenantId,
            String.valueOf(tkBill.getId()), HcDocBillRefType.TK_TO_TH);

        java.util.LinkedHashSet<Long> supSet = new java.util.LinkedHashSet<>();
        for (StkIoBillEntry x : list) {
            if (x == null || (x.getDelFlag() != null && x.getDelFlag() == 1)) {
                continue;
            }
            Long sid = parseSupplerIdString(x.getSupplerId());
            if (sid != null) {
                supSet.add(sid);
            }
        }
        if (supSet.size() > 1) {
            throw new ServiceException("科室退库单明细供应商不唯一，不能生成退货单");
        }

        StkIoBill thBill = new StkIoBill();
        thBill.setWarehouseId(tkBill.getWarehouseId());
        if (supSet.size() == 1) {
            thBill.setSupplerId(supSet.iterator().next());
        } else {
            thBill.setSupplerId(tkBill.getSupplerId());
        }
        thBill.setBillType(301);
        thBill.setRefBillNo(tkBill.getBillNo());
        List<StkIoBillEntry> entryList = new ArrayList<>();
        List<HcDocBillRef> docRefList = new ArrayList<>();
        int tkLine = 0;
        boolean anyRefable = false;
        boolean skippedNoStock = false;
        for (StkIoBillEntry srcEntry : list) {
            tkLine++;
            if (srcEntry == null || (srcEntry.getDelFlag() != null && srcEntry.getDelFlag() == 1)) {
                continue;
            }
            if (srcEntry.getId() == null) {
                continue;
            }
            BigDecimal rawQty = srcEntry.getQty() != null ? srcEntry.getQty() : BigDecimal.ZERO;
            BigDecimal lineQty = srcEntry.effectiveQtyAfterVoid();
            BigDecimal used = usedMap.getOrDefault(String.valueOf(srcEntry.getId()), BigDecimal.ZERO);
            BigDecimal refable = lineQty.subtract(used);
            if (refable.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            anyRefable = true;
            StkIoBillEntry thEntry = new StkIoBillEntry();
            thEntry.setMaterialId(srcEntry.getMaterialId());
            thEntry.setQty(refable);
            thEntry.setUnitPrice(srcEntry.getUnitPrice());
            if (srcEntry.getUnitPrice() != null) {
                thEntry.setAmt(srcEntry.getUnitPrice().multiply(refable).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else if (srcEntry.getAmt() != null && rawQty.compareTo(BigDecimal.ZERO) > 0) {
                thEntry.setAmt(srcEntry.getAmt().multiply(refable).divide(rawQty, MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else {
                thEntry.setAmt(BigDecimal.ZERO);
            }
            thEntry.setBatchNo(srcEntry.getBatchNo());
            thEntry.setBatchNumber(srcEntry.getBatchNumber());
            thEntry.setBeginTime(srcEntry.getBeginTime());
            thEntry.setEndTime(srcEntry.getEndTime());
            thEntry.setSupplerId(srcEntry.getSupplerId());
            if (srcEntry.getMaterialId() != null) {
                FdMaterial material = fdMaterialMapper.selectFdMaterialById(srcEntry.getMaterialId());
                thEntry.setMaterial(material);
            }
            copyTkReturnRefDisplayFromTkLine(srcEntry, thEntry);
            if (!finalizeRefWarehouseOutboundLine(thBill, srcEntry, thEntry)) {
                skippedNoStock = true;
                continue;
            }
            entryList.add(thEntry);
            docRefList.add(newSrcDocRef(HcDocBillRefType.TK_TO_TH, "401", tkBill, srcEntry, tkLine));
        }
        if (entryList.isEmpty()) {
            if (skippedNoStock && anyRefable) {
                throw new ServiceException("该退库单对应仓库库存已为0，无法再引用退货");
            }
            throw new ServiceException("该科室退库单已全部被引用或无可再引用的数量");
        }
        thBill.setStkIoBillEntryList(entryList);
        thBill.setDocRefList(docRefList);
        syncBillHeaderSupplerFromUniformEntries(thBill);
        fillBillSupplierSnapshot(thBill);
        syncBillTotalAmountFromEntries(thBill);
        return thBill;
    }

    /**
     * 查询结算明细：根据供应商、日期范围、仓库结算类型查询出库明细
     */
    @Override
    public List<StkIoBillEntry> selectSettlementDetails(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectSettlementDetails(stkIoBill);
    }

    /**
     * 批量确认收货
     * @param ids 出库单ID列表（逗号分隔）
     * @param confirmBy 确认人
     * @return 结果
     */
    @Override
    @Transactional
    public int confirmReceipt(String ids, String confirmBy) {
        if (StringUtils.isEmpty(ids)) {
            throw new ServiceException("请选择要确认的出库单");
        }

        // 操作人权限：必须拥有单据所属科室权限（管理员放开）
        Long operatorUserId = SecurityUtils.getUserId();
        String customerId = SecurityUtils.getCustomerId();
        // 确认人字段以当前登录人为准，避免前端/调用方伪造
        confirmBy = SecurityUtils.getUserIdStr();
        Set<Long> permittedDeptIdSet = null;
        List<Long> deptIds = tenantScopeService.resolveDepartmentScope(operatorUserId, customerId);
        // null 表示机构管理员/不限制；空集合表示无权限
        if (deptIds != null) {
            if (deptIds.isEmpty()) {
                throw new ServiceException("未配置科室权限，无法进行收货确认");
            }
            permittedDeptIdSet = new HashSet<>(deptIds);
        }

        String[] idArray = ids.split(",");
        int successCount = 0;
        for (String idStr : idArray) {
            Long id = Long.parseLong(idStr.trim());
            StkIoBill stkIoBill = stkIoBillMapper.selectStkIoBillById(id);
            if (stkIoBill == null) {
                continue;
            }
            if (permittedDeptIdSet != null) {
                Long depId = stkIoBill.getDepartmentId();
                if (depId == null || !permittedDeptIdSet.contains(depId)) {
                    throw new ServiceException(String.format("无权确认该科室单据：出库单号=%s", stkIoBill.getBillNo()));
                }
            }
            if (tryApplyOutboundReceiptConfirmation(stkIoBill, confirmBy)) {
                successCount++;
            }
        }
        return successCount;
    }

    /**
     * 出库单收货确认核心逻辑（与 confirmReceipt 单条处理一致）。
     * 审核通过后自动确认场景不校验科室数据权限，仍走同一业务校验与科室流水。
     *
     * @param confirmBy 确认人（科室流水 create_by；衡水三院/枣强中医院自动确认时为审核人 auditBy）
     * @return 是否完成确认（未满足条件已确认则跳过返回 false）
     */
    private boolean tryApplyOutboundReceiptConfirmation(StkIoBill stkIoBill, String confirmBy) {
        if (stkIoBill == null) {
            return false;
        }
        if (stkIoBill.getBillStatus() == null || stkIoBill.getBillStatus() != 2) {
            return false;
        }
        if (stkIoBill.getBillType() == null || stkIoBill.getBillType() != 201) {
            return false;
        }
        if (stkIoBill.getReceiptConfirmStatus() != null && stkIoBill.getReceiptConfirmStatus() == 1) {
            return false;
        }

        // 收货确认：科室库存在出库审核时已插入(未确认)，此处仅将对应科室库存更新为已确认并插科室流水；绝不再次 insert 科室库存（避免双倍库存）
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        String billTenantId = StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId();
        if (stkIoBillEntryList != null && !stkIoBillEntryList.isEmpty()) {
            for (StkIoBillEntry entry : stkIoBillEntryList) {
                if (entry == null) {
                    continue;
                }
                Long depId;
                StkDepInventory stkDepInventory = null;
                Long depLookupKey = entry.resolveDepInventoryKeyForDepOps();
                if (depLookupKey != null) {
                    stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryById(depLookupKey);
                    if (stkDepInventory != null
                            && (!Objects.equals(stkIoBill.getId(), stkDepInventory.getBillId())
                            || !Objects.equals(entry.getId(), stkDepInventory.getBillEntryId()))) {
                        stkDepInventory = null;
                    }
                }
                if (stkDepInventory == null && stkIoBill.getId() != null && entry.getId() != null) {
                    stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryByBillEntry(stkIoBill.getId(), entry.getId(), billTenantId);
                }
                if (stkDepInventory == null) {
                    throw new ServiceException(String.format(
                            "收货确认失败：出库单「%s」未找到明细对应的科室库存（出库审核应已生成、未确认）。批次：%s，请检查出库是否已审核或联系管理员。",
                            stkIoBill.getBillNo(), entry.getBatchNo() != null ? entry.getBatchNo() : "-"));
                }
                // 校验科室库存记录是否确属当前出库单及当前明细，避免收货确认改错明细
                if (!Objects.equals(stkIoBill.getId(), stkDepInventory.getBillId()) || !Objects.equals(entry.getId(), stkDepInventory.getBillEntryId())) {
                    throw new ServiceException(String.format("收货确认数据异常：科室库存id=%s 与出库单id=%s、明细id=%s 不一致（bill_id=%s, bill_entry_id=%s），请勿继续操作。",
                            stkDepInventory.getId(), stkIoBill.getId(), entry.getId(),
                            stkDepInventory.getBillId(), stkDepInventory.getBillEntryId()));
                }
                if (!Objects.equals(entry.getMaterialId(), stkDepInventory.getMaterialId())
                        || (entry.getQty() != null && stkDepInventory.getQty() != null && entry.getQty().compareTo(stkDepInventory.getQty()) != 0)
                        || (entry.getQty() == null ^ (stkDepInventory.getQty() == null))
                        || !Objects.equals(entry.getBatchNo(), stkDepInventory.getBatchNo())) {
                    throw new ServiceException(String.format("收货确认数据异常：科室库存id=%s 与出库单明细耗材/数量/批次号不一致，请勿继续操作。", stkDepInventory.getId()));
                }
                if (stkDepInventory.getReceiptConfirmStatus() != null && stkDepInventory.getReceiptConfirmStatus() == 1) {
                    depId = stkDepInventory.getId();
                } else {
                    stkDepInventory.setReceiptConfirmStatus(1);
                    stkDepInventoryMapper.updateStkDepInventory(stkDepInventory);
                    depId = stkDepInventory.getId();
                }
                // 明细科室库存主键未反写时补写（kc_no 同步为兼容镜像）
                if (entry.getId() != null && (entry.getDepInventoryId() == null || !entry.getDepInventoryId().equals(depId))) {
                    stkIoBillMapper.updateStkIoBillEntryDepInventoryRef(entry.getId(), depId);
                }
                StkInventory inventory = null;
                String batchNo = entry.getBatchNo();
                Long warehouseId = stkIoBill.getWarehouseId();
                if (warehouseId != null) {
                    inventory = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(batchNo, warehouseId);
                }
                if (inventory == null) {
                    inventory = stkInventoryMapper.selectStkInventoryOne(batchNo);
                }
                // 历史数据科室库存未写 kc_no 时补写为来源仓库库存 id
                if (stkDepInventory.getKcNo() == null && inventory != null && inventory.getId() != null) {
                    stkDepInventory.setKcNo(inventory.getId());
                    stkDepInventoryMapper.updateStkDepInventory(stkDepInventory);
                }
                HcKsFlow ksFlow = new HcKsFlow();
                ksFlow.setBillId(stkIoBill.getId());
                ksFlow.setEntryId(entry.getId());
                ksFlow.setDepartmentId(stkIoBill.getDepartmentId());
                ksFlow.setWarehouseId(stkIoBill.getWarehouseId());
                ksFlow.setMaterialId(entry.getMaterialId());
                ksFlow.setBatchNo(entry.getBatchNo());
                ksFlow.setBatchNumber(entry.getBatchNumber());
                if (inventory != null) {
                    ksFlow.setBatchId(inventory.getBatchId());
                }
                ksFlow.setQty(entry.getQty());
                ksFlow.setUnitPrice(entry.getUnitPrice());
                ksFlow.setAmt(entry.getAmt());
                ksFlow.setBeginTime(entry.getBeginTime());
                ksFlow.setEndTime(entry.getEndTime());
                Long ksSupplierId = resolveStockFlowSupplierId(stkIoBill, entry, inventory);
                ksFlow.setSupplierId(ksSupplierId != null ? String.valueOf(ksSupplierId) : null);
                ksFlow.setFactoryId(resolveFactoryId(inventory));
                if (inventory != null) {
                    ksFlow.setMainBarcode(inventory.getMainBarcode());
                    ksFlow.setSubBarcode(inventory.getSubBarcode());
                }
                ksFlow.setKcNo(depId);
                ksFlow.setLx("CK");
                ksFlow.setOriginBusinessType("出库结算");
                ksFlow.setFlowTime(new Date());
                ksFlow.setDelFlag(0);
                ksFlow.setCreateTime(new Date());
                ksFlow.setCreateBy(confirmBy);
                if (StringUtils.isEmpty(ksFlow.getTenantId())) ksFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                InventoryMaterialSnapshotHelper.enrichHcKsFlowAfterStkIo(ksFlow, stkIoBill, entry, warehouseId, stkIoBill.getDepartmentId(), fdMaterialMapper);
                hcKsFlowMapper.insertHcKsFlow(ksFlow);
            }
        }

        stkIoBill.setReceiptConfirmStatus(1); // 已确认
        stkIoBill.setUpdateBy(confirmBy);
        stkIoBill.setUpdateTime(new Date());
        return stkIoBillMapper.updateStkIoBill(stkIoBill) > 0;
    }

    @Override
    public void exportOutWarehouseGroupedByBill(StkIoBill q, HttpServletResponse response) throws IOException
    {
        if (q == null)
        {
            q = new StkIoBill();
        }
        if (StringUtils.isEmpty(q.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId()))
        {
            q.setTenantId(SecurityUtils.getCustomerId());
        }
        List<Long> billIds = null;
        if (StringUtils.isNotEmpty(q.getExportBillIds()))
        {
            billIds = new ArrayList<>();
            for (String s : q.getExportBillIds().split(","))
            {
                if (s == null)
                {
                    continue;
                }
                s = s.trim();
                if (s.isEmpty())
                {
                    continue;
                }
                try
                {
                    billIds.add(Long.parseLong(s));
                }
                catch (NumberFormatException ignored)
                {
                }
            }
            if (billIds.isEmpty())
            {
                billIds = null;
            }
        }
        List<StkOutBillExportFlatRow> rows = stkIoBillMapper.selectOutBillGroupedExportRows(q, billIds);
        LinkedHashMap<Long, List<StkOutBillExportFlatRow>> byBill = new LinkedHashMap<>();
        for (StkOutBillExportFlatRow r : rows)
        {
            if (r.getBillId() == null)
            {
                continue;
            }
            byBill.computeIfAbsent(r.getBillId(), k -> new ArrayList<>()).add(r);
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat fnFmt = new SimpleDateFormat("yyyyMMddHHmmss");
        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet("拣货单导出");

        String hospitalName = resolveHospitalNameForExport(q);
        String mainTitleText = buildPickListMainTitle(q, hospitalName);

        Font fontBold = wb.createFont();
        fontBold.setBold(true);
        fontBold.setFontHeightInPoints((short) 11);

        Font bigTitleFont = wb.createFont();
        bigTitleFont.setBold(true);
        bigTitleFont.setFontHeightInPoints((short) 16);

        CellStyle bigTitleStyle = wb.createCellStyle();
        bigTitleStyle.setFont(bigTitleFont);
        bigTitleStyle.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
        bigTitleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        setThinBorderAround(bigTitleStyle);
        bigTitleStyle.setAlignment(HorizontalAlignment.CENTER);
        bigTitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        bigTitleStyle.setWrapText(true);

        CellStyle billMergedInfoStyle = wb.createCellStyle();
        billMergedInfoStyle.setFont(fontBold);
        billMergedInfoStyle.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        billMergedInfoStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        setThinBorderAround(billMergedInfoStyle);
        billMergedInfoStyle.setAlignment(HorizontalAlignment.LEFT);
        billMergedInfoStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        billMergedInfoStyle.setWrapText(true);

        CellStyle detailHeadStyle = wb.createCellStyle();
        detailHeadStyle.setFont(fontBold);
        detailHeadStyle.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
        detailHeadStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        setThinBorderAround(detailHeadStyle);
        detailHeadStyle.setAlignment(HorizontalAlignment.CENTER);
        detailHeadStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        CellStyle dataTextStyle = wb.createCellStyle();
        setThinBorderAround(dataTextStyle);
        dataTextStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        dataTextStyle.setWrapText(true);

        CellStyle dataNumStyle = wb.createCellStyle();
        setThinBorderAround(dataNumStyle);
        dataNumStyle.setAlignment(HorizontalAlignment.RIGHT);
        dataNumStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        org.apache.poi.ss.usermodel.DataFormat df = wb.createDataFormat();
        dataNumStyle.setDataFormat(df.getFormat("#,##0.######"));

        CellStyle subtotalTextStyle = wb.createCellStyle();
        subtotalTextStyle.cloneStyleFrom(dataTextStyle);
        subtotalTextStyle.setFont(fontBold);
        subtotalTextStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        subtotalTextStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        subtotalTextStyle.setAlignment(HorizontalAlignment.LEFT);

        CellStyle subtotalNumStyle = wb.createCellStyle();
        subtotalNumStyle.cloneStyleFrom(dataNumStyle);
        subtotalNumStyle.setFont(fontBold);
        subtotalNumStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        subtotalNumStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle emptyMsgStyle = wb.createCellStyle();
        Font fMsg = wb.createFont();
        fMsg.setBold(true);
        fMsg.setFontHeightInPoints((short) 12);
        emptyMsgStyle.setFont(fMsg);
        emptyMsgStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        emptyMsgStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        emptyMsgStyle.setAlignment(HorizontalAlignment.CENTER);

        final int lastCol = 8;
        DataFormatter dataFormatter = new DataFormatter();
        BigDecimal grandTotalQty = BigDecimal.ZERO;
        BigDecimal grandTotalAmt = BigDecimal.ZERO;

        int rowNum = 0;
        if (byBill.isEmpty())
        {
            sheet.setColumnWidth(0, 18 * 256);
            sheet.setColumnWidth(1, 14 * 256);
            sheet.setColumnWidth(2, 12 * 256);
            sheet.setColumnWidth(3, 8 * 256);
            sheet.setColumnWidth(4, 10 * 256);
            sheet.setColumnWidth(5, 10 * 256);
            sheet.setColumnWidth(6, 12 * 256);
            sheet.setColumnWidth(7, 14 * 256);
            sheet.setColumnWidth(8, 12 * 256);
            Row r0 = sheet.createRow(rowNum++);
            Cell c0 = r0.createCell(0);
            c0.setCellValue(mainTitleText);
            c0.setCellStyle(bigTitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, lastCol));
            r0.setHeightInPoints(estimateMergedRowHeightPoints(mainTitleText, sheet, 0, lastCol, 16));
            Row r1 = sheet.createRow(rowNum++);
            Cell c1a = r1.createCell(0);
            c1a.setCellValue("无符合条件的出库单或明细数据");
            c1a.setCellStyle(emptyMsgStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, lastCol));
            r1.setHeightInPoints(24);
        }
        else
        {
            sheet.setColumnWidth(0, 18 * 256);
            sheet.setColumnWidth(1, 14 * 256);
            sheet.setColumnWidth(2, 12 * 256);
            sheet.setColumnWidth(3, 8 * 256);
            sheet.setColumnWidth(4, 10 * 256);
            sheet.setColumnWidth(5, 10 * 256);
            sheet.setColumnWidth(6, 12 * 256);
            sheet.setColumnWidth(7, 14 * 256);
            sheet.setColumnWidth(8, 12 * 256);

            for (Map.Entry<Long, List<StkOutBillExportFlatRow>> e : byBill.entrySet())
            {
                List<StkOutBillExportFlatRow> detail = e.getValue();
                if (detail == null || detail.isEmpty())
                {
                    continue;
                }
                StkOutBillExportFlatRow first = detail.get(0);

                int bigTitleRow = rowNum;
                Row bigRow = sheet.createRow(rowNum++);
                Cell bt = bigRow.createCell(0);
                bt.setCellValue(mainTitleText);
                bt.setCellStyle(bigTitleStyle);
                sheet.addMergedRegion(new CellRangeAddress(bigTitleRow, bigTitleRow, 0, lastCol));
                bigRow.setHeightInPoints(estimateMergedRowHeightPoints(mainTitleText, sheet, 0, lastCol, 16));

                int infoRow = rowNum;
                Row info = sheet.createRow(rowNum++);
                String billNo = first.getBillNo() != null ? first.getBillNo() : "";
                String dept = first.getDepartmentName() != null ? first.getDepartmentName() : "";
                String infoText = "单据号：" + billNo + "        科室名称：" + dept;
                Cell ic = info.createCell(0);
                ic.setCellValue(infoText);
                ic.setCellStyle(billMergedInfoStyle);
                sheet.addMergedRegion(new CellRangeAddress(infoRow, infoRow, 0, lastCol));
                info.setHeightInPoints(estimateMergedRowHeightPoints(infoText, sheet, 0, lastCol, 11));

                Row head = sheet.createRow(rowNum++);
                head.setHeightInPoints(18);
                String[] cols = { "名称", "规格", "型号", "单位", "数量", "单价", "金额", "批号", "有效期" };
                for (int i = 0; i < cols.length; i++)
                {
                    Cell hc = head.createCell(i);
                    hc.setCellValue(cols[i]);
                    hc.setCellStyle(detailHeadStyle);
                }
                BigDecimal billTotalQty = BigDecimal.ZERO;
                BigDecimal billTotalAmt = BigDecimal.ZERO;
                for (StkOutBillExportFlatRow r : detail)
                {
                    Row dr = sheet.createRow(rowNum++);
                    setCellStr(dr, 0, r.getMaterialName(), dataTextStyle);
                    setCellStr(dr, 1, r.getSpeci(), dataTextStyle);
                    setCellStr(dr, 2, r.getModel(), dataTextStyle);
                    setCellStr(dr, 3, r.getUnitName(), dataTextStyle);
                    Cell cq = dr.createCell(4);
                    if (r.getQty() != null)
                    {
                        cq.setCellValue(r.getQty().doubleValue());
                        cq.setCellStyle(dataNumStyle);
                    }
                    else
                    {
                        cq.setCellValue("");
                        cq.setCellStyle(dataTextStyle);
                    }
                    Cell cup = dr.createCell(5);
                    if (r.getUnitPrice() != null)
                    {
                        cup.setCellValue(r.getUnitPrice().doubleValue());
                        cup.setCellStyle(dataNumStyle);
                    }
                    else
                    {
                        cup.setCellValue("");
                        cup.setCellStyle(dataTextStyle);
                    }
                    Cell ca = dr.createCell(6);
                    if (r.getAmt() != null)
                    {
                        ca.setCellValue(r.getAmt().doubleValue());
                        ca.setCellStyle(dataNumStyle);
                    }
                    else
                    {
                        ca.setCellValue("");
                        ca.setCellStyle(dataTextStyle);
                    }
                    setCellStr(dr, 7, r.getBatchPh(), dataTextStyle);
                    setCellStr(dr, 8, r.getEndTime() != null ? sdf.format(r.getEndTime()) : "", dataTextStyle);
                    setDetailRowHeightAuto(dr, sheet, dataFormatter);
                    if (r.getQty() != null)
                    {
                        billTotalQty = billTotalQty.add(r.getQty());
                    }
                    if (r.getAmt() != null)
                    {
                        billTotalAmt = billTotalAmt.add(r.getAmt());
                    }
                }

                Row subtotalRow = sheet.createRow(rowNum++);
                Cell subLabel = subtotalRow.createCell(0);
                subLabel.setCellValue("本单合计");
                subLabel.setCellStyle(subtotalTextStyle);
                sheet.addMergedRegion(new CellRangeAddress(subtotalRow.getRowNum(), subtotalRow.getRowNum(), 0, 3));
                for (int col = 1; col <= 3; col++)
                {
                    Cell filler = subtotalRow.createCell(col);
                    filler.setCellStyle(subtotalTextStyle);
                }
                Cell subQty = subtotalRow.createCell(4);
                subQty.setCellValue(billTotalQty.doubleValue());
                subQty.setCellStyle(subtotalNumStyle);
                Cell subUnitPrice = subtotalRow.createCell(5);
                subUnitPrice.setCellValue("");
                subUnitPrice.setCellStyle(subtotalTextStyle);
                Cell subAmt = subtotalRow.createCell(6);
                subAmt.setCellValue(billTotalAmt.doubleValue());
                subAmt.setCellStyle(subtotalNumStyle);
                Cell subBatch = subtotalRow.createCell(7);
                subBatch.setCellValue("");
                subBatch.setCellStyle(subtotalTextStyle);
                Cell subExpire = subtotalRow.createCell(8);
                subExpire.setCellValue("");
                subExpire.setCellStyle(subtotalTextStyle);
                subtotalRow.setHeightInPoints(20);

                grandTotalQty = grandTotalQty.add(billTotalQty);
                grandTotalAmt = grandTotalAmt.add(billTotalAmt);
                rowNum++;
            }

            Row grandRow = sheet.createRow(rowNum++);
            Cell grandLabel = grandRow.createCell(0);
            grandLabel.setCellValue("总合计");
            grandLabel.setCellStyle(subtotalTextStyle);
            sheet.addMergedRegion(new CellRangeAddress(grandRow.getRowNum(), grandRow.getRowNum(), 0, 3));
            for (int col = 1; col <= 3; col++)
            {
                Cell filler = grandRow.createCell(col);
                filler.setCellStyle(subtotalTextStyle);
            }
            Cell grandQtyCell = grandRow.createCell(4);
            grandQtyCell.setCellValue(grandTotalQty.doubleValue());
            grandQtyCell.setCellStyle(subtotalNumStyle);
            Cell grandUnitPrice = grandRow.createCell(5);
            grandUnitPrice.setCellValue("");
            grandUnitPrice.setCellStyle(subtotalTextStyle);
            Cell grandAmtCell = grandRow.createCell(6);
            grandAmtCell.setCellValue(grandTotalAmt.doubleValue());
            grandAmtCell.setCellStyle(subtotalNumStyle);
            Cell grandBatch = grandRow.createCell(7);
            grandBatch.setCellValue("");
            grandBatch.setCellStyle(subtotalTextStyle);
            Cell grandExpire = grandRow.createCell(8);
            grandExpire.setCellValue("");
            grandExpire.setCellStyle(subtotalTextStyle);
            grandRow.setHeightInPoints(22);
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String fn = URLEncoder.encode(mainTitleText + "_" + fnFmt.format(new Date()), "UTF-8").replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fn + ".xlsx");
        wb.write(response.getOutputStream());
        wb.close();
    }

    private String resolveHospitalNameForExport(StkIoBill q)
    {
        String tid = q != null ? q.getTenantId() : null;
        if (StringUtils.isEmpty(tid))
        {
            tid = SecurityUtils.getCustomerId();
        }
        if (StringUtils.isEmpty(tid))
        {
            return "";
        }
        try
        {
            SbCustomer c = sbCustomerService.selectSbCustomerById(tid);
            if (c != null && StringUtils.isNotEmpty(c.getCustomerName()))
            {
                return c.getCustomerName();
            }
        }
        catch (Exception ignored)
        {
        }
        return "";
    }

    private static String buildPickListMainTitle(StkIoBill q, String hospitalName)
    {
        Calendar cal = Calendar.getInstance();
        if (q != null)
        {
            if (q.getAuditEndDate() != null)
            {
                cal.setTime(q.getAuditEndDate());
            }
            else if (q.getEndDate() != null)
            {
                cal.setTime(q.getEndDate());
            }
            else if (q.getAuditBeginDate() != null)
            {
                cal.setTime(q.getAuditBeginDate());
            }
            else if (q.getBeginDate() != null)
            {
                cal.setTime(q.getBeginDate());
            }
        }
        int y = cal.get(Calendar.YEAR);
        int m = cal.get(Calendar.MONTH) + 1;
        String h = StringUtils.isNotEmpty(hospitalName) ? hospitalName : "本院";
        return y + "年" + m + "月份" + h + "拣货单";
    }

    private static int textDisplayUnits(String s)
    {
        if (s == null || s.isEmpty())
        {
            return 0;
        }
        int u = 0;
        for (int i = 0; i < s.length(); i++)
        {
            char ch = s.charAt(i);
            u += ch > 127 ? 2 : 1;
        }
        return Math.max(u, 1);
    }

    private static double mergedWidthChars(Sheet sheet, int fromCol, int toCol)
    {
        double w = 0;
        for (int c = fromCol; c <= toCol; c++)
        {
            w += sheet.getColumnWidth(c) / 256.0;
        }
        return Math.max(w, 6);
    }

    private static float estimateMergedRowHeightPoints(String text, Sheet sheet, int c0, int c1, int fontPt)
    {
        if (text == null)
        {
            text = "";
        }
        double widthChars = mergedWidthChars(sheet, c0, c1);
        double lineCapacity = widthChars * 1.85;
        int lines = Math.max(1, (int) Math.ceil(textDisplayUnits(text) / lineCapacity));
        float lineH = Math.max(13f, fontPt * 1.3f);
        return Math.min(409f, lines * lineH + 8f);
    }

    private static void setDetailRowHeightAuto(Row row, Sheet sheet, DataFormatter df)
    {
        int maxLines = 1;
        for (int col = 0; col <= 8; col++)
        {
            Cell c = row.getCell(col);
            if (c == null)
            {
                continue;
            }
            String s = df.formatCellValue(c);
            int cw = sheet.getColumnWidth(col);
            double lineCap = Math.max(3.5, cw / 256.0) * 1.85;
            int lines = Math.max(1, (int) Math.ceil(textDisplayUnits(s) / lineCap));
            maxLines = Math.max(maxLines, lines);
        }
        row.setHeightInPoints(Math.min(409f, maxLines * 15f + 8f));
    }

    private static void setThinBorderAround(CellStyle style)
    {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(IndexedColors.GREY_50_PERCENT.getIndex());
        style.setBottomBorderColor(IndexedColors.GREY_50_PERCENT.getIndex());
        style.setLeftBorderColor(IndexedColors.GREY_50_PERCENT.getIndex());
        style.setRightBorderColor(IndexedColors.GREY_50_PERCENT.getIndex());
    }

    private static void setCellStr(Row row, int col, String val, CellStyle style)
    {
        Cell c = row.createCell(col);
        c.setCellValue(val != null ? val : "");
        c.setCellStyle(style);
    }

    private static void setCellDecimal(Row row, int col, BigDecimal val, CellStyle style)
    {
        Cell c = row.createCell(col);
        if (val != null)
        {
            c.setCellValue(val.doubleValue());
        }
        c.setCellStyle(style);
    }

    @Override
    public void applyCtkDepartmentScopeToQuery(StkIoBill stkIoBill)
    {
        if (stkIoBill == null)
        {
            return;
        }
        if (stkIoBill.getParams() == null)
        {
            stkIoBill.setParams(new HashMap<>());
        }
        tenantScopeService.applyDepartmentScopeQueryParams(
            stkIoBill.getParams(), SecurityUtils.getUserId(), SecurityUtils.getCustomerId());
    }

    @Override
    public void exportCTKOverallDetailXlsx(StkIoBill q, HttpServletResponse response) throws IOException
    {
        if (q == null)
        {
            q = new StkIoBill();
        }
        if (StringUtils.isEmpty(q.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId()))
        {
            q.setTenantId(SecurityUtils.getCustomerId());
        }
        applyCtkDepartmentScopeToQuery(q);
        List<Map<String, Object>> mapList = stkIoBillMapper.selectCTKStkIoBillList(q);
        SimpleDateFormat dayFmt = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat fnFmt = new SimpleDateFormat("yyyyMMddHHmmss");
        String beginStr = q.getBeginDate() != null ? dayFmt.format(q.getBeginDate()) : "";
        String endStr = "";
        if (q.getEndDate() != null)
        {
            endStr = dayFmt.format(q.getEndDate());
            if (endStr.length() > 10)
            {
                endStr = endStr.substring(0, 10);
            }
        }
        String title = "出退库明细_统计时间" + beginStr + "至" + endStr;
        String[] headers = new String[] {
            "耗材编码", "科室", "业务日期", "耗材名称", "规格", "生产厂家", "单位", "单价", "数量", "金额", "批号", "财务分类", "供应商", "仓库名称"
        };
        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet("出退库明细");
        Font titleFont = wb.createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 14);
        CellStyle titleStyle = wb.createCellStyle();
        titleStyle.setFont(titleFont);
        titleStyle.setAlignment(HorizontalAlignment.CENTER);
        titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        CellStyle headStyle = wb.createCellStyle();
        Font hf = wb.createFont();
        hf.setBold(true);
        headStyle.setFont(hf);
        headStyle.setAlignment(HorizontalAlignment.CENTER);
        headStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        setThinBorderAround(headStyle);
        CellStyle dataStyle = wb.createCellStyle();
        dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        setThinBorderAround(dataStyle);
        CellStyle dataNumPriceAmtStyle = wb.createCellStyle();
        dataNumPriceAmtStyle.cloneStyleFrom(dataStyle);
        dataNumPriceAmtStyle.setAlignment(HorizontalAlignment.RIGHT);
        dataNumPriceAmtStyle.setDataFormat(wb.createDataFormat().getFormat("#,##0.###"));
        CellStyle dataNumQtyStyle = wb.createCellStyle();
        dataNumQtyStyle.cloneStyleFrom(dataStyle);
        dataNumQtyStyle.setAlignment(HorizontalAlignment.RIGHT);
        dataNumQtyStyle.setDataFormat(wb.createDataFormat().getFormat("#,##0.###"));
        CellStyle totalLabelStyle = wb.createCellStyle();
        totalLabelStyle.cloneStyleFrom(headStyle);
        totalLabelStyle.setAlignment(HorizontalAlignment.LEFT);
        CellStyle totalNumPriceAmtStyle = wb.createCellStyle();
        totalNumPriceAmtStyle.cloneStyleFrom(dataNumPriceAmtStyle);
        Font totalFont = wb.createFont();
        totalFont.setBold(true);
        totalNumPriceAmtStyle.setFont(totalFont);
        CellStyle totalNumQtyStyle = wb.createCellStyle();
        totalNumQtyStyle.cloneStyleFrom(dataNumQtyStyle);
        totalNumQtyStyle.setFont(totalFont);
        Row row0 = sheet.createRow(0);
        Cell c0 = row0.createCell(0);
        c0.setCellValue(title);
        c0.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, headers.length - 1));
        Row row1 = sheet.createRow(1);
        for (int i = 0; i < headers.length; i++)
        {
            setCellStr(row1, i, headers[i], headStyle);
        }
        int r = 2;
        BigDecimal totalQty = BigDecimal.ZERO;
        BigDecimal totalAmt = BigDecimal.ZERO;
        for (Map<String, Object> map : mapList)
        {
            if (map == null)
            {
                continue;
            }
            Integer billType = parseCtkExportBillType(map.get("billType"));
            BigDecimal qty = toBd(map.get("materialQty"));
            BigDecimal amt = toBd(map.get("materialAmt"));
            BigDecimal up = toBd(map.get("unitPrice"));
            if (billType != null && billType == 401)
            {
                if (qty != null)
                {
                    qty = qty.abs().negate();
                }
                if (amt != null)
                {
                    amt = amt.abs().negate();
                }
                if (up != null)
                {
                    up = up.abs();
                }
            }
            if (up == null && amt != null && qty != null && qty.compareTo(BigDecimal.ZERO) != 0)
            {
                up = amt.abs().divide(qty.abs(), 4, RoundingMode.HALF_UP);
            }
            if (qty != null)
            {
                totalQty = totalQty.add(qty);
            }
            if (amt != null)
            {
                totalAmt = totalAmt.add(amt);
            }
            String bizDate = "";
            Object ad = map.get("auditDate");
            if (ad != null)
            {
                try
                {
                    if (ad instanceof Date)
                    {
                        bizDate = dayFmt.format((Date) ad);
                    }
                    else
                    {
                        String s = ad.toString();
                        bizDate = s.length() > 10 ? s.substring(0, 10) : s;
                    }
                }
                catch (Exception ignored)
                {
                    bizDate = "";
                }
            }
            String batchDisp = "/";
            Object bn = map.get("batchNumber");
            Object bno = map.get("batchNo");
            if (bn != null && StringUtils.isNotEmpty(String.valueOf(bn).trim()))
            {
                batchDisp = String.valueOf(bn).trim();
            }
            else if (bno != null && StringUtils.isNotEmpty(String.valueOf(bno).trim()))
            {
                batchDisp = String.valueOf(bno).trim();
            }
            Row dr = sheet.createRow(r++);
            setCellStr(dr, 0, StringUtils.nvl(map.get("materialCode"), "").toString(), dataStyle);
            setCellStr(dr, 1, StringUtils.nvl(map.get("departmentName"), "").toString(), dataStyle);
            setCellStr(dr, 2, bizDate, dataStyle);
            setCellStr(dr, 3, StringUtils.nvl(map.get("materialName"), "").toString(), dataStyle);
            setCellStr(dr, 4, StringUtils.nvl(map.get("materialSpeci"), "").toString(), dataStyle);
            setCellStr(dr, 5, StringUtils.nvl(map.get("factoryName"), "").toString(), dataStyle);
            setCellStr(dr, 6, StringUtils.nvl(map.get("unitName"), "").toString(), dataStyle);
            setCellDecimal(dr, 7, up, dataNumPriceAmtStyle);
            setCellDecimal(dr, 8, qty, dataNumQtyStyle);
            setCellDecimal(dr, 9, amt, dataNumPriceAmtStyle);
            setCellStr(dr, 10, batchDisp, dataStyle);
            setCellStr(dr, 11, StringUtils.nvl(map.get("financeCategoryName"), "").toString(), dataStyle);
            setCellStr(dr, 12, StringUtils.nvl(map.get("supplierName"), "").toString(), dataStyle);
            setCellStr(dr, 13, StringUtils.nvl(map.get("warehouseName"), "").toString(), dataStyle);
        }
        Row totalRow = sheet.createRow(r);
        setCellStr(totalRow, 0, "合计", totalLabelStyle);
        for (int i = 1; i < 8; i++)
        {
            setCellStr(totalRow, i, "", totalLabelStyle);
        }
        setCellDecimal(totalRow, 8, totalQty, totalNumQtyStyle);
        setCellDecimal(totalRow, 9, totalAmt, totalNumPriceAmtStyle);
        for (int i = 10; i < headers.length; i++)
        {
            setCellStr(totalRow, i, "", totalLabelStyle);
        }
        for (int i = 0; i < headers.length; i++)
        {
            sheet.setColumnWidth(i, 14 * 256);
        }
        sheet.setColumnWidth(3, 28 * 256);
        sheet.setColumnWidth(11, 18 * 256);
        sheet.setColumnWidth(12, 22 * 256);
        String fn = "出退库明细_统计时间" + beginStr + "至" + endStr + "_" + fnFmt.format(new Date()) + ".xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + URLEncoder.encode(fn, "UTF-8").replace("+", "%20"));
        wb.write(response.getOutputStream());
        wb.close();
    }

    private static Integer parseCtkExportBillType(Object billTypeObj)
    {
        if (billTypeObj == null)
        {
            return null;
        }
        if (billTypeObj instanceof Integer)
        {
            return (Integer) billTypeObj;
        }
        if (billTypeObj instanceof Number)
        {
            return ((Number) billTypeObj).intValue();
        }
        try
        {
            return Integer.parseInt(billTypeObj.toString());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private static BigDecimal toBd(Object o)
    {
        if (o == null)
        {
            return null;
        }
        if (o instanceof BigDecimal)
        {
            return (BigDecimal) o;
        }
        if (o instanceof Number)
        {
            return BigDecimal.valueOf(((Number) o).doubleValue());
        }
        try
        {
            return new BigDecimal(o.toString());
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** 为源单明细填充已被引用量、可引用量（不落库）；入库单 101 拆分出库/退货两通道 */
    private void fillSrcEntryRefConsumption(StkIoBill bill) {
        if (bill == null || bill.getId() == null) {
            return;
        }
        String tid = StringUtils.isNotEmpty(bill.getTenantId()) ? bill.getTenantId() : SecurityUtils.getCustomerId();
        if (StringUtils.isEmpty(tid)) {
            return;
        }
        List<StkIoBillEntry> list = bill.getStkIoBillEntryList();
        if (list == null) {
            return;
        }
        Integer bt = bill.getBillType();
        if (bt != null && bt.intValue() == 101) {
            Map<String, InboundEntryRefChannelQtyVo> ckMap =
                hcDocBillRefService.sumInboundOutboundChannelBySrcBillId(tid, String.valueOf(bill.getId()));
            Map<String, InboundEntryRefChannelQtyVo> thMap =
                hcDocBillRefService.sumInboundReturnChannelBySrcBillId(tid, String.valueOf(bill.getId()));
            Map<String, BigDecimal> legacy = hcDocBillRefService.sumRefQtyBySrcBillId(tid, String.valueOf(bill.getId()));
            for (StkIoBillEntry e : list) {
                if (e == null || e.getId() == null) {
                    continue;
                }
                if (e.getDelFlag() != null && e.getDelFlag() == 1) {
                    continue;
                }
                String ek = String.valueOf(e.getId());
                BigDecimal lineQty = e.effectiveQtyAfterVoid();
                InboundEntryRefChannelQtyVo ck = ckMap.get(ek);
                BigDecimal ckA = ck != null && ck.getAuditedQty() != null ? ck.getAuditedQty() : BigDecimal.ZERO;
                BigDecimal ckP = ck != null && ck.getPendingQty() != null ? ck.getPendingQty() : BigDecimal.ZERO;
                InboundEntryRefChannelQtyVo th = thMap.get(ek);
                BigDecimal thA = th != null && th.getAuditedQty() != null ? th.getAuditedQty() : BigDecimal.ZERO;
                BigDecimal thP = th != null && th.getPendingQty() != null ? th.getPendingQty() : BigDecimal.ZERO;
                e.setSrcOutboundAuditedRefQty(ckA);
                e.setSrcOutboundPendingRefQty(ckP);
                e.setSrcOutboundRefableQty(maxZeroBd(lineQty.subtract(ckA).subtract(ckP)));
                e.setSrcReturnAuditedRefQty(thA);
                e.setSrcReturnPendingRefQty(thP);
                e.setSrcReturnRefableQty(maxZeroBd(lineQty.subtract(thA).subtract(thP)));
                Long invId = e.getStkInventoryId() != null ? e.getStkInventoryId() : e.getKcNo();
                if (invId != null) {
                    StkInventory inv = stkInventoryMapper.selectStkInventoryById(invId);
                    e.setLinkedStkQty(inv != null ? inv.getQty() : null);
                } else {
                    e.setLinkedStkQty(null);
                }
                BigDecimal u = legacy.getOrDefault(ek, BigDecimal.ZERO);
                e.setSrcRefedQty(u);
                e.setSrcRefableQty(maxZeroBd(lineQty.subtract(u)));
            }
            return;
        }
        Map<String, BigDecimal> used = hcDocBillRefService.sumRefQtyBySrcBillId(tid, String.valueOf(bill.getId()));
        for (StkIoBillEntry e : list) {
            if (e == null || e.getId() == null) {
                continue;
            }
            if (e.getDelFlag() != null && e.getDelFlag() == 1) {
                continue;
            }
            BigDecimal u = used.getOrDefault(String.valueOf(e.getId()), BigDecimal.ZERO);
            e.setSrcRefedQty(u);
            BigDecimal q = e.effectiveQtyAfterVoid();
            e.setSrcRefableQty(maxZeroBd(q.subtract(u)));
        }
    }

    /** 科室退库单 401 作为源：按 TK_TO_TH 统计退货通道占用（不落库） */
    private void fillTkSourceEntryReturnChannelConsumption(StkIoBill tkBill) {
        if (tkBill == null || tkBill.getId() == null) {
            return;
        }
        String tid = StringUtils.isNotEmpty(tkBill.getTenantId()) ? tkBill.getTenantId() : SecurityUtils.getCustomerId();
        if (StringUtils.isEmpty(tid)) {
            return;
        }
        List<StkIoBillEntry> list = tkBill.getStkIoBillEntryList();
        if (list == null) {
            return;
        }
        Map<String, InboundEntryRefChannelQtyVo> thMap =
            hcDocBillRefService.sumTkReturnChannelBySrcBillId(tid, String.valueOf(tkBill.getId()));
        for (StkIoBillEntry e : list) {
            if (e == null || e.getId() == null) {
                continue;
            }
            if (e.getDelFlag() != null && e.getDelFlag() == 1) {
                continue;
            }
            String ek = String.valueOf(e.getId());
            BigDecimal lineQty = e.effectiveQtyAfterVoid();
            InboundEntryRefChannelQtyVo th = thMap.get(ek);
            BigDecimal thA = th != null && th.getAuditedQty() != null ? th.getAuditedQty() : BigDecimal.ZERO;
            BigDecimal thP = th != null && th.getPendingQty() != null ? th.getPendingQty() : BigDecimal.ZERO;
            e.setSrcReturnAuditedRefQty(thA);
            e.setSrcReturnPendingRefQty(thP);
            e.setSrcReturnRefableQty(maxZeroBd(lineQty.subtract(thA).subtract(thP)));
            Long invId = e.getStkInventoryId();
            if (invId != null) {
                StkInventory inv = stkInventoryMapper.selectStkInventoryById(invId);
                e.setLinkedStkQty(inv != null ? inv.getQty() : null);
            } else {
                e.setLinkedStkQty(null);
            }
        }
    }

    private static BigDecimal maxZeroBd(BigDecimal b) {
        if (b == null || b.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        return b;
    }

    private static void copyInboundRefDisplayFromRkLine(StkIoBillEntry rk, StkIoBillEntry target) {
        if (rk == null || target == null) {
            return;
        }
        target.setSrcOutboundAuditedRefQty(rk.getSrcOutboundAuditedRefQty());
        target.setSrcOutboundPendingRefQty(rk.getSrcOutboundPendingRefQty());
        target.setSrcOutboundRefableQty(rk.getSrcOutboundRefableQty());
        target.setSrcReturnAuditedRefQty(rk.getSrcReturnAuditedRefQty());
        target.setSrcReturnPendingRefQty(rk.getSrcReturnPendingRefQty());
        target.setSrcReturnRefableQty(rk.getSrcReturnRefableQty());
        target.setLinkedStkQty(rk.getLinkedStkQty());
    }

    /**
     * 引用入库/退库生成出库或退货明细：绑定仓库库存行，并按当前可用数量截取。
     * @return false 表示该行无可用仓库库存，应跳过
     */
    private boolean finalizeRefWarehouseOutboundLine(StkIoBill header, StkIoBillEntry srcEntry, StkIoBillEntry target) {
        bindWarehouseInventoryToRefOutboundLine(header, srcEntry, target);
        return capRefOutboundLineToAvailableStkQty(target);
    }

    /**
     * 引用入库/退库生成出库或退货明细：补仓库库存行标识。
     * 入库/退库审核会回写 {@code stk_inventory_id}；历史单可能没有，再按仓库+耗材+批次解析当前仍有数量的库存。
     * 前端保存校验 {@code kcNo}，须与引用库房申请/科室申购一样同时写入。
     */
    private void bindWarehouseInventoryToRefOutboundLine(StkIoBill header, StkIoBillEntry srcEntry, StkIoBillEntry target) {
        if (target == null) {
            return;
        }
        if (target.getWarehouseId() == null && header != null) {
            target.setWarehouseId(header.getWarehouseId());
        }
        if (target.getStkInventoryId() == null && srcEntry != null && srcEntry.getStkInventoryId() != null) {
            target.setStkInventoryId(srcEntry.getStkInventoryId());
        }
        StkInventory inv = null;
        boolean srcRowBound = false;
        if (target.getStkInventoryId() != null) {
            inv = stkInventoryMapper.selectStkInventoryRowById(target.getStkInventoryId());
            srcRowBound = inv != null;
        }
        BigDecimal srcQty = inv != null && inv.getQty() != null ? inv.getQty() : BigDecimal.ZERO;
        if (!srcRowBound || srcQty.compareTo(BigDecimal.ZERO) <= 0) {
            if (!srcRowBound) {
                StkInventory alt = findPositiveStkInventoryByBatch(header, target);
                if (alt != null) {
                    inv = alt;
                }
            }
        }
        if (inv != null && inv.getId() != null) {
            target.setStkInventoryId(inv.getId());
            target.setKcNo(inv.getId());
            if (target.getWarehouseId() == null) {
                target.setWarehouseId(inv.getWarehouseId());
            }
        }
    }

    /** 无来源库存行时：按耗材+批次+仓库找当前 qty&gt;0 的库存，避免 order by id desc 命中空行。 */
    private StkInventory findPositiveStkInventoryByBatch(StkIoBill header, StkIoBillEntry target) {
        if (target == null) {
            return null;
        }
        Long wh = target.getWarehouseId() != null ? target.getWarehouseId()
            : (header != null ? header.getWarehouseId() : null);
        if (target.getMaterialId() != null && wh != null && StringUtils.isNotEmpty(target.getBatchNo())) {
            String tenantId = header != null && StringUtils.isNotEmpty(header.getTenantId())
                ? header.getTenantId() : SecurityUtils.getCustomerId();
            List<StkInventory> lines = stkInventoryMapper.selectStkInventoryFefoForOutboundAlloc(
                tenantId, target.getMaterialId(), wh);
            String batch = target.getBatchNo().trim();
            if (lines != null) {
                for (StkInventory row : lines) {
                    if (row == null || row.getId() == null) {
                        continue;
                    }
                    if (!batch.equals(StringUtils.trim(row.getBatchNo()))) {
                        continue;
                    }
                    BigDecimal q = row.getQty() != null ? row.getQty() : BigDecimal.ZERO;
                    if (q.compareTo(BigDecimal.ZERO) > 0) {
                        return row;
                    }
                }
            }
        }
        StkInventory fallback = resolveStkInventoryForOutboundLine(header, target);
        if (fallback != null && fallback.getQty() != null && fallback.getQty().compareTo(BigDecimal.ZERO) > 0) {
            return fallback;
        }
        return null;
    }

    /** 按绑定库存行截取出库/退货数量；库存为 0 则该行不可引用。 */
    private boolean capRefOutboundLineToAvailableStkQty(StkIoBillEntry target) {
        if (target == null || target.getStkInventoryId() == null) {
            return false;
        }
        StkInventory inv = stkInventoryMapper.selectStkInventoryRowById(target.getStkInventoryId());
        if (inv == null) {
            return false;
        }
        BigDecimal invQty = inv.getQty() != null ? inv.getQty() : BigDecimal.ZERO;
        if (invQty.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal need = target.getQty() != null ? target.getQty() : BigDecimal.ZERO;
        if (need.compareTo(invQty) > 0) {
            target.setQty(invQty);
            if (target.getUnitPrice() != null) {
                target.setAmt(target.getUnitPrice().multiply(invQty).setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            } else if (target.getAmt() != null && need.compareTo(BigDecimal.ZERO) > 0) {
                target.setAmt(target.getAmt().multiply(invQty).divide(need, MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
            }
        }
        target.setStkInventoryId(inv.getId());
        target.setKcNo(inv.getId());
        return true;
    }

    private static void copyTkReturnRefDisplayFromTkLine(StkIoBillEntry tk, StkIoBillEntry target) {
        if (tk == null || target == null) {
            return;
        }
        target.setSrcReturnAuditedRefQty(tk.getSrcReturnAuditedRefQty());
        target.setSrcReturnPendingRefQty(tk.getSrcReturnPendingRefQty());
        target.setSrcReturnRefableQty(tk.getSrcReturnRefableQty());
        target.setLinkedStkQty(tk.getLinkedStkQty());
    }

    /**
     * 出库/退库/退货草稿：若各明细解析出的供应商 id 一致，则写回主表 supplerId。
     * 退货引用入库后前端只读展示依赖主表 id + supplier 嵌套名。
     */
    /** 主表总金额：按明细 amt 汇总（程序生成出库单时前端未提交 totalAmount） */
    private void syncBillTotalAmountFromEntries(StkIoBill bill) {
        if (bill == null) {
            return;
        }
        List<StkIoBillEntry> entries = bill.getStkIoBillEntryList();
        if (entries == null || entries.isEmpty()) {
            if (bill.getTotalAmount() == null) {
                bill.setTotalAmount(BigDecimal.ZERO);
            }
            return;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (StkIoBillEntry e : entries) {
            if (e == null || (e.getDelFlag() != null && e.getDelFlag() == 1)) {
                continue;
            }
            if (e.getAmt() != null) {
                total = total.add(e.getAmt());
            }
        }
        bill.setTotalAmount(total.setScale(MoneyScaleUtils.STORAGE_SCALE, RoundingMode.HALF_UP));
    }

    private void syncBillHeaderSupplerFromUniformEntries(StkIoBill bill) {
        if (bill == null) {
            return;
        }
        Integer bt = bill.getBillType();
        // 201出库 / 301退货 / 401退库：引用生成草稿时需写回主表供应商
        if (bt == null || (bt.intValue() != 201 && bt.intValue() != 301 && bt.intValue() != 401)) {
            return;
        }
        List<StkIoBillEntry> list = bill.getStkIoBillEntryList();
        if (list == null || list.isEmpty()) {
            return;
        }
        Long uniform = null;
        for (StkIoBillEntry e : list) {
            if (e == null || (e.getDelFlag() != null && e.getDelFlag() == 1)) {
                continue;
            }
            Long sid = parseSupplerIdString(e.getSupplerId());
            if (sid == null) {
                continue;
            }
            if (uniform == null) {
                uniform = sid;
            } else if (!uniform.equals(sid)) {
                return;
            }
        }
        if (uniform != null) {
            bill.setSupplerId(uniform);
        }
    }

    /** 主表有 supplerId 但无嵌套 supplier 时补快照，供前端只读展示 */
    private void fillBillSupplierSnapshot(StkIoBill bill) {
        if (bill == null || bill.getSupplerId() == null) {
            return;
        }
        if (bill.getSupplier() != null && StringUtils.isNotEmpty(bill.getSupplier().getName())) {
            return;
        }
        FdSupplier supplier = fdSupplierMapper.selectFdSupplierById(bill.getSupplerId());
        if (supplier != null) {
            bill.setSupplier(supplier);
        }
    }

    private HcDocBillRef newSrcDocRef(String refType, String srcBillKind, StkIoBill srcBill, StkIoBillEntry srcEntry,
        int srcLineOneBased) {
        HcDocBillRef r = new HcDocBillRef();
        r.setBizDomain("STK_IO_BILL");
        r.setRefType(refType);
        r.setSrcBillKind(srcBillKind);
        r.setSrcBillId(String.valueOf(srcBill.getId()));
        r.setSrcBillNo(srcBill.getBillNo());
        r.setSrcEntryId(String.valueOf(srcEntry.getId()));
        r.setSrcEntryLineNo(Integer.valueOf(srcLineOneBased));
        if (srcBill.getWarehouseId() != null) {
            r.setLockWarehouseId(String.valueOf(srcBill.getWarehouseId()));
        }
        if (srcBill.getSupplerId() != null) {
            r.setLockSupplierId(String.valueOf(srcBill.getSupplerId()));
        }
        if (srcBill.getDepartmentId() != null) {
            r.setLockDepartmentId(String.valueOf(srcBill.getDepartmentId()));
        }
        return r;
    }

    /**
     * 引用 hc_doc_bill_ref 源单时，校验本单明细数量不超过可再下推数量。
     * 引用库房申请单出库不再强制校验「出库数量不得超过可申请/可引用」。
     *
     * @param excludeTgtBillId 修改或审核已存在单据时传入，用于从「已占用」中排除本单旧关联
     */
    private void assertReferencedQtyWithinLimits(StkIoBill bill, Long excludeTgtBillId)
    {
        if (bill == null)
        {
            return;
        }
        List<StkIoBillEntry> entries = bill.getStkIoBillEntryList();
        if (entries == null || entries.isEmpty())
        {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(bill.getTenantId()) ? bill.getTenantId() : SecurityUtils.getCustomerId();
        if (StringUtils.isEmpty(tenantId))
        {
            return;
        }
        String excludeTgtStr = excludeTgtBillId != null ? String.valueOf(excludeTgtBillId) : null;

        List<Map<String, Object>> errors = new ArrayList<>();

        List<HcDocBillRef> refs = bill.getDocRefList();
        if ((refs == null || refs.isEmpty()) && bill.getId() != null)
        {
            refs = hcDocBillRefMapper.selectByTgtBillId(String.valueOf(bill.getId()));
        }
        if (refs != null && !refs.isEmpty())
        {
            Map<String, StkIoBillEntry> byTgtId = new HashMap<>();
            for (StkIoBillEntry en : entries)
            {
                if (en != null && en.getId() != null)
                {
                    byTgtId.put(String.valueOf(en.getId()), en);
                }
            }
            final char sep = '\u0001';
            Map<String, BigDecimal> sumQtyBySrcKey = new LinkedHashMap<>();
            Map<String, Integer> firstRowBySrcKey = new LinkedHashMap<>();
            Map<String, StkIoBillEntry> sampleEntryBySrcKey = new LinkedHashMap<>();
            Map<String, HcDocBillRef> sampleRefBySrcKey = new LinkedHashMap<>();
            for (int i = 0; i < refs.size(); i++)
            {
                HcDocBillRef r = refs.get(i);
                if (r == null || StringUtils.isEmpty(r.getRefType()))
                {
                    continue;
                }
                if (StringUtils.isEmpty(r.getSrcBillId()) || StringUtils.isEmpty(r.getSrcEntryId()))
                {
                    continue;
                }
                StkIoBillEntry en = null;
                if (StringUtils.isNotEmpty(r.getTgtEntryId()))
                {
                    en = byTgtId.get(r.getTgtEntryId());
                }
                if (en == null && i < entries.size())
                {
                    en = entries.get(i);
                }
                if (en == null)
                {
                    continue;
                }
                int rowNo = i + 1;
                if (en.getId() != null)
                {
                    for (int k = 0; k < entries.size(); k++)
                    {
                        if (entries.get(k) != null && en.getId().equals(entries.get(k).getId()))
                        {
                            rowNo = k + 1;
                            break;
                        }
                    }
                }
                String srcKey = r.getRefType() + sep + r.getSrcBillId() + sep + r.getSrcEntryId();
                sumQtyBySrcKey.merge(srcKey, nz(en.getQty()), BigDecimal::add);
                if (!firstRowBySrcKey.containsKey(srcKey))
                {
                    firstRowBySrcKey.put(srcKey, rowNo);
                    sampleEntryBySrcKey.put(srcKey, en);
                    sampleRefBySrcKey.put(srcKey, r);
                }
            }
            for (Map.Entry<String, BigDecimal> agg : sumQtyBySrcKey.entrySet())
            {
                String srcKey = agg.getKey();
                BigDecimal totalQ = agg.getValue();
                HcDocBillRef r = sampleRefBySrcKey.get(srcKey);
                StkIoBillEntry en = sampleEntryBySrcKey.get(srcKey);
                int rowNo = firstRowBySrcKey.getOrDefault(srcKey, 1);
                if (r == null)
                {
                    continue;
                }
                Long srcBillId = parseLongSafe(r.getSrcBillId());
                Long srcEntryId = parseLongSafe(r.getSrcEntryId());
                if (srcBillId == null || srcEntryId == null)
                {
                    continue;
                }
                StkIoBill srcBill = stkIoBillMapper.selectStkIoBillById(srcBillId);
                if (srcBill == null)
                {
                    errors.add(docRefErrRow(rowNo, en, "引用关联源单不存在或已删除", null, totalQ));
                    continue;
                }
                SecurityUtils.ensureTenantAccess(srcBill.getTenantId());
                StkIoBillEntry srcEntry = findStkEntryById(srcBill.getStkIoBillEntryList(), srcEntryId);
                if (srcEntry == null)
                {
                    errors.add(docRefErrRow(rowNo, en, "引用关联源单明细不存在", null, totalQ));
                    continue;
                }
                BigDecimal srcQty = nz(srcEntry.getQty());
                BigDecimal usedOthers = nz(hcDocBillRefMapper.sumRefQtyBySrcEntryExcludingTgtBill(tenantId,
                    String.valueOf(srcBillId), String.valueOf(srcEntryId), excludeTgtStr, r.getRefType()));
                BigDecimal maxAllowed = srcQty.subtract(usedOthers);
                if (maxAllowed.compareTo(BigDecimal.ZERO) < 0)
                {
                    maxAllowed = BigDecimal.ZERO;
                }
                if (totalQ.compareTo(maxAllowed) > 0)
                {
                    errors.add(docRefErrRow(rowNo, en,
                        String.format("引用源单明细可再下推数量最多为 %s（源单数量 %s，其它单据已占用 %s），当前本单合计 %s",
                            fmtQty(maxAllowed), fmtQty(srcQty), fmtQty(usedOthers), fmtQty(totalQ)),
                        maxAllowed, totalQ));
                }
            }
        }

        if (!errors.isEmpty())
        {
            throw new DocRefQtyValidationException("引用单据数量校验未通过，请查看明细", errors);
        }
    }

    private static StkIoBillEntry findStkEntryById(List<StkIoBillEntry> list, Long id)
    {
        if (list == null || id == null)
        {
            return null;
        }
        for (StkIoBillEntry e : list)
        {
            if (e != null && id.equals(e.getId()))
            {
                return e;
            }
        }
        return null;
    }

    private static Long parseLongSafe(String s)
    {
        if (StringUtils.isEmpty(s))
        {
            return null;
        }
        try
        {
            return Long.valueOf(s.trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private static BigDecimal nz(BigDecimal b)
    {
        return b != null ? b : BigDecimal.ZERO;
    }

    private static String fmtQty(BigDecimal b)
    {
        if (b == null)
        {
            return "0";
        }
        return b.stripTrailingZeros().toPlainString();
    }

    private Map<String, Object> docRefErrRow(int lineNo, StkIoBillEntry en, String reason, BigDecimal maxRefQty,
        BigDecimal currentQty)
    {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lineNo", lineNo);
        m.put("materialName", resolveEntryMaterialName(en));
        m.put("reason", reason);
        if (maxRefQty != null)
        {
            m.put("maxRefQty", fmtQty(maxRefQty));
        }
        m.put("currentQty", fmtQty(currentQty));
        return m;
    }

    private String resolveEntryMaterialName(StkIoBillEntry en)
    {
        if (en == null)
        {
            return "";
        }
        if (en.getMaterial() != null && StringUtils.isNotEmpty(en.getMaterial().getName()))
        {
            return en.getMaterial().getName();
        }
        if (en.getMaterialId() != null)
        {
            FdMaterial m = fdMaterialMapper.selectFdMaterialById(en.getMaterialId());
            return m != null && m.getName() != null ? m.getName() : "";
        }
        return "";
    }

    private String resolveEntryMaterialCode(StkIoBillEntry en)
    {
        if (en == null)
        {
            return "--";
        }
        if (en.getMaterial() != null && StringUtils.isNotEmpty(en.getMaterial().getCode()))
        {
            return en.getMaterial().getCode();
        }
        if (en.getMaterialId() != null)
        {
            FdMaterial m = fdMaterialMapper.selectFdMaterialById(en.getMaterialId());
            if (m != null && StringUtils.isNotEmpty(m.getCode()))
            {
                return m.getCode();
            }
        }
        return en.getMaterialId() != null ? String.valueOf(en.getMaterialId()) : "--";
    }

    @Transactional
    @Override
    public Long insertHighValueSettlementBill(StkIoBill bill, String billNoPrefix)
    {
        MasterDetailValidateUtil.assertHasMaterialLine(
            bill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, stkIoBillDocLabel(bill));
        if (StringUtils.isEmpty(bill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId()))
        {
            bill.setTenantId(SecurityUtils.getCustomerId());
        }
        Integer billType = bill.getBillType();
        if (billType == null || (billType != 101 && billType != 201 && billType != 301 && billType != 401))
        {
            throw new ServiceException("高值结算单类型须为入库(101)/出库(201)/退货(301)/退库(401)");
        }
        if (bill.getWarehouseId() == null)
        {
            throw new ServiceException("请选择仓库");
        }
        if (bill.getBillDate() == null)
        {
            bill.setBillDate(DateUtils.getNowDate());
        }
        if (bill.getAuditDate() == null)
        {
            bill.setAuditDate(bill.getBillDate());
        }
        bill.setBillStatus(2);
        bill.setDelFlag(0);
        bill.setBillNo(getSettlementBillNumber(billNoPrefix, billType));
        bill.setCreateTime(DateUtils.getNowDate());
        if (billType == 101 || billType == 301)
        {
            normalizeInboundSupplierFields(bill);
        }
        else
        {
            syncBillHeaderSupplerFromUniformEntries(bill);
        }
        syncBillTotalAmountFromEntries(bill);
        FdWarehouse wh = fdWarehouseMapper.selectFdWarehouseById(String.valueOf(bill.getWarehouseId()));
        if (wh != null && StringUtils.isNotEmpty(wh.getSettlementType()))
        {
            bill.setSettlementType(wh.getSettlementType());
            List<StkIoBillEntry> entries = bill.getStkIoBillEntryList();
            if (entries != null)
            {
                for (StkIoBillEntry e : entries)
                {
                    if (e != null)
                    {
                        e.setSettlementType(wh.getSettlementType());
                    }
                }
            }
        }
        stkIoBillMapper.insertStkIoBill(bill);
        insertHighValueConfirmBillEntries(bill);
        StkIoBill persisted = selectStkIoBillById(bill.getId());
        insertHighValueConfirmFlowsOnly(persisted);
        return bill.getId();
    }

    /** 高值核销确认：仅写明细，不校验/不写仓库库存 */
    private void insertHighValueConfirmBillEntries(StkIoBill bill)
    {
        List<StkIoBillEntry> stkIoBillEntryList = bill.getStkIoBillEntryList();
        Long id = bill.getId();
        if (StringUtils.isNull(stkIoBillEntryList) || id == null)
        {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(bill.getTenantId()) ? bill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        List<StkIoBillEntry> list = new ArrayList<>();
        for (StkIoBillEntry entry : stkIoBillEntryList)
        {
            if (entry == null)
            {
                continue;
            }
            entry.setParenId(id);
            entry.setBillNo(bill.getBillNo());
            entry.setWarehouseId(bill.getWarehouseId());
            entry.setDelFlag(0);
            entry.setTenantId(tenantId);
            entry.setStkInventoryId(null);
            entry.setDepInventoryId(null);
            entry.setKcNo(null);
            if (StringUtils.isBlank(entry.getBatchNo()))
            {
                entry.setBatchNo(getBatchNumber());
            }
            fillEntryMaterialSnapshot(entry, tenantId);
            list.add(entry);
        }
        if (!list.isEmpty())
        {
            stkIoBillMapper.batchStkIoBillEntry(list);
        }
    }

    /** 高值核销确认：写 hc_ck_flow，不触发 updateInventory / 科室库存 / 条码生命周期 */
    private void insertHighValueConfirmFlowsOnly(StkIoBill bill)
    {
        if (bill == null || bill.getStkIoBillEntryList() == null)
        {
            return;
        }
        Integer billType = bill.getBillType();
        String lx = "RK";
        if (billType != null)
        {
            if (billType == 201)
            {
                lx = "CK";
            }
            else if (billType == 301)
            {
                lx = "TH";
            }
            else if (billType == 401)
            {
                lx = "TK";
            }
        }
        String originBiz = (billType != null && (billType == 301 || billType == 401))
            ? "高值即入即出反向" : "高值即入即出";
        Date flowTime = bill.getAuditDate() != null ? bill.getAuditDate() : DateUtils.getNowDate();
        String tenantId = StringUtils.isNotEmpty(bill.getTenantId()) ? bill.getTenantId() : SecurityUtils.requiredScopedTenantIdForSql();
        for (StkIoBillEntry entry : bill.getStkIoBillEntryList())
        {
            if (entry == null || (entry.getDelFlag() != null && entry.getDelFlag() == 1))
            {
                continue;
            }
            if (entry.getQty() == null || entry.getQty().compareTo(BigDecimal.ZERO) == 0)
            {
                continue;
            }
            Long lineSupplerId = resolveInboundLineSupplierId(bill, entry);
            BigDecimal unitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
            BigDecimal amt = entry.getAmt();
            if (amt == null && unitPrice != null && entry.getQty() != null)
            {
                amt = unitPrice.multiply(entry.getQty());
            }
            if (amt == null)
            {
                amt = BigDecimal.ZERO;
            }
            HcCkFlow flow = new HcCkFlow();
            flow.setBillId(bill.getId());
            flow.setEntryId(entry.getId());
            flow.setWarehouseId(bill.getWarehouseId());
            flow.setMaterialId(entry.getMaterialId());
            flow.setBatchNo(entry.getBatchNo());
            flow.setBatchNumber(entry.getBatchNumber());
            flow.setQty(entry.getQty());
            flow.setUnitPrice(unitPrice);
            flow.setAmt(amt);
            flow.setBeginTime(entry.getBeginTime());
            flow.setEndTime(entry.getEndTime());
            flow.setMainBarcode(entry.getMainBarcode());
            flow.setSubBarcode(entry.getSubBarcode());
            flow.setSupplierId(lineSupplerId);
            flow.setFactoryId(entry.getMaterialFactoryId());
            flow.setLx(lx);
            flow.setOriginBusinessType(originBiz);
            flow.setKcNo(null);
            flow.setFlowTime(flowTime);
            flow.setDelFlag(0);
            flow.setCreateTime(DateUtils.getNowDate());
            flow.setCreateBy(SecurityUtils.getUserIdStr());
            flow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
            flow.setTenantId(tenantId);
            InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(
                flow, bill, entry, bill.getWarehouseId(), lineSupplerId, bill.getDepartmentId(), fdMaterialMapper);
            hcCkFlowMapper.insertHcCkFlow(flow);
        }
    }

    public String getSettlementBillNumber(String prefix, Integer billType)
    {
        synchronized (SETTLEMENT_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            String maxNum = stkIoBillMapper.selectMaxSettlementBillNo(prefix, billType);
            return FillRuleUtil.getNumber(prefix, maxNum, date);
        }
    }
}
