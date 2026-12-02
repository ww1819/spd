package com.spd.warehouse.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletResponse;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.spd.common.core.page.PageDomain;
import com.spd.common.core.page.TableSupport;
import com.spd.common.core.page.TotalInfo;
import com.spd.warehouse.vo.StkInventorySummaryVo;
import com.spd.warehouse.vo.StkInventoryVo;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.spd.common.annotation.Log;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.enums.BusinessType;
import com.spd.foundation.domain.FdMaterial;
import com.spd.department.availablestock.DepartmentApplyAvailableStockStrategy;
import com.spd.warehouse.domain.StkInventory;
import com.spd.warehouse.service.IStkInventoryService;
import com.spd.common.utils.poi.ExcelUtil;
import com.spd.common.utils.MaterialSearchKeywordUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.core.page.TableDataInfo;
import com.spd.common.constant.HttpStatus;
import com.spd.common.core.text.Convert;

/**
 * 库存明细Controller
 *
 * @author spd
 * @date 2023-12-17
 */
@RestController
@RequestMapping("/warehouse/inventory")
public class StkInventoryController extends BaseController
{
    @Autowired
    private IStkInventoryService stkInventoryService;

    @Autowired
    private DepartmentApplyAvailableStockStrategy departmentApplyAvailableStockStrategy;

    /**
     * 查询库存明细列表
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:list')")
    @GetMapping("/list")
    public TableDataInfo list(StkInventory stkInventory,
        @RequestParam(value = "factoryKeyword", required = false) String factoryKeyword,
        @RequestParam(value = "registerNo", required = false) String registerNo,
        @RequestParam(value = "createrName", required = false) String createrName)
    {
        if (stkInventory != null) {
            if (StringUtils.isNotEmpty(factoryKeyword)) {
                stkInventory.setFactoryKeyword(factoryKeyword.trim());
            }
            if (StringUtils.isNotEmpty(registerNo)) {
                stkInventory.setRegisterNo(registerNo.trim());
            }
            if (StringUtils.isNotEmpty(createrName)) {
                stkInventory.setCreaterName(createrName.trim());
            }
        }
        startPage();
        List<StkInventory> list = stkInventoryService.selectStkInventoryList(stkInventory);
        BigDecimal subTotalQty = BigDecimal.ZERO;
        BigDecimal subTotalAmt = BigDecimal.ZERO;
        if (list != null) {
            for (StkInventory inventory : list) {
                if (inventory.getQty() != null) {
                    subTotalQty = subTotalQty.add(inventory.getQty());
                }
                if (inventory.getAmt() != null) {
                    subTotalAmt = subTotalAmt.add(inventory.getAmt());
                }
            }
        }

        TotalInfo totalInfo = stkInventoryService.selectStkInventoryListTotal(stkInventory);
        if (totalInfo == null) {
            totalInfo = new TotalInfo();
        }
        totalInfo.setSubTotalQty(subTotalQty);
        totalInfo.setSubTotalAmt(subTotalAmt);
        Long total = new PageInfo<StkInventory>(list).getTotal();
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 弹窗/盘点等对账：仅需登录，查询逻辑与 {@link #list} 一致（租户由 Service 注入），避免无 warehouse:inventory:list 时 403。
     * 支持按主键 id 精确查一条（替代 GET /warehouse/inventory/:id 的 query 权限）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/pick/list")
    public TableDataInfo pickList(StkInventory stkInventory)
    {
        startPage();
        List<StkInventory> list = stkInventoryService.selectStkInventoryList(stkInventory);
        BigDecimal subTotalQty = BigDecimal.ZERO;
        BigDecimal subTotalAmt = BigDecimal.ZERO;
        if (list != null) {
            for (StkInventory inventory : list) {
                if (inventory.getQty() != null) {
                    subTotalQty = subTotalQty.add(inventory.getQty());
                }
                if (inventory.getAmt() != null) {
                    subTotalAmt = subTotalAmt.add(inventory.getAmt());
                }
            }
        }

        TotalInfo totalInfo = stkInventoryService.selectStkInventoryListTotal(stkInventory);
        if (totalInfo == null) {
            totalInfo = new TotalInfo();
        }
        totalInfo.setSubTotalQty(subTotalQty);
        totalInfo.setSubTotalAmt(subTotalAmt);
        Long total = new PageInfo<StkInventory>(list).getTotal();
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 盘点保存前对账：按库存主键批量返回 qty 等轻量字段（避免拉全仓库存）。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/pick/qty-by-ids")
    public AjaxResult pickQtyByIds(@RequestParam(value = "ids", required = false) String ids)
    {
        if (StringUtils.isEmpty(ids))
        {
            return success(Collections.emptyList());
        }
        String[] parts = ids.split(",");
        List<Long> idList = new ArrayList<>();
        for (String part : parts)
        {
            if (StringUtils.isEmpty(part))
            {
                continue;
            }
            Long id = Convert.toLong(part.trim(), null);
            if (id != null)
            {
                idList.add(id);
            }
        }
        if (idList.isEmpty())
        {
            return success(Collections.emptyList());
        }
        return success(stkInventoryService.selectStkInventoryRowsByIds(idList));
    }

    /**
     * 库存分布分析：按仓库/供应商/厂家/库房分类 SQL 聚合（避免拉全量明细导致超时）
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:list')")
    @GetMapping("/listDistribution")
    public AjaxResult listDistribution(StkInventory stkInventory)
    {
        if (stkInventory == null) {
            stkInventory = new StkInventory();
        }
        if (StringUtils.isEmpty(stkInventory.getDistributionGroupBy())) {
            stkInventory.setDistributionGroupBy("warehouse");
        }
        List<Map<String, Object>> list = stkInventoryService.selectStkInventoryDistribution(stkInventory);
        return success(list);
    }

    /**
     * 历史库存明细：用户输入时间点（含时分秒），按进销存结存口径查询截止该时刻的库存明细
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:list')")
    @GetMapping("/listHistory")
    public TableDataInfo listHistory(StkInventory stkInventory)
    {
        if (stkInventory == null) {
            stkInventory = new StkInventory();
        }
        if (StringUtils.isEmpty(stkInventory.getEndDate())) {
            TableDataInfo rsp = new TableDataInfo();
            rsp.setCode(HttpStatus.ERROR);
            rsp.setMsg("请选择历史库存时间点");
            return rsp;
        }
        String endDate = stkInventory.getEndDate().trim();
        if (endDate.length() == 10) {
            stkInventory.setEndDate(endDate + " 23:59:59");
        } else {
            stkInventory.setEndDate(endDate);
        }
        startPage();
        List<Map<String, Object>> list = stkInventoryService.selectHistoryInventoryList(stkInventory);
        BigDecimal subTotalQty = BigDecimal.ZERO;
        BigDecimal subTotalAmt = BigDecimal.ZERO;
        if (list != null) {
            for (Map<String, Object> row : list) {
                if (row == null) {
                    continue;
                }
                subTotalQty = subTotalQty.add(Convert.toBigDecimal(row.get("qty"), BigDecimal.ZERO));
                subTotalAmt = subTotalAmt.add(Convert.toBigDecimal(row.get("amt"), BigDecimal.ZERO));
            }
        }
        TotalInfo totalInfo = stkInventoryService.selectHistoryInventoryTotal(stkInventory);
        if (totalInfo == null) {
            totalInfo = new TotalInfo();
        }
        totalInfo.setSubTotalQty(subTotalQty);
        totalInfo.setSubTotalAmt(subTotalAmt);
        Long total = new PageInfo<>(list).getTotal();
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 查询库存明细汇总列表
     */
    @GetMapping("/listInventorySummary")
    public TableDataInfo listInventorySummary(StkInventory stkInventory)
    {
        List<Map<String, Object>> mapList = stkInventoryService.selectStkInventoryListSummary(stkInventory);
//        startPage();
        if (mapList == null) {
            mapList = new ArrayList<>();
        }
        List<StkInventorySummaryVo> summaryVoList = new ArrayList<StkInventorySummaryVo>();
        BigDecimal subTotalQty = BigDecimal.ZERO;
        BigDecimal subTotalAmt = BigDecimal.ZERO;
        for(Map<String, Object> map : mapList){
            if (map == null) {
                continue;
            }
            try {
                StkInventorySummaryVo inventoryVo = new StkInventorySummaryVo();
                Object idObj = map.get("id");
                if (idObj instanceof Long) {
                    inventoryVo.setId((Long) idObj);
                } else if (idObj != null) {
                    inventoryVo.setId(Long.valueOf(idObj.toString()));
                }

                Object materialCodeObj = map.get("materialCode");
                inventoryVo.setMaterialCode(materialCodeObj == null ? "" : materialCodeObj.toString());
                Object materialNameObj = map.get("materialName");
                inventoryVo.setMaterialName(materialNameObj == null ? "" : materialNameObj.toString());

                String materialModel = map.get("materialModel") == null ? "" : map.get("materialModel").toString();
                inventoryVo.setMaterialModel(materialModel);
                // MyBatis 聚合可能返回 Long/Double，强转 BigDecimal 会抛 ClassCastException，导致整页被 skip
                inventoryVo.setMaterialQty(Convert.toBigDecimal(map.get("materialQty"), BigDecimal.ZERO));

                Object materialSpeciObj = map.get("materialSpeci");
                inventoryVo.setMaterialSpeci(materialSpeciObj == null ? "" : materialSpeciObj.toString());
                inventoryVo.setMaterialAmt(Convert.toBigDecimal(map.get("materialAmt"), BigDecimal.ZERO));

                Object unitNameObj = map.get("unitName");
                inventoryVo.setUnitName(unitNameObj == null ? "" : unitNameObj.toString());
                inventoryVo.setUnitPrice(Convert.toBigDecimal(map.get("unitPrice")));

                Object warehouseNameObj = map.get("warehouseName");
                inventoryVo.setWarehouseName(warehouseNameObj == null ? "" : warehouseNameObj.toString());

                Object factoryNameObj = map.get("factoryName");
                inventoryVo.setFactoryName(factoryNameObj == null ? "" : factoryNameObj.toString());

                Object supplierNameObj = map.get("supplierName");
                inventoryVo.setSupplierName(supplierNameObj == null ? "" : supplierNameObj.toString());

                Object materialIsUseObj = map.get("materialIsUse");
                inventoryVo.setMaterialIsUse(materialIsUseObj == null ? "" : materialIsUseObj.toString());

                Object isBillingObj = map.get("isBilling");
                inventoryVo.setIsBilling(isBillingObj == null ? "" : isBillingObj.toString());
                Object registerNoObj = map.get("registerNo");
                inventoryVo.setRegisterNo(registerNoObj == null ? "" : registerNoObj.toString());
                Object periodDateObj = map.get("periodDate");
                inventoryVo.setPeriodDate(toUtilDate(periodDateObj));

                Object hisChargeItemCodeObj = map.get("hisChargeItemCode");
                inventoryVo.setHisChargeItemCode(hisChargeItemCodeObj == null ? "" : hisChargeItemCodeObj.toString());
                Object hisChargeItemNameObj = map.get("hisChargeItemName");
                inventoryVo.setHisChargeItemName(hisChargeItemNameObj == null ? "" : hisChargeItemNameObj.toString());
                Object hisChargeItemSpeciObj = map.get("hisChargeItemSpeci");
                inventoryVo.setHisChargeItemSpeci(hisChargeItemSpeciObj == null ? "" : hisChargeItemSpeciObj.toString());
                Object hisChargeItemUnitObj = map.get("hisChargeItemUnit");
                inventoryVo.setHisChargeItemUnit(hisChargeItemUnitObj == null ? "" : hisChargeItemUnitObj.toString());
                inventoryVo.setHisChargeItemPrice(Convert.toBigDecimal(map.get("hisChargeItemPrice"), null));

                summaryVoList.add(inventoryVo);

                BigDecimal materialQty = Convert.toBigDecimal(map.get("materialQty"), BigDecimal.ZERO);
                BigDecimal materialAmt = Convert.toBigDecimal(map.get("materialAmt"), BigDecimal.ZERO);
                subTotalQty = subTotalQty.add(materialQty);
                subTotalAmt = subTotalAmt.add(materialAmt);
            } catch (Exception e) {
                // 单行脏数据不应导致整页查询失败
                logger.error("库存明细汇总行组装失败", e);
                continue;
            }
        }
        Long total = Long.valueOf(summaryVoList.size());
        summaryVoList = subListPage(summaryVoList);
        TotalInfo totalInfo = stkInventoryService.selectStkInventoryListSummaryTotal(stkInventory);
        if (totalInfo == null) {
            totalInfo = new TotalInfo();
        }
        totalInfo.setSubTotalQty(subTotalQty);
        totalInfo.setSubTotalAmt(subTotalAmt);
        return getDataTable(summaryVoList,totalInfo, total);
    }

    /**
     * 仓库盘点盘盈弹窗：按仓库+耗材聚合的库存数量（与 {@link #listInventorySummary} 同源 SQL），全量返回不分页。
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:list')")
    @GetMapping("/stocktakingProfitQtySummary")
    public AjaxResult stocktakingProfitQtySummary(StkInventory stkInventory)
    {
        if (stkInventory == null || stkInventory.getWarehouseId() == null)
        {
            return error("仓库不能为空");
        }
        List<Map<String, Object>> mapList = stkInventoryService.selectStkInventoryListSummary(stkInventory);
        return success(mapList != null ? mapList : Collections.emptyList());
    }

    /**
     * 仓库盘点盘盈弹窗「当前库存」：与 {@link #stocktakingProfitQtySummary} 同源，仅需登录。
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/pick/stocktakingProfitQtySummary")
    public AjaxResult pickStocktakingProfitQtySummary(StkInventory stkInventory)
    {
        if (stkInventory == null || stkInventory.getWarehouseId() == null)
        {
            return error("仓库不能为空");
        }
        List<Map<String, Object>> mapList = stkInventoryService.selectStkInventoryListSummary(stkInventory);
        return success(mapList != null ? mapList : Collections.emptyList());
    }

    /**
     * 科室申领：按耗材聚合的全院可用库存（不按仓库过滤；计算策略见 DepartmentApplyAvailableStockStrategy）
     */
    @PreAuthorize("@ss.hasPermi('department:dApply:list') || @ss.hasPermi('department:dApply:add') || @ss.hasPermi('department:dApply:edit')")
    @GetMapping("/listDeptApplyAvailableStock")
    public TableDataInfo listDeptApplyAvailableStock(StkInventory stkInventory)
    {
        if (stkInventory == null) {
            stkInventory = new StkInventory();
        }
        normalizeDeptApplyStockMaterialQuery(stkInventory);
        applyDeptApplyAvailableStockSort(stkInventory);
        // 排序由 SQL 白名单控制，避免 PageHelper 把 camelCase 别名转成下划线后失效
        PageDomain pageDomain = TableSupport.buildPageRequest();
        Integer pageNum = pageDomain.getPageNum();
        Integer pageSize = pageDomain.getPageSize();
        Boolean reasonable = pageDomain.getReasonable();
        PageHelper.startPage(pageNum, pageSize).setReasonable(reasonable);
        List<Map<String, Object>> list = departmentApplyAvailableStockStrategy.listAggregated(stkInventory);
        return getDataTable(list);
    }

    /**
     * 仓库盘点选库存 / 盘点初始化：按仓库返回 qty&gt;0 的库存明细（口径与库存明细查询一致，含高值耗材；可选 materialIsUse 筛选）
     */
    @GetMapping("/listPDFilter")
    public TableDataInfo ListPDInventoryFilter(StkInventory stkInventory)
    {
        List<StkInventory> list = stkInventoryService.selectPDInventoryFilter(stkInventory);
        return getDataTable(list);
    }

    /**
     * 按仓库筛选实时库存耗材
     */
    @GetMapping("/listInventoryMaterialAll")
    public List<StkInventoryVo> listInventoryMaterialAll(StkInventory stkInventory)
    {
        List<StkInventory> stkInventoryList = stkInventoryService.selectStkMaterialList(stkInventory);
        List<StkInventoryVo> stkInventoryVos = new ArrayList<StkInventoryVo>();
        for(StkInventory list : stkInventoryList){
            StkInventoryVo stkInventoryVo = new StkInventoryVo();
            stkInventoryVo.setId(list.getId());
            FdMaterial material = list.getMaterial();
            if (material != null)
            {
                stkInventoryVo.setMaterialName(material.getName());
            }
            stkInventoryVos.add(stkInventoryVo);
        }
        return stkInventoryVos;
    }

    /**
     * 导出库存明细列表
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:export')")
    @Log(title = "库存明细", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, StkInventory stkInventory)
    {
        List<StkInventory> list = stkInventoryService.selectStkInventoryList(stkInventory);
        ExcelUtil<StkInventory> util = new ExcelUtil<StkInventory>(StkInventory.class);
        util.exportExcel(response, list, "库存明细数据");
    }

    /**
     * 库存预警列表（与 /{id} 区分，避免 listInventoryAlert 被当作 id）
     */
    @GetMapping("/listInventoryAlert")
    public TableDataInfo listInventoryAlert(StkInventory stkInventory)
    {
        startPage();
        List<Map<String, Object>> list = stkInventoryService.selectInventoryAlertList(stkInventory);
        return getDataTable(list);
    }

    /**
     * 有效期预警表列表（与 /{id} 区分，避免 listExpiryAlert 被当作 id）
     */
    @GetMapping("/listExpiryAlert")
    public TableDataInfo listExpiryAlert(StkInventory stkInventory)
    {
        try {
            startPage();
            List<Map<String, Object>> list = stkInventoryService.selectExpiryAlertList(stkInventory);
            return getDataTable(list);
        } catch (Exception e) {
            logger.error("查询有效期预警表失败", e);
            // 返回空结果，不显示错误信息
            TableDataInfo rspData = new TableDataInfo();
            rspData.setCode(HttpStatus.SUCCESS);
            rspData.setMsg("查询成功");
            rspData.setRows(new ArrayList<>());
            rspData.setTotal(0);
            return rspData;
        }
    }

    /**
     * 获取库存明细详细信息（id 仅数字，避免 listHistory 等路径被当成 id）
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:query')")
    @GetMapping("/{id:\\d+}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(stkInventoryService.selectStkInventoryById(id));
    }

    /**
     * 新增库存明细
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:add')")
    @Log(title = "库存明细", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody StkInventory stkInventory)
    {
        return toAjax(stkInventoryService.insertStkInventory(stkInventory));
    }

    /**
     * 修改库存明细
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:edit')")
    @Log(title = "库存明细", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody StkInventory stkInventory)
    {
        return toAjax(stkInventoryService.updateStkInventory(stkInventory));
    }

    /**
     * 删除库存明细
     */
    @PreAuthorize("@ss.hasPermi('warehouse:inventory:remove')")
    @Log(title = "库存明细", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(stkInventoryService.deleteStkInventoryByIds(ids));
    }

    private void normalizeDeptApplyStockMaterialQuery(StkInventory query) {
        if (query == null) {
            return;
        }
        if (StringUtils.isNotEmpty(query.getMaterialName())) {
            query.setMaterialName(MaterialSearchKeywordUtils.normalizeAndEscapeLike(query.getMaterialName()));
        }
        if (StringUtils.isNotEmpty(query.getMaterialSpeci())) {
            query.setMaterialSpeci(MaterialSearchKeywordUtils.normalizeAndEscapeLike(query.getMaterialSpeci()));
        }
        if (StringUtils.isNotEmpty(query.getMaterialModel())) {
            query.setMaterialModel(MaterialSearchKeywordUtils.normalizeAndEscapeLike(query.getMaterialModel()));
        }
        if (StringUtils.isNotEmpty(query.getWarehouseName())) {
            query.setWarehouseName(MaterialSearchKeywordUtils.normalizeAndEscapeLike(query.getWarehouseName()));
        }
    }

    /**
     * 科室申领可用库存表头排序白名单（写入 params，供 Mapper 动态 ORDER BY）。
     */
    private void applyDeptApplyAvailableStockSort(StkInventory query) {
        if (query == null) {
            return;
        }
        PageDomain pageDomain = TableSupport.buildPageRequest();
        String col = pageDomain.getOrderByColumn();
        if (StringUtils.isEmpty(col)) {
            return;
        }
        Map<String, String> allow = new HashMap<>();
        allow.put("warehouseName", "w.name");
        allow.put("materialCode", "m.code");
        allow.put("materialName", "m.name");
        allow.put("materialModel", "m.model");
        allow.put("unitName", "u.unit_name");
        allow.put("unitPrice", "unitPrice");
        allow.put("factoryName", "factoryName");
        String orderCol = allow.get(col);
        if (orderCol == null) {
            return;
        }
        String dir = "desc".equalsIgnoreCase(pageDomain.getIsAsc()) ? "desc" : "asc";
        query.getParams().put("deptApplyOrderCol", orderCol);
        query.getParams().put("deptApplyOrderDir", dir);
    }

    /** MySQL 8 驱动对 datetime 常返回 LocalDateTime，不能只认 java.util.Date */
    private static java.util.Date toUtilDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.util.Date) {
            return (java.util.Date) value;
        }
        if (value instanceof java.time.LocalDateTime) {
            java.time.LocalDateTime ldt = (java.time.LocalDateTime) value;
            return java.util.Date.from(ldt.atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
        if (value instanceof java.time.LocalDate) {
            java.time.LocalDate ld = (java.time.LocalDate) value;
            return java.util.Date.from(ld.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        }
        if (value instanceof java.time.Instant) {
            return java.util.Date.from((java.time.Instant) value);
        }
        try {
            String s = value.toString().trim();
            if (s.isEmpty()) {
                return null;
            }
            // 2099-12-12 / 2099-12-12T00:00 / 2099-12-12 00:00:00
            if (s.length() >= 10 && s.charAt(4) == '-' && s.charAt(7) == '-') {
                String day = s.substring(0, 10);
                java.time.LocalDate ld = java.time.LocalDate.parse(day);
                return java.util.Date.from(ld.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
            }
        } catch (Exception ignore) {
            // 解析失败时留空
        }
        return null;
    }
}
