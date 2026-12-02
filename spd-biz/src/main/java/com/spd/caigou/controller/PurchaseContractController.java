package com.spd.caigou.controller;

import com.spd.caigou.domain.PurchaseContract;
import com.spd.caigou.service.IPurchaseContractService;
import com.spd.common.annotation.Log;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.core.page.TableDataInfo;
import com.spd.common.enums.BusinessType;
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

    @PreAuthorize("@ss.hasPermi('caigou:contract:list') or @ss.hasPermi('caigou:contract:audit')")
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
