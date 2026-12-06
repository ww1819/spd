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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 全院入库统计
 */
@RestController
@RequestMapping("/datacenter/hospitalInbound")
public class HospitalInboundController extends BaseController
{
    @Qualifier("stkIoBillServiceImpl")
    @Autowired
    private IStkIoBillService stkIoBillService;

    /**
     * 采购汇总报表（按供应商）：入库/退货/净入库
     */
    @GetMapping("/summaryBySupplier")
    public TableDataInfo summaryBySupplier(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectPurchaseInboundBySupplier(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectPurchaseInboundBySupplierTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", remapSupplierSums(sums));
        return getDataTable(remapSupplierRows(list), totalInfo, total);
    }

    /**
     * 采购明细报表：入退货明细行
     */
    @GetMapping("/purchaseDetail")
    public TableDataInfo purchaseDetail(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalInboundDetail(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalInboundDetailTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 采购汇总报表（按产品）
     */
    @GetMapping("/summaryByMaterial")
    public TableDataInfo summaryByMaterial(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalInboundByMaterial(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalInboundByMaterialTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list, totalInfo, total);
    }

    /**
     * 产品采购排名
     */
    @GetMapping("/productPurchaseRank")
    public TableDataInfo productPurchaseRank(StkIoBill stkIoBill)
    {
        startPage();
        List<Map<String, Object>> list = stkIoBillService.selectHospitalProductPurchaseRank(stkIoBill);
        Long total = new PageInfo<>(list).getTotal();
        clearPage();
        Map<String, Object> sums = stkIoBillService.selectHospitalProductPurchaseRankTotal(stkIoBill);
        TotalInfo totalInfo = new TotalInfo();
        totalInfo.getParams().put("psiSums", sums != null ? sums : Collections.emptyMap());
        return getDataTable(list, totalInfo, total);
    }

    private static List<Map<String, Object>> remapSupplierRows(List<Map<String, Object>> list)
    {
        if (list == null || list.isEmpty())
        {
            return list;
        }
        for (Map<String, Object> row : list)
        {
            if (row == null)
            {
                continue;
            }
            if (!row.containsKey("inbound_qty") && row.containsKey("purchase_qty"))
            {
                row.put("inbound_qty", row.get("purchase_qty"));
            }
            if (!row.containsKey("inbound_amt") && row.containsKey("purchase_amt"))
            {
                row.put("inbound_amt", row.get("purchase_amt"));
            }
        }
        return list;
    }

    private static Map<String, Object> remapSupplierSums(Map<String, Object> sums)
    {
        if (sums == null || sums.isEmpty())
        {
            return Collections.emptyMap();
        }
        Map<String, Object> out = new HashMap<>(sums);
        if (!out.containsKey("inbound_qty") && out.containsKey("purchase_qty"))
        {
            out.put("inbound_qty", out.get("purchase_qty"));
        }
        if (!out.containsKey("inbound_amt") && out.containsKey("purchase_amt"))
        {
            out.put("inbound_amt", out.get("purchase_amt"));
        }
        return out;
    }
}
