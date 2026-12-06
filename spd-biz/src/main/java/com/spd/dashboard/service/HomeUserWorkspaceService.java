package com.spd.dashboard.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.uuid.UUID7;
import com.spd.dashboard.mapper.HomeUserWorkspaceMapper;

/**
 * 首页默认风格（默认/完整/采购/库房/科室）、菜单点击统计
 */
@Service
public class HomeUserWorkspaceService
{
    private static final Set<String> SKIP_PATHS = new HashSet<String>(Arrays.asList(
        "/", "/index", "/login", "/register", "/sso-callback", "/404", "/401", "/user/profile"));

    @Autowired
    private HomeUserWorkspaceMapper homeUserWorkspaceMapper;

    public String currentHomeView()
    {
        Long userId = SecurityUtils.getUserId();
        if (userId == null)
        {
            return "simple";
        }
        String view = homeUserWorkspaceMapper.selectHomeView(userId, tenantKey());
        return normalizeView(view);
    }

    public void saveHomeView(String homeView)
    {
        Long userId = SecurityUtils.getUserId();
        if (userId == null)
        {
            throw new IllegalArgumentException("未登录");
        }
        String view = normalizeView(homeView);
        homeUserWorkspaceMapper.upsertHomeView(UUID7.generateUUID7(), userId, tenantKey(), view);
    }

    public void recordMenuHit(String rawPath, String rawTitle)
    {
        Long userId = SecurityUtils.getUserId();
        if (userId == null)
        {
            return;
        }
        String path = normalizePath(rawPath);
        if (path == null)
        {
            return;
        }
        String title = StringUtils.isEmpty(rawTitle) ? null : StringUtils.substring(rawTitle.trim(), 0, 64);
        homeUserWorkspaceMapper.upsertMenuHit(UUID7.generateUUID7(), userId, tenantKey(), path, title);
    }

    public List<Map<String, Object>> topMenus(int limit)
    {
        Long userId = SecurityUtils.getUserId();
        if (userId == null)
        {
            return new ArrayList<Map<String, Object>>();
        }
        int n = limit < 1 ? 16 : Math.min(limit, 48);
        List<Map<String, Object>> list = homeUserWorkspaceMapper.selectTopMenus(userId, tenantKey(), n);
        return list != null ? list : new ArrayList<Map<String, Object>>();
    }

    /**
     * 采购首页顶部指标（租户范围）。
     * pendingPriceCompareCount 暂无业务单据，固定 0。
     */
    public Map<String, Object> purchaseHomeStats()
    {
        Map<String, Object> body = new HashMap<String, Object>(12);
        long pendingIssue = 0L;
        long inTransit = 0L;
        long overdue = 0L;
        try
        {
            pendingIssue = homeUserWorkspaceMapper.countPendingIssuePurchaseApply();
        }
        catch (Exception ignored)
        {
            pendingIssue = 0L;
        }
        try
        {
            inTransit = homeUserWorkspaceMapper.countInTransitPurchaseOrder();
        }
        catch (Exception ignored)
        {
            inTransit = 0L;
        }
        try
        {
            overdue = homeUserWorkspaceMapper.countOverduePurchaseOrder();
        }
        catch (Exception ignored)
        {
            overdue = 0L;
        }
        body.put("pendingIssuePurchaseApplyCount", Long.valueOf(pendingIssue));
        body.put("inTransitPurchaseOrderCount", Long.valueOf(inTransit));
        body.put("overdueSupplierDeliveryCount", Long.valueOf(overdue));
        body.put("pendingPriceCompareCount", Long.valueOf(0L));

        long onTime = 0L;
        long due = 0L;
        try
        {
            Map<String, Object> sample = homeUserWorkspaceMapper.selectPurchaseArrivalOnTimeSample(90);
            if (sample != null)
            {
                onTime = toLong(sample.get("onTimeCount"));
                due = toLong(sample.get("dueCount"));
            }
        }
        catch (Exception ignored)
        {
            onTime = 0L;
            due = 0L;
        }
        body.put("arrivalOnTimeCount", Long.valueOf(onTime));
        body.put("arrivalDueCount", Long.valueOf(due));
        if (due <= 0L)
        {
            body.put("arrivalOnTimeRate", null);
            body.put("arrivalOnTimeRateText", "--");
        }
        else
        {
            BigDecimal rate = BigDecimal.valueOf(onTime)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(due), 1, RoundingMode.HALF_UP);
            body.put("arrivalOnTimeRate", rate);
            body.put("arrivalOnTimeRateText", rate.toPlainString() + "%");
        }
        return body;
    }

    /**
     * 库房首页顶部指标（租户范围）：待盘点/差异/移库/退货/超储。
     */
    public Map<String, Object> warehouseHomeStats()
    {
        Map<String, Object> body = new HashMap<String, Object>(10);
        long pendingStocktaking = 0L;
        long diffLine = 0L;
        long pendingTransfer = 0L;
        BigDecimal pendingReturnQty = BigDecimal.ZERO;
        long overstock = 0L;
        try
        {
            pendingStocktaking = homeUserWorkspaceMapper.countPendingStocktakingTask();
        }
        catch (Exception ignored)
        {
            pendingStocktaking = 0L;
        }
        try
        {
            diffLine = homeUserWorkspaceMapper.countStocktakingDiffLine();
        }
        catch (Exception ignored)
        {
            diffLine = 0L;
        }
        try
        {
            pendingTransfer = homeUserWorkspaceMapper.countPendingTransferBill();
        }
        catch (Exception ignored)
        {
            pendingTransfer = 0L;
        }
        try
        {
            BigDecimal qty = homeUserWorkspaceMapper.sumPendingReturnAcceptQty();
            if (qty != null)
            {
                pendingReturnQty = qty;
            }
        }
        catch (Exception ignored)
        {
            pendingReturnQty = BigDecimal.ZERO;
        }
        try
        {
            overstock = homeUserWorkspaceMapper.countOverstockMaterial();
        }
        catch (Exception ignored)
        {
            overstock = 0L;
        }
        body.put("pendingStocktakingTaskCount", Long.valueOf(pendingStocktaking));
        body.put("stocktakingDiffLineCount", Long.valueOf(diffLine));
        body.put("pendingTransferBillCount", Long.valueOf(pendingTransfer));
        body.put("pendingReturnAcceptQty", pendingReturnQty);
        body.put("overstockMaterialCount", Long.valueOf(overstock));
        return body;
    }

    private static long toLong(Object v)
    {
        if (v == null)
        {
            return 0L;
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
            return 0L;
        }
    }

    /**
     * 近 N 日 KPI 序列（租户级轻量聚合，供 sparkline / 较昨日）。库存不做历史趋势。
     */
    public Map<String, Object> kpiTrend(int days)
    {
        int n = days < 2 ? 7 : Math.min(days, 14);
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(n - 1);
        ZoneId zone = ZoneId.systemDefault();
        Date begin = Date.from(start.atStartOfDay(zone).toInstant());
        Date end = Date.from(today.atTime(23, 59, 59).atZone(zone).toInstant());
        List<String> dayList = new ArrayList<String>(n);
        Map<String, Integer> index = new HashMap<String, Integer>(n * 2);
        for (int i = 0; i < n; i++)
        {
            String key = start.plusDays(i).toString();
            dayList.add(key);
            index.put(key, Integer.valueOf(i));
        }
        BigDecimal[] inArr = zeros(n);
        BigDecimal[] outArr = zeros(n);
        BigDecimal[] retArr = zeros(n);
        BigDecimal[] applyArr = zeros(n);
        BigDecimal[] purchaseArr = zeros(n);
        BigDecimal[] outAmtArr = zeros(n);
        BigDecimal[] inAmtArr = zeros(n);
        List<Map<String, Object>> ioRows = homeUserWorkspaceMapper.selectHomeIoQtyTrendByDay(begin, end);
        fillTrend(ioRows, index, "inCount", inArr);
        fillTrend(ioRows, index, "outCount", outArr);
        fillTrend(ioRows, index, "returnCount", retArr);
        fillTrend(ioRows, index, "outAmt", outAmtArr);
        fillTrend(ioRows, index, "inAmt", inAmtArr);
        fillTrend(homeUserWorkspaceMapper.selectHomeApplyQtyTrendByDay(begin, end), index, "applyCount", applyArr);
        fillTrend(homeUserWorkspaceMapper.selectHomePurchaseQtyTrendByDay(begin, end), index, "purchaseCount", purchaseArr);

        Map<String, Object> body = new HashMap<String, Object>(16);
        body.put("days", dayList);
        body.put("inCount", asList(inArr));
        body.put("outCount", asList(outArr));
        body.put("returnCount", asList(retArr));
        body.put("applyCount", asList(applyArr));
        body.put("purchaseCount", asList(purchaseArr));
        body.put("outAmt", asList(outAmtArr));
        body.put("inAmt", asList(inAmtArr));
        int todayIdx = n - 1;
        int yIdx = n >= 2 ? n - 2 : 0;
        body.put("today", snapshot(inArr, outArr, retArr, applyArr, purchaseArr, todayIdx));
        body.put("yesterday", snapshot(inArr, outArr, retArr, applyArr, purchaseArr, yIdx));
        return body;
    }

    private static void fillTrend(List<Map<String, Object>> rows, Map<String, Integer> index,
        String field, BigDecimal[] target)
    {
        if (rows == null || rows.isEmpty())
        {
            return;
        }
        for (Map<String, Object> row : rows)
        {
            if (row == null)
            {
                continue;
            }
            Integer i = index.get(dayKey(mapGetIgnoreCase(row, "dayStr")));
            if (i == null)
            {
                // 兼容 MySQL 别名折叠为 day_str / daystr
                i = index.get(dayKey(mapGetIgnoreCase(row, "day_str")));
            }
            if (i == null)
            {
                continue;
            }
            Object val = mapGetIgnoreCase(row, field);
            if (val == null && field != null)
            {
                // outCount → out_count
                String snake = field.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
                val = mapGetIgnoreCase(row, snake);
            }
            target[i.intValue()] = nz(val);
        }
    }

    private static Object mapGetIgnoreCase(Map<String, Object> row, String key)
    {
        if (row == null || key == null)
        {
            return null;
        }
        if (row.containsKey(key))
        {
            return row.get(key);
        }
        for (Map.Entry<String, Object> e : row.entrySet())
        {
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(key))
            {
                return e.getValue();
            }
        }
        return null;
    }

    private static Map<String, Object> snapshot(BigDecimal[] inArr, BigDecimal[] outArr, BigDecimal[] retArr,
        BigDecimal[] applyArr, BigDecimal[] purchaseArr, int i)
    {
        Map<String, Object> m = new HashMap<String, Object>(8);
        m.put("inCount", inArr[i]);
        m.put("outCount", outArr[i]);
        m.put("returnCount", retArr[i]);
        m.put("applyCount", applyArr[i]);
        m.put("purchaseCount", purchaseArr[i]);
        return m;
    }

    private static List<BigDecimal> asList(BigDecimal[] arr)
    {
        List<BigDecimal> list = new ArrayList<BigDecimal>(arr.length);
        for (BigDecimal v : arr)
        {
            list.add(v != null ? v : BigDecimal.ZERO);
        }
        return list;
    }

    private static BigDecimal[] zeros(int n)
    {
        BigDecimal[] arr = new BigDecimal[n];
        for (int i = 0; i < n; i++)
        {
            arr[i] = BigDecimal.ZERO;
        }
        return arr;
    }

    private static String dayKey(Object v)
    {
        if (v == null)
        {
            return "";
        }
        String s = String.valueOf(v).trim();
        return s.length() >= 10 ? s.substring(0, 10) : s;
    }

    private static BigDecimal nz(Object v)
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

    private static String tenantKey()
    {
        String tenantId = SecurityUtils.getCustomerId();
        return tenantId == null ? "" : tenantId;
    }

    private static String normalizeView(String homeView)
    {
        if (homeView == null)
        {
            return "simple";
        }
        String v = homeView.trim().toLowerCase();
        if ("full".equals(v) || "complete".equals(v))
        {
            return "full";
        }
        if ("purchase".equals(v) || "warehouse".equals(v) || "department".equals(v))
        {
            return v;
        }
        return "simple";
    }

    /**
     * 首页顶部：供应商家数、供应目录种数、当月采购入库金额（元）。
     */
    public Map<String, Object> foundationOverviewStats()
    {
        Map<String, Object> body = new HashMap<String, Object>(8);
        long supplierCount = 0L;
        long catalogCount = 0L;
        BigDecimal purchaseAmt = BigDecimal.ZERO;
        try
        {
            supplierCount = homeUserWorkspaceMapper.countActiveSuppliers();
        }
        catch (Exception ignored)
        {
            supplierCount = 0L;
        }
        try
        {
            catalogCount = homeUserWorkspaceMapper.countSupplyCatalogMaterials();
        }
        catch (Exception ignored)
        {
            catalogCount = 0L;
        }
        try
        {
            LocalDate first = LocalDate.now().withDayOfMonth(1);
            LocalDate last = LocalDate.now();
            Date begin = Date.from(first.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date end = Date.from(last.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant());
            BigDecimal amt = homeUserWorkspaceMapper.sumMonthPurchaseInboundAmt(begin, end);
            if (amt != null)
            {
                purchaseAmt = amt;
            }
        }
        catch (Exception ignored)
        {
            purchaseAmt = BigDecimal.ZERO;
        }
        body.put("supplierCount", Long.valueOf(supplierCount));
        body.put("catalogCount", Long.valueOf(catalogCount));
        body.put("purchaseAmt", purchaseAmt);
        return body;
    }

    private static String normalizePath(String rawPath)
    {
        if (StringUtils.isEmpty(rawPath))
        {
            return null;
        }
        String path = rawPath.trim();
        int q = path.indexOf('?');
        if (q >= 0)
        {
            path = path.substring(0, q);
        }
        int hash = path.indexOf('#');
        if (hash >= 0)
        {
            path = path.substring(0, hash);
        }
        if (path.length() > 255 || !path.startsWith("/") || path.contains("..") || path.contains(" "))
        {
            return null;
        }
        if (path.length() > 1 && path.endsWith("/"))
        {
            path = path.substring(0, path.length() - 1);
        }
        if (SKIP_PATHS.contains(path) || path.startsWith("/redirect") || path.startsWith("/tenant-switch"))
        {
            return null;
        }
        return path;
    }
}
