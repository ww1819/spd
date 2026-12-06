package com.spd.yj.controller;

import com.github.pagehelper.PageInfo;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.core.page.TableDataInfo;
import com.spd.common.core.page.TotalInfo;
import com.spd.common.utils.SecurityUtils;
import com.spd.warehouse.domain.StkIoBill;
import com.spd.warehouse.domain.StkIoStocktaking;
import com.spd.warehouse.service.IStkIoBillService;
import com.spd.warehouse.service.IStkIoStocktakingService;
import com.spd.yj.vo.MonthInitVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 月结初始化Controller
 *
 */
@RestController
@RequestMapping("/warehouse/yj")
public class MonthInitController extends BaseController
{
    @Qualifier("stkIoBillServiceImpl")
    @Autowired
    private IStkIoBillService stkIoBillService;

    @Autowired
    private IStkIoStocktakingService stkIoStocktakingService;

    /**
     * 查询月结初始化 / 月结存报表列表
     * SQL 字段：initAmount=期初，beginAmount=进项，endAmount=出项，settleRealityAmount=结存
     */
    @GetMapping("/monthInitDataList")
    public List<MonthInitVo> monthInitDataList(@RequestParam(value = "beginDate", required = false) String beginDate,
                                               @RequestParam(value = "endDate", required = false) String endDate,
                                               @RequestParam(value = "toStatDate", required = false) String toStatDate,
                                               @RequestParam(value = "toEndDate", required = false) String toEndDate,
                                               @RequestParam(value = "warehouseId", required = false) Long warehouseId)
    {
        List<MonthInitVo> monthInitVos = new ArrayList<MonthInitVo>();

        String rangeBegin = beginDate != null ? beginDate : toStatDate;
        String rangeEnd = endDate != null ? endDate : toEndDate;
        if (rangeBegin == null || rangeEnd == null) {
            return monthInitVos;
        }
        // 兼容旧入参：toStatDate/toEndDate 缺省时复用业务日期
        String periodBegin = toStatDate != null ? toStatDate : rangeBegin;
        String periodEnd = toEndDate != null ? toEndDate : rangeEnd;

        List<Map<String, Object>> mapList = stkIoBillService
                .selectMonthInitDataList(rangeBegin, rangeEnd, periodBegin, periodEnd, warehouseId);

        for (Map<String, Object> map : mapList) {
            if (map == null || map.get("wCategoryName") == null) {
                continue;
            }
            MonthInitVo monthInitVo = new MonthInitVo();
            monthInitVo.setwCategoryName(String.valueOf(map.get("wCategoryName")));
            // SQL：initAmount=期初；beginAmount=进项；endAmount=出项
            monthInitVo.setInitAmount(toBigDecimal(map.get("initAmount")));
            monthInitVo.setBeginAmount(toBigDecimal(map.get("beginAmount")));
            monthInitVo.setEndAmount(toBigDecimal(map.get("endAmount")));
            monthInitVo.setSettleAmount(toBigDecimal(map.get("settleAmount")));
            monthInitVo.setProfitAmount(toBigDecimal(map.get("profitAmount")));
            monthInitVo.setLoseAmount(toBigDecimal(map.get("loseAmount")));
            monthInitVo.setSettleRealityAmount(toBigDecimal(map.get("settleRealityAmount")));
            monthInitVo.setAdjustAmount(toBigDecimal(map.get("adjustAmount")));
            monthInitVos.add(monthInitVo);
        }

        return monthInitVos;
    }

    /**
     * 采购购入报表（按分类）：供应商 + 库房分类汇总数量/金额
     */
    @GetMapping("/purchaseInboundByCategory")
    public TableDataInfo purchaseInboundByCategory(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectPurchaseInboundByCategory(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectPurchaseInboundByCategoryTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 采购购入报表（按供应商）：购入/退货/净购入数量金额
     */
    @GetMapping("/purchaseInboundBySupplier")
    public TableDataInfo purchaseInboundBySupplier(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectPurchaseInboundBySupplier(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectPurchaseInboundBySupplierTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 科室领用报表：科室 + 库房分类汇总数量/金额（出库201/退库401净额）
     */
    @GetMapping("/deptConsumeByCategory")
    public TableDataInfo deptConsumeByCategory(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectDeptConsumeByCategory(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectDeptConsumeByCategoryTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 科室领用汇总报表：按科室汇总领用/退库/净领用数量金额（出库201/退库401）
     */
    @GetMapping("/deptConsumeSummary")
    public TableDataInfo deptConsumeSummary(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectDeptConsumeSummary(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectDeptConsumeSummaryTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list, totalInfo, total);
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    /**
     *
     * @param beginDate
     * @param endDate
     * @return
     */
    @GetMapping("/monthHandleData")
    public AjaxResult monthHandleData(@RequestParam(value = "beginDate",required = false) String beginDate,
                                      @RequestParam(value = "endDate",required = false) String endDate)
    {
        boolean flag = false;
        if(beginDate != null && endDate != null){
            List<StkIoBill> dataList = stkIoBillService.getMonthHandleDataList(beginDate,endDate);
            List<StkIoStocktaking> stockDataList = stkIoStocktakingService.getMonthHandleDataList(beginDate,endDate);

            for(StkIoBill data : dataList){
                StkIoBill stkIoBill = stkIoBillService.selectStkIoBillById(data.getId());

                stkIoBill.setIsMonthInit(1);//设为已月结
                stkIoBill.setUpdateBy(SecurityUtils.getUserIdStr());
                stkIoBill.setUpdateTime(new Date());
                stkIoBillService.updateStkIoBill(stkIoBill);
            }

            for(StkIoStocktaking data : stockDataList){
                StkIoStocktaking stkIoStocktaking = stkIoStocktakingService.selectStkIoStocktakingById(data.getId());
                stkIoStocktaking.setIsMonthInit(1);
                stkIoStocktaking.setUpdateBy(SecurityUtils.getUserIdStr());
                stkIoStocktaking.setUpdateTime(new Date());
                stkIoStocktakingService.updateStkIoStocktaking(stkIoStocktaking);
            }

            if(dataList.size() > 0 || stockDataList.size() > 0){
                flag = true;
            }
        }

        if(flag){
            return AjaxResult.success("操作成功",200);
        }else{
            return AjaxResult.warn("暂无数据");
        }
    }

    /**
     * 清除月结
     * @param beginDate
     * @param endDate
     * @return
     */
    @GetMapping("/monthClearData")
    public AjaxResult monthClearData(@RequestParam(value = "beginDate",required = false) String beginDate,
                                      @RequestParam(value = "endDate",required = false) String endDate)
    {
        boolean isFlag = false;
        if(beginDate != null && endDate != null){
            List<StkIoBill> dataList = stkIoBillService.getMonthHandleDataList(beginDate,endDate);
            List<StkIoStocktaking> stockDataList = stkIoStocktakingService.getMonthHandleDataList(beginDate,endDate);

            for(StkIoBill data : dataList){
                StkIoBill stkIoBill = stkIoBillService.selectStkIoBillById(data.getId());

                stkIoBill.setIsMonthInit(0);//清除
                stkIoBill.setUpdateBy(SecurityUtils.getUserIdStr());
                stkIoBill.setUpdateTime(new Date());
                stkIoBillService.updateStkIoBill(stkIoBill);
            }

            for(StkIoStocktaking data : stockDataList){
                StkIoStocktaking stkIoStocktaking = stkIoStocktakingService.selectStkIoStocktakingById(data.getId());
                stkIoStocktaking.setIsMonthInit(0);
                stkIoStocktaking.setUpdateBy(SecurityUtils.getUserIdStr());
                stkIoStocktaking.setUpdateTime(new Date());
                stkIoStocktakingService.updateStkIoStocktaking(stkIoStocktaking);
            }

            if(dataList.size() > 0 || stockDataList.size() > 0){
                isFlag = true;
            }
        }

        if(isFlag){
            return AjaxResult.success("操作成功",200);
        }else{
            return AjaxResult.warn("暂无数据");
        }
    }
}
