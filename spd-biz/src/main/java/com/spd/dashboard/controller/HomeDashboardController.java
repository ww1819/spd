package com.spd.dashboard.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.core.page.TotalInfo;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.MoneyScaleUtils;
import com.spd.department.domain.BasApply;
import com.spd.department.vo.WarehouseApplyReminderRowVo;
import com.spd.department.vo.WarehousePurchaseReminderRowVo;
import com.spd.warehouse.vo.WarehouseNearExpiryReminderRowVo;
import com.spd.department.domain.DepPurchaseApply;
import com.spd.department.service.IBasApplyService;
import com.spd.department.service.IDepPurchaseApplyService;
import com.spd.department.service.IStkDepInventoryService;
import com.spd.department.vo.DepartmentNearExpiryReminderRowVo;
import com.spd.department.vo.DepartmentInventoryAlertReminderRowVo;
import com.spd.department.vo.DepartmentConsumeReminderRowVo;
import com.spd.his.service.IHisPatientChargeService;
import com.spd.department.service.IDeptBatchConsumeService;
import com.spd.foundation.domain.FdWarehouse;
import com.spd.foundation.support.TenantScopeHelper;
import com.spd.dashboard.service.HomeUserWorkspaceService;
import com.spd.warehouse.domain.StkInventory;
import com.spd.warehouse.domain.StkIoBill;
import com.spd.warehouse.service.IStkInventoryService;
import com.spd.warehouse.service.IStkIoBillService;

/**
 * 首页看板聚合数据：仅校验已登录，不校验各业务菜单权限，避免不同岗位人员打开首页即提示权限不足。
 * 数据口径与原先前端分别调用入退货/出退库/申领/申购/库存/消耗合计接口一致，仍受租户与数据范围 SQL 约束。
 */
@RestController
@RequestMapping("/dashboard/home")
public class HomeDashboardController extends BaseController
{
    @Autowired
    private TenantScopeHelper tenantScopeHelper;

    @Autowired
    @Qualifier("stkIoBillServiceImpl")
    private IStkIoBillService stkIoBillService;

    @Autowired
    private IDeptBatchConsumeService deptBatchConsumeService;

    @Autowired
    private IBasApplyService basApplyService;

    @Autowired
    private IDepPurchaseApplyService depPurchaseApplyService;

    @Autowired
    private IStkInventoryService stkInventoryService;

    @Autowired
    private IStkDepInventoryService stkDepInventoryService;

    @Autowired
    private IHisPatientChargeService hisPatientChargeService;

    @Autowired
    private HomeUserWorkspaceService homeUserWorkspaceService;

    /**
     * 个人默认首页风格（默认/完整/采购/库房/科室）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/pref")
    public AjaxResult homePref()
    {
        Map<String, Object> body = new HashMap<String, Object>(2);
        body.put("homeView", homeUserWorkspaceService.currentHomeView());
        return success(body);
    }

    /**
     * 保存个人默认首页风格。
     */
    @PreAuthorize("isAuthenticated()")
    @PutMapping("/pref")
    public AjaxResult saveHomePref(@RequestBody Map<String, String> body)
    {
        String view = body == null ? null : body.get("homeView");
        homeUserWorkspaceService.saveHomeView(view);
        Map<String, Object> res = new HashMap<String, Object>(2);
        res.put("homeView", homeUserWorkspaceService.currentHomeView());
        return success(res);
    }

    /**
     * 记录当前用户菜单点击（常用菜单统计）。
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/menuHit")
    public AjaxResult menuHit(@RequestBody Map<String, String> body)
    {
        String path = body == null ? null : body.get("path");
        String title = body == null ? null : body.get("title");
        homeUserWorkspaceService.recordMenuHit(path, title);
        return success();
    }

    /**
     * 当前用户最常用菜单。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/frequentMenus")
    public AjaxResult frequentMenus(@RequestParam(value = "limit", required = false) Integer limit)
    {
        return success(homeUserWorkspaceService.topMenus(limit == null ? 16 : limit.intValue()));
    }

    /**
     * 采购首页顶部指标（待下达/在途/逾期/及时率/待比价）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/purchaseHomeStats")
    public AjaxResult purchaseHomeStats()
    {
        return success(homeUserWorkspaceService.purchaseHomeStats());
    }

    /**
     * 库房首页顶部指标（待盘点/差异/移库/退货/超储）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/warehouseHomeStats")
    public AjaxResult warehouseHomeStats()
    {
        return success(homeUserWorkspaceService.warehouseHomeStats());
    }

    /**
     * 科室首页顶部指标（待审申领/在途收货/近效期/库存余量/近期消耗）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/departmentHomeStats")
    public AjaxResult departmentHomeStats()
    {
        Map<String, Object> body = new HashMap<String, Object>(10);
        long pendingApply = 0L;
        long unreceived = 0L;
        long nearExpiry = 0L;
        BigDecimal inventoryQty = BigDecimal.ZERO;
        long recentConsume = 0L;
        try
        {
            pendingApply = basApplyService.countPendingAuditApplyRequisition();
        }
        catch (Exception ignored)
        {
            pendingApply = 0L;
        }
        try
        {
            unreceived = stkIoBillService.countDepartmentUnreceivedReceiptReminder();
        }
        catch (Exception ignored)
        {
            unreceived = 0L;
        }
        try
        {
            nearExpiry = stkDepInventoryService.countDepartmentNearExpiryReminderMonitor();
        }
        catch (Exception ignored)
        {
            nearExpiry = 0L;
        }
        try
        {
            BigDecimal qty = stkDepInventoryService.sumDepartmentInventoryQtyMonitor();
            if (qty != null)
            {
                inventoryQty = qty;
            }
        }
        catch (Exception ignored)
        {
            inventoryQty = BigDecimal.ZERO;
        }
        try
        {
            recentConsume = deptBatchConsumeService.countRecentAuditedConsumeEntry(7);
        }
        catch (Exception ignored)
        {
            recentConsume = 0L;
        }
        body.put("pendingApplyAuditBillCount", Long.valueOf(pendingApply));
        body.put("unreceivedOutboundBillCount", Long.valueOf(unreceived));
        body.put("nearExpiryLineCount", Long.valueOf(nearExpiry));
        body.put("departmentInventoryQty", inventoryQty);
        body.put("recentConsumeEntryCount", Long.valueOf(recentConsume));
        return success(body);
    }

    /**
     * 近 N 日 KPI 趋势（轻量按日聚合，供首页 sparkline / 较昨日）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/kpiTrend")
    public AjaxResult kpiTrend(@RequestParam(value = "days", required = false) Integer days)
    {
        return success(homeUserWorkspaceService.kpiTrend(days == null ? 7 : days.intValue()));
    }

    /**
     * 科室待办计数（不拉明细列表）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/departmentReminderCounts")
    public AjaxResult departmentReminderCounts()
    {
        Map<String, Object> body = new HashMap<String, Object>(8);
        body.put("unreceivedBillCount", stkIoBillService.countDepartmentUnreceivedReceiptReminder());
        body.put("nearExpiryLineCount", stkDepInventoryService.countDepartmentNearExpiryReminderMonitor());
        body.put("inventoryAlertLineCount", stkDepInventoryService.countDepartmentInventoryAlertReminderMonitor());
        body.put("consumeLineCount", hisPatientChargeService.countDepartmentConsumeReminderMonitor());
        return success(body);
    }

    /**
     * 仓库采购情况图：按仓库、按月的入退货金额合计 + 出退库金额合计（与首页原逻辑一致：纯日期区间）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/warehousePurchase")
    public AjaxResult warehousePurchase(@RequestParam(value = "year", required = false) Integer year)
    {
        int y = year != null ? year : LocalDate.now().getYear();
        List<FdWarehouse> warehouses = scopedWarehouses();
        List<String> monthLabels = new ArrayList<>(12);
        for (int m = 1; m <= 12; m++)
        {
            monthLabels.add(m + "月");
        }
        Map<String, Object> body = new HashMap<>(4);
        body.put("year", y);
        body.put("monthLabels", monthLabels);
        if (warehouses == null || warehouses.isEmpty())
        {
            body.put("warehouses", new ArrayList<>());
            body.put("series", new ArrayList<>());
            return success(body);
        }
        int whCount = warehouses.size();
        BigDecimal[][] amtMatrix = new BigDecimal[whCount][12];
        BigDecimal[][] qtyMatrix = new BigDecimal[whCount][12];
        for (int wi = 0; wi < whCount; wi++)
        {
            for (int mi = 0; mi < 12; mi++)
            {
                amtMatrix[wi][mi] = BigDecimal.ZERO;
                qtyMatrix[wi][mi] = BigDecimal.ZERO;
            }
        }
        List<Long> whIds = warehouses.stream().map(FdWarehouse::getId).filter(Objects::nonNull).collect(Collectors.toList());
        ZoneId zone = ZoneId.systemDefault();
        for (int mi = 0; mi < 12; mi++)
        {
            YearMonth ym = YearMonth.of(y, mi + 1);
            LocalDate first = ym.atDay(1);
            LocalDate last = ym.atEndOfMonth();
            ZonedDateTime zStart = first.atStartOfDay(zone);
            ZonedDateTime zEnd = last.atTime(23, 59, 59).atZone(zone);
            Date begin = Date.from(zStart.toInstant());
            Date end = Date.from(zEnd.toInstant());
            List<Map<String, Object>> aggRows = stkIoBillService.selectHomeWarehousePurchaseMonthAgg(begin, end, whIds);
            Map<Long, Map<String, Object>> byWh = new HashMap<>(Math.max(16, aggRows.size() * 2));
            for (Map<String, Object> row : aggRows)
            {
                Long wid = toLongKey(row.get("warehouseId"));
                if (wid != null)
                {
                    byWh.put(wid, row);
                }
            }
            for (int wi = 0; wi < whCount; wi++)
            {
                FdWarehouse wh = warehouses.get(wi);
                Map<String, Object> row = wh.getId() != null ? byWh.get(wh.getId()) : null;
                BigDecimal rthQty = BigDecimal.ZERO;
                BigDecimal rthAmt = BigDecimal.ZERO;
                BigDecimal ctkQty = BigDecimal.ZERO;
                BigDecimal ctkAmt = BigDecimal.ZERO;
                if (row != null)
                {
                    rthQty = nzBig(row.get("rthQty"));
                    rthAmt = nzBig(row.get("rthAmt"));
                    ctkQty = nzBig(row.get("ctkQty"));
                    ctkAmt = nzBig(row.get("ctkAmt"));
                }
                BigDecimal amount = rthAmt.abs().add(ctkAmt.abs()).setScale(MoneyScaleUtils.DEFAULT_SCALE, RoundingMode.HALF_UP);
                BigDecimal qty = rthQty.abs().add(ctkQty.abs()).setScale(MoneyScaleUtils.DEFAULT_SCALE, RoundingMode.HALF_UP);
                amtMatrix[wi][mi] = amount;
                qtyMatrix[wi][mi] = qty;
            }
        }
        List<Map<String, Object>> whBrief = new ArrayList<>();
        for (FdWarehouse w : warehouses)
        {
            Map<String, Object> m = new HashMap<>(2);
            m.put("id", w.getId());
            m.put("name", w.getName());
            whBrief.add(m);
        }
        List<Map<String, Object>> series = new ArrayList<>();
        for (int wi = 0; wi < whCount; wi++)
        {
            FdWarehouse wh = warehouses.get(wi);
            Map<String, Object> row = new HashMap<>(6);
            row.put("warehouseId", wh.getId());
            row.put("warehouseName", wh.getName());
            List<BigDecimal> amounts = new ArrayList<>(12);
            List<BigDecimal> qtys = new ArrayList<>(12);
            for (int mi = 0; mi < 12; mi++)
            {
                amounts.add(amtMatrix[wi][mi]);
                qtys.add(qtyMatrix[wi][mi]);
            }
            row.put("amounts", amounts);
            row.put("qtys", qtys);
            series.add(row);
        }
        body.put("warehouses", whBrief);
        body.put("series", series);
        return success(body);
    }

    /**
     * 科室使用记录图：每月出退库合计（领用）+ 已审核科室消耗合计（消耗）。
     * 使用全年两次按月聚合查询（租户级、不含出退库科室数据范围过滤），与仓库采购图一致避免 N×12 次调用及误带 params 范围。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/departmentUsage")
    public AjaxResult departmentUsage(@RequestParam(value = "year", required = false) Integer year)
    {
        int y = year != null ? year : LocalDate.now().getYear();
        List<String> monthLabels = new ArrayList<>(12);
        for (int m = 1; m <= 12; m++)
        {
            monthLabels.add(m + "月");
        }
        BigDecimal[] receiveQty = new BigDecimal[12];
        BigDecimal[] receiveAmt = new BigDecimal[12];
        BigDecimal[] consumeQty = new BigDecimal[12];
        BigDecimal[] consumeAmt = new BigDecimal[12];
        for (int i = 0; i < 12; i++)
        {
            receiveQty[i] = BigDecimal.ZERO;
            receiveAmt[i] = BigDecimal.ZERO;
            consumeQty[i] = BigDecimal.ZERO;
            consumeAmt[i] = BigDecimal.ZERO;
        }
        ZoneId zone = ZoneId.systemDefault();
        LocalDate yStart = LocalDate.of(y, 1, 1);
        LocalDate yEnd = LocalDate.of(y, 12, 31);
        Date yearBegin = Date.from(yStart.atStartOfDay(zone).toInstant());
        Date yearEnd = Date.from(yEnd.atTime(23, 59, 59).atZone(zone).toInstant());
        List<Map<String, Object>> recvRows = stkIoBillService.selectHomeDepartmentReceiveYearMonthAgg(yearBegin, yearEnd);
        List<Map<String, Object>> consRows = deptBatchConsumeService.selectHomeDepartmentConsumeYearMonthAgg(yearBegin, yearEnd);
        if (recvRows != null)
        {
            for (Map<String, Object> row : recvRows)
            {
                if (row == null)
                {
                    continue;
                }
                int mi = monthIndexFromAggRow(row.get("monthNum"));
                if (mi >= 0)
                {
                    receiveQty[mi] = nzBig(row.get("receiveQty")).abs().setScale(MoneyScaleUtils.DEFAULT_SCALE, RoundingMode.HALF_UP);
                    receiveAmt[mi] = nzBig(row.get("receiveAmt")).abs().setScale(MoneyScaleUtils.DEFAULT_SCALE, RoundingMode.HALF_UP);
                }
            }
        }
        if (consRows != null)
        {
            for (Map<String, Object> row : consRows)
            {
                if (row == null)
                {
                    continue;
                }
                int mi = monthIndexFromAggRow(row.get("monthNum"));
                if (mi >= 0)
                {
                    consumeQty[mi] = nzBig(row.get("consumeQty")).setScale(MoneyScaleUtils.DEFAULT_SCALE, RoundingMode.HALF_UP);
                    consumeAmt[mi] = nzBig(row.get("consumeAmt")).setScale(MoneyScaleUtils.DEFAULT_SCALE, RoundingMode.HALF_UP);
                }
            }
        }
        Map<String, Object> body = new HashMap<>(8);
        body.put("year", y);
        body.put("monthLabels", monthLabels);
        body.put("receiveQty", asList(receiveQty));
        body.put("receiveAmt", asList(receiveAmt));
        body.put("consumeQty", asList(consumeQty));
        body.put("consumeAmt", asList(consumeAmt));
        return success(body);
    }

    /**
     * 今日统计：入库量、出库量、退库量、申领明细量、申购明细量、库存总数量（口径同原首页）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/todayStats")
    public AjaxResult todayStats(@RequestParam(value = "day", required = false) String day)
    {
        LocalDate d;
        try
        {
            d = StringUtils.isNotEmpty(day) ? LocalDate.parse(day.trim()) : LocalDate.now();
        }
        catch (Exception e)
        {
            d = LocalDate.now();
        }
        String dayStr = d.toString();
        SimpleDateFormat dtFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Date begin;
        Date end;
        try
        {
            begin = dtFmt.parse(dayStr + " 00:00:00");
            end = dtFmt.parse(dayStr + " 23:59:59");
        }
        catch (ParseException e)
        {
            return error("日期格式无效");
        }
        StkIoBill inQ = new StkIoBill();
        inQ.setBeginDate(begin);
        inQ.setEndDate(end);
        inQ.setBillType(101);
        TotalInfo inTotal = stkIoBillService.selectRTHStkIoBillListTotal(inQ);

        StkIoBill outQ = new StkIoBill();
        outQ.setBeginDate(begin);
        outQ.setEndDate(end);
        outQ.setBillType(201);
        stkIoBillService.applyCtkDepartmentScopeToQuery(outQ);
        TotalInfo outTotal = stkIoBillService.selectCTKStkIoBillListTotal(outQ);

        StkIoBill retQ = new StkIoBill();
        retQ.setBeginDate(begin);
        retQ.setEndDate(end);
        retQ.setBillType(401);
        stkIoBillService.applyCtkDepartmentScopeToQuery(retQ);
        TotalInfo retTotal = stkIoBillService.selectCTKStkIoBillListTotal(retQ);

        BasApply basApply = new BasApply();
        basApply.setApplyBillDate(java.sql.Date.valueOf(d));
        basApply.setBillType(1);
        basApply.setApplyBillStatus(2);
        basApplyService.applyDepartmentScopeToQuery(basApply);
        if (StringUtils.isEmpty(basApply.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId()))
        {
            basApply.setTenantId(SecurityUtils.getCustomerId());
        }
        BigDecimal applySum = basApplyService.selectBasApplyEntryQtySum(basApply);

        DepPurchaseApply purchase = new DepPurchaseApply();
        purchase.setPurchaseBillDate(java.sql.Date.valueOf(d));
        purchase.setPurchaseBillStatus(2);
        depPurchaseApplyService.applyDepartmentScopeToQuery(purchase);
        if (StringUtils.isEmpty(purchase.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId()))
        {
            purchase.setTenantId(SecurityUtils.getCustomerId());
        }
        BigDecimal purchaseSum = depPurchaseApplyService.selectDepPurchaseApplyEntryQtySum(purchase);

        StkInventory invQ = new StkInventory();
        TotalInfo invTotal = stkInventoryService.selectStkInventoryListTotal(invQ);

        Map<String, Object> body = new HashMap<>(12);
        body.put("day", dayStr);
        body.put("inCount", tableTotalQty(inTotal));
        body.put("outCount", tableTotalQty(outTotal));
        body.put("returnCount", Math.abs(tableTotalQty(retTotal)));
        body.put("applyCount", applySum != null ? applySum : BigDecimal.ZERO);
        body.put("purchaseCount", purchaseSum != null ? purchaseSum : BigDecimal.ZERO);
        body.put("inventoryQty", tableTotalQty(invTotal));
        try
        {
            Map<String, Object> overview = homeUserWorkspaceService.foundationOverviewStats();
            if (overview != null)
            {
                body.put("supplierCount", overview.get("supplierCount"));
                body.put("catalogCount", overview.get("catalogCount"));
                body.put("purchaseAmt", overview.get("purchaseAmt"));
            }
        }
        catch (Exception ignored)
        {
            body.put("supplierCount", Long.valueOf(0L));
            body.put("catalogCount", Long.valueOf(0L));
            body.put("purchaseAmt", BigDecimal.ZERO);
        }
        return success(body);
    }

    /**
     * 出库统计占比：当月已审核出退库（201/401）按耗材财务分类汇总金额（退库冲减），与入库财务分类图口径对称。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/outboundFinanceCategoryProportion")
    public AjaxResult outboundFinanceCategoryProportion()
    {
        List<Map<String, Object>> list = stkIoBillService.selectBiScreenOutboundFinanceCategoryMonth(null);
        return success(list);
    }

    /**
     * 库存结构占比（兼容旧路径）：当月已审核出退库（201/401）按耗材库房分类汇总金额（退库冲减）。
     * 首页饼图已改走 {@link #inventoryWarehouseCategoryProportion()}。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/outboundWarehouseCategoryProportion")
    public AjaxResult outboundWarehouseCategoryProportion()
    {
        List<Map<String, Object>> list = stkIoBillService.selectBiScreenOutboundWarehouseCategoryMonth(null);
        return success(list);
    }

    /**
     * 库存结构占比：当前库存（qty>0）按耗材库房分类汇总金额，含高值/低值/检验试剂等全部有库存的分类。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/inventoryWarehouseCategoryProportion")
    public AjaxResult inventoryWarehouseCategoryProportion()
    {
        StkInventory q = new StkInventory();
        q.setDistributionGroupBy("warehouseCategory");
        List<Map<String, Object>> dist = stkInventoryService.selectStkInventoryDistribution(q);
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        if (dist != null)
        {
            for (Map<String, Object> row : dist)
            {
                if (row == null)
                {
                    continue;
                }
                Map<String, Object> item = new HashMap<String, Object>(4);
                Object name = firstMapVal(row, "groupName", "groupname");
                item.put("warehouseCategoryName", name != null ? String.valueOf(name) : "未分类");
                Object amt = firstMapVal(row, "amt", "AMT");
                item.put("totalAmt", amt != null ? amt : BigDecimal.ZERO);
                list.add(item);
            }
        }
        return success(list);
    }

    /**
     * 入库统计占比：当月已审核入退货（101/301）按耗材财务分类汇总金额（退货冲减）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/inboundFinanceCategoryProportion")
    public AjaxResult inboundFinanceCategoryProportion()
    {
        List<Map<String, Object>> list = stkIoBillService.selectBiScreenInboundFinanceCategoryMonth(null);
        return success(list);
    }

    /**
     * 仓库消息提醒：当前用户科室数据范围内，待审核申领单（bill_type=1）与待审核申购单单据数（与各自审核列表口径一致）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/warehouseReminderCounts")
    public AjaxResult warehouseReminderCounts()
    {
        long pendingApply = basApplyService.countPendingAuditApplyRequisition();
        long pendingPurchase = depPurchaseApplyService.countPendingAuditPurchaseApply();
        long nearExpiryLines = stkInventoryService.countWarehouseNearExpiryReminderLines();
        long inventoryAlertLines = stkInventoryService.countWarehouseInventoryAlertReminderLines();
        Map<String, Object> body = new HashMap<>(8);
        body.put("pendingApplyBillCount", pendingApply);
        body.put("pendingPurchaseBillCount", pendingPurchase);
        body.put("nearExpiryInventoryLineCount", nearExpiryLines);
        body.put("inventoryAlertLineCount", inventoryAlertLines);
        return success(body);
    }

    /**
     * 消息提醒：待出库申领单列表（含关联已审核出库时间），仅登录；科室数据范围与申领列表一致。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/warehouseReminderApplyList")
    public AjaxResult warehouseReminderApplyList()
    {
        List<WarehouseApplyReminderRowVo> list = basApplyService.selectWarehouseReminderApplyMonitorList();
        return success(list);
    }

    /**
     * 消息提醒：科室申购监控列表（待审核/已审核，仅登录；科室数据范围与申购审核列表一致）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/warehouseReminderPurchaseList")
    public AjaxResult warehouseReminderPurchaseList()
    {
        List<WarehousePurchaseReminderRowVo> list = depPurchaseApplyService.selectWarehouseReminderPurchaseMonitorList();
        return success(list);
    }

    /**
     * 消息提醒：仓库库存近效期明细（有效期距今天在 30 天及以内且未过期，仅登录）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/warehouseReminderNearExpiryList")
    public AjaxResult warehouseReminderNearExpiryList()
    {
        List<WarehouseNearExpiryReminderRowVo> list = stkInventoryService.selectWarehouseNearExpiryReminderList();
        return success(list);
    }

    /**
     * 消息提醒：库存预警明细（与库存查询「库存预警」一致，仅「预警」行，最多 500 条，仅登录）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/warehouseReminderInventoryAlertList")
    public AjaxResult warehouseReminderInventoryAlertList()
    {
        List<Map<String, Object>> list = stkInventoryService.selectWarehouseInventoryAlertReminderList();
        return success(list);
    }

    /**
     * 科室消息提醒：未收货确认的已审核出库单（与「科室收货确认」列表口径一致；billCount 为全量计数，bills 最多 500 条）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/departmentReminderUnreceivedReceipt")
    public AjaxResult departmentReminderUnreceivedReceipt()
    {
        long billCount = stkIoBillService.countDepartmentUnreceivedReceiptReminder();
        List<StkIoBill> bills = stkIoBillService.selectDepartmentUnreceivedReceiptReminderList();
        Map<String, Object> body = new HashMap<>(4);
        body.put("billCount", billCount);
        body.put("bills", bills);
        return success(body);
    }

    /**
     * 消息提醒：科室近效期库存明细（与科室库存查询「近效期」一致；lineCount 全量，lines 最多 500 条）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/departmentReminderNearExpiryList")
    public AjaxResult departmentReminderNearExpiryList()
    {
        long lineCount = stkDepInventoryService.countDepartmentNearExpiryReminderMonitor();
        List<DepartmentNearExpiryReminderRowVo> lines = stkDepInventoryService.selectDepartmentNearExpiryReminderMonitorList();
        Map<String, Object> body = new HashMap<>(4);
        body.put("lineCount", lineCount);
        body.put("lines", lines);
        return success(body);
    }

    /**
     * 消息提醒：科室库存预警明细（与科室库存查询「科室库存预警」Tab 口径一致；lineCount 全量，lines 最多 500 条）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/departmentReminderInventoryAlertList")
    public AjaxResult departmentReminderInventoryAlertList()
    {
        long lineCount = stkDepInventoryService.countDepartmentInventoryAlertReminderMonitor();
        List<DepartmentInventoryAlertReminderRowVo> lines = stkDepInventoryService.selectDepartmentInventoryAlertReminderMonitorList();
        Map<String, Object> body = new HashMap<>(4);
        body.put("lineCount", lineCount);
        body.put("lines", lines);
        return success(body);
    }

    /**
     * 消息提醒：科室销提醒（HIS 计费镜像待处理低值行；lineCount 全量，lines 最多 500 条）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/departmentReminderConsumeList")
    public AjaxResult departmentReminderConsumeList()
    {
        long lineCount = hisPatientChargeService.countDepartmentConsumeReminderMonitor();
        List<DepartmentConsumeReminderRowVo> lines = hisPatientChargeService.selectDepartmentConsumeReminderMonitorList();
        Map<String, Object> body = new HashMap<>(4);
        body.put("lineCount", lineCount);
        body.put("lines", lines);
        return success(body);
    }

    private static List<BigDecimal> asList(BigDecimal[] arr)
    {
        List<BigDecimal> list = new ArrayList<>(arr.length);
        for (BigDecimal v : arr)
        {
            list.add(v != null ? v : BigDecimal.ZERO);
        }
        return list;
    }

    private static double tableTotalQty(TotalInfo ti)
    {
        if (ti == null)
        {
            return 0d;
        }
        BigDecimal raw = ti.getTotalQty() != null ? ti.getTotalQty() : ti.getSubTotalQty();
        double n = raw != null ? raw.doubleValue() : 0d;
        return Double.isFinite(n) ? n : 0d;
    }

    /** 聚合行 monthNum（MySQL MONTH）：合法则返回 0–11 的下标，否则 -1 */
    private static int monthIndexFromAggRow(Object monthNum)
    {
        if (monthNum == null)
        {
            return -1;
        }
        int m;
        if (monthNum instanceof Number)
        {
            m = ((Number) monthNum).intValue();
        }
        else
        {
            try
            {
                m = Integer.parseInt(String.valueOf(monthNum));
            }
            catch (Exception e)
            {
                return -1;
            }
        }
        if (m < 1 || m > 12)
        {
            return -1;
        }
        return m - 1;
    }

    private static Long toLongKey(Object v)
    {
        if (v == null)
        {
            return null;
        }
        if (v instanceof Long)
        {
            return (Long) v;
        }
        if (v instanceof Number)
        {
            return ((Number) v).longValue();
        }
        try
        {
            return Long.parseLong(String.valueOf(v));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static BigDecimal nzBig(Object v)
    {
        if (v == null)
        {
            return BigDecimal.ZERO;
        }
        if (v instanceof BigDecimal)
        {
            return (BigDecimal) v;
        }
        if (v instanceof Number)
        {
            return BigDecimal.valueOf(((Number) v).doubleValue());
        }
        try
        {
            return new BigDecimal(String.valueOf(v));
        }
        catch (Exception e)
        {
            return BigDecimal.ZERO;
        }
    }

    /**
     * 首页「仓库采购情况」用仓库列表。
     * 非租户超管时优先按 sys_user_warehouse 等个人仓库范围过滤；若个人范围为空列表（未绑定仓库），
     * 仍回退为当前租户全部仓库，避免首页图表无系列、与「今日统计」等租户级汇总口径脱节。
     */
    private List<FdWarehouse> scopedWarehouses()
    {
        return tenantScopeHelper.selectScopedWarehousesForHomeDashboard();
    }

    private static Object firstMapVal(Map<String, Object> row, String... keys)
    {
        if (row == null || keys == null)
        {
            return null;
        }
        for (String key : keys)
        {
            if (key == null)
            {
                continue;
            }
            if (row.containsKey(key) && row.get(key) != null && !"".equals(String.valueOf(row.get(key))))
            {
                return row.get(key);
            }
        }
        for (Map.Entry<String, Object> e : row.entrySet())
        {
            if (e.getKey() == null || e.getValue() == null)
            {
                continue;
            }
            for (String key : keys)
            {
                if (key != null && key.equalsIgnoreCase(e.getKey()) && !"".equals(String.valueOf(e.getValue())))
                {
                    return e.getValue();
                }
            }
        }
        return null;
    }
}
