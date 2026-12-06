package com.spd.datacenter.controller;

import com.github.pagehelper.PageInfo;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.page.TableDataInfo;
import com.spd.common.core.page.TotalInfo;
import com.spd.warehouse.domain.StkIoBill;
import com.spd.warehouse.service.IStkIoBillService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 全院出库统计
 */
@RestController
@RequestMapping("/datacenter/hospitalOutbound")
public class HospitalOutboundController extends BaseController
{
    @Qualifier("stkIoBillServiceImpl")
    @Autowired
    private IStkIoBillService stkIoBillService;

    /** 出库按科室汇总 */
    @GetMapping("/summaryByDept")
    public TableDataInfo summaryByDept(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalOutboundByDept(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalOutboundByDeptTotal(stkIoBill);
        return wrap(list, sums, total);
    }

    /** 出库按财务分类汇总 */
    @GetMapping("/summaryByFinance")
    public TableDataInfo summaryByFinance(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalOutboundByFinance(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalOutboundByFinanceTotal(stkIoBill);
        return wrap(list, sums, total);
    }

    /** 出库按库房分类汇总 */
    @GetMapping("/summaryByWarehouseCategory")
    public TableDataInfo summaryByWarehouseCategory(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalOutboundByWarehouseCategory(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalOutboundByWarehouseCategoryTotal(stkIoBill);
        return wrap(list, sums, total);
    }

    /** 出库明细 */
    @GetMapping("/outboundDetail")
    public TableDataInfo outboundDetail(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalOutboundDetail(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalOutboundDetailTotal(stkIoBill);
        return wrap(list, sums, total);
    }

    /** 科室领用排名 */
    @GetMapping("/deptConsumeRank")
    public TableDataInfo deptConsumeRank(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalDeptConsumeRank(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalDeptConsumeRankTotal(stkIoBill);
        return wrap(list, sums, total);
    }

    private TableDataInfo wrap(List<Map<String, Object>> list, Map<String, Object> sums, Long total)
    {
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list != null ? list : Collections.<Map<String, Object>>emptyList(), totalInfo, total);
    }
}
