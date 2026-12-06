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
 * 科室年度领用
 */
@RestController
@RequestMapping("/datacenter/deptAnnualConsume")
public class DeptAnnualConsumeController extends BaseController
{
    @Qualifier("stkIoBillServiceImpl")
    @Autowired
    private IStkIoBillService stkIoBillService;

    @GetMapping("/list")
    public TableDataInfo list(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectDeptAnnualConsume(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectDeptAnnualConsumeTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list != null ? list : Collections.<Map<String, Object>>emptyList(), totalInfo, total);
    }
}
