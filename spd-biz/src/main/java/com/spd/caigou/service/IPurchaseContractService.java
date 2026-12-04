package com.spd.caigou.service;

import com.spd.caigou.domain.PurchaseContract;
import com.spd.caigou.domain.PurchaseContractReportDetail;

import java.util.List;

/**
 * 采购合同
 */
public interface IPurchaseContractService {

    PurchaseContract selectPurchaseContractById(Long id);

    List<PurchaseContract> selectPurchaseContractList(PurchaseContract query);

    List<PurchaseContractReportDetail> selectReportDetailList(PurchaseContract query);

    List<PurchaseContract> selectReportSummaryList(PurchaseContract query);

    PurchaseContract insertPurchaseContract(PurchaseContract bill);

    int updatePurchaseContract(PurchaseContract bill);

    /** 保存合同 PDF 附件路径（不改明细/状态） */
    int updateContractPdf(Long id, String pdfFileName, String pdfFilePath);

    /** 从合同附件列表中删除指定 PDF（按 filePath） */
    int removeContractPdf(Long id, String pdfFilePath);

    int submitPurchaseContractByIds(Long[] ids);

    int auditPurchaseContractByIds(Long[] ids);

    int deletePurchaseContractByIds(Long[] ids);
}
