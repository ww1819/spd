package com.spd.caigou.controller;

import com.spd.caigou.domain.PurchaseContract;
import com.spd.caigou.domain.PurchaseContractReportDetail;
import com.spd.caigou.domain.PurchaseContractReportSummary;
import com.spd.caigou.service.IPurchaseContractService;
import com.spd.common.annotation.Log;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.core.page.TableDataInfo;
import com.spd.common.enums.BusinessType;
import com.spd.common.utils.poi.ExcelUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 采购合同
 */
@RestController
@RequestMapping("/caigou/contract")
public class PurchaseContractController extends BaseController {

    @Autowired
    private IPurchaseContractService purchaseContractService;

    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:audit')")
    @GetMapping("/list")
    public TableDataInfo list(PurchaseContract query) {
        startPage();
        List<PurchaseContract> list = purchaseContractService.selectPurchaseContractList(query);
        return getDataTable(list);
    }

    /** 合同报表明细表 */
    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:report')")
    @GetMapping("/report/detail")
    public TableDataInfo reportDetail(PurchaseContract query) {
        startPage();
        List<PurchaseContractReportDetail> list = purchaseContractService.selectReportDetailList(query);
        return getDataTable(list);
    }

    /** 合同报表汇总表（按供应商） */
    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:report')")
    @GetMapping("/report/summary")
    public TableDataInfo reportSummary(PurchaseContract query) {
        startPage();
        List<PurchaseContract> list = purchaseContractService.selectReportSummaryList(query);
        return getDataTable(list);
    }

    /** 导出合同报表明细表 */
    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:report')")
    @Log(title = "合同报表明细", businessType = BusinessType.EXPORT)
    @PostMapping("/report/exportDetail")
    public void exportDetail(HttpServletResponse response, PurchaseContract query) {
        List<PurchaseContractReportDetail> list = purchaseContractService.selectReportDetailList(query);
        ExcelUtil<PurchaseContractReportDetail> util = new ExcelUtil<>(PurchaseContractReportDetail.class);
        util.exportExcel(response, list, "合同明细表");
    }

    /** 导出合同报表汇总表 */
    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:report')")
    @Log(title = "合同报表汇总", businessType = BusinessType.EXPORT)
    @PostMapping("/report/exportSummary")
    public void exportSummary(HttpServletResponse response, PurchaseContract query) {
        List<PurchaseContract> list = purchaseContractService.selectReportSummaryList(query);
        List<PurchaseContractReportSummary> rows = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            PurchaseContract row = list.get(i);
            PurchaseContractReportSummary item = new PurchaseContractReportSummary();
            item.setIndex(i + 1);
            item.setSupplierName(row.getSupplierName());
            item.setContractAmt(row.getContractAmt());
            rows.add(item);
        }
        ExcelUtil<PurchaseContractReportSummary> util = new ExcelUtil<>(PurchaseContractReportSummary.class);
        util.exportExcel(response, rows, "合同汇总表");
    }

    @PreAuthorize("@ss.hasPermi('caigou:contract:list')")
    @Log(title = "采购合同", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody PurchaseContract bill) {
        PurchaseContract saved = purchaseContractService.insertPurchaseContract(bill);
        return success(saved);
    }

    @PreAuthorize("@ss.hasPermi('caigou:contract:list')")
    @Log(title = "采购合同", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody PurchaseContract bill) {
        return toAjax(purchaseContractService.updatePurchaseContract(bill));
    }

    /** 上传合同 PDF：前端先调 /common/upload，再把路径落到合同（追加到 pdf_files） */
    @PreAuthorize("@ss.hasPermi('caigou:contract:list')")
    @Log(title = "采购合同PDF", businessType = BusinessType.UPDATE)
    @PutMapping("/pdf")
    public AjaxResult uploadPdf(@RequestBody Map<String, Object> params) {
        Long id = params == null || params.get("id") == null ? null : Long.valueOf(String.valueOf(params.get("id")));
        String pdfFileName = params == null || params.get("pdfFileName") == null ? null : String.valueOf(params.get("pdfFileName"));
        String pdfFilePath = params == null || params.get("pdfFilePath") == null ? null : String.valueOf(params.get("pdfFilePath"));
        int rows = purchaseContractService.updateContractPdf(id, pdfFileName, pdfFilePath);
        if (rows <= 0) {
            return error("保存合同 PDF 失败");
        }
        // 返回最新单据（含 pdf_files），便于前端左侧附件列表同步
        return success(purchaseContractService.selectPurchaseContractById(id));
    }

    /** 删除合同单个 PDF 附件 */
    @PreAuthorize("@ss.hasPermi('caigou:contract:list')")
    @Log(title = "采购合同PDF删除", businessType = BusinessType.UPDATE)
    @DeleteMapping("/pdf")
    public AjaxResult removePdf(@RequestBody Map<String, Object> params) {
        Long id = params == null || params.get("id") == null ? null : Long.valueOf(String.valueOf(params.get("id")));
        String pdfFilePath = params == null || params.get("pdfFilePath") == null ? null : String.valueOf(params.get("pdfFilePath"));
        int rows = purchaseContractService.removeContractPdf(id, pdfFilePath);
        if (rows <= 0) {
            return error("删除合同 PDF 失败");
        }
        return success(purchaseContractService.selectPurchaseContractById(id));
    }

    @PreAuthorize("@ss.hasPermi('caigou:contract:list')")
    @Log(title = "采购合同提交", businessType = BusinessType.UPDATE)
    @PutMapping("/submit")
    public AjaxResult submit(@RequestBody Map<String, Object> params) {
        return toAjax(purchaseContractService.submitPurchaseContractByIds(parseIds(params)));
    }

    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:audit')")
    @Log(title = "采购合同审批", businessType = BusinessType.UPDATE)
    @PutMapping("/audit")
    public AjaxResult audit(@RequestBody Map<String, Object> params) {
        return toAjax(purchaseContractService.auditPurchaseContractByIds(parseIds(params)));
    }

    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:audit') or @ss.hasPermi('caigou:contract:report')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(purchaseContractService.selectPurchaseContractById(id));
    }

    @PreAuthorize("@ss.hasPermi('caigou:contract:list')")
    @Log(title = "采购合同", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(purchaseContractService.deletePurchaseContractByIds(ids));
    }

    private Long[] parseIds(Map<String, Object> params) {
        if (params == null || params.get("ids") == null) {
            return new Long[0];
        }
        Object idsObj = params.get("ids");
        if (idsObj instanceof List) {
            List<?> list = (List<?>) idsObj;
            Long[] ids = new Long[list.size()];
            for (int i = 0; i < list.size(); i++) {
                ids[i] = Long.valueOf(String.valueOf(list.get(i)));
            }
            return ids;
        }
        if (idsObj instanceof Long[]) {
            return (Long[]) idsObj;
        }
        if (idsObj.getClass().isArray()) {
            Object[] arr = (Object[]) idsObj;
            Long[] ids = new Long[arr.length];
            for (int i = 0; i < arr.length; i++) {
                ids[i] = Long.valueOf(String.valueOf(arr[i]));
            }
            return ids;
        }
        return new Long[] { Long.valueOf(String.valueOf(idsObj)) };
    }
}
