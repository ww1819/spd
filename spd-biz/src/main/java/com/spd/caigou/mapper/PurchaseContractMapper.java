package com.spd.caigou.mapper;

import com.spd.caigou.domain.PurchaseContract;
import com.spd.caigou.domain.PurchaseContractEntry;
import com.spd.caigou.domain.PurchaseContractReportDetail;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 采购合同 Mapper
 */
public interface PurchaseContractMapper {

    PurchaseContract selectPurchaseContractById(Long id);

    List<PurchaseContract> selectPurchaseContractList(PurchaseContract query);

    /** 合同报表明细（头+行） */
    List<PurchaseContractReportDetail> selectReportDetailList(PurchaseContract query);

    /** 合同报表汇总（按供应商合计合同金额） */
    List<PurchaseContract> selectReportSummaryList(PurchaseContract query);

    List<PurchaseContractEntry> selectEntryListByParentId(Long parentId);

    String selectMaxBillNo(@Param("date") String date);

    int insertPurchaseContract(PurchaseContract bill);

    int updatePurchaseContract(PurchaseContract bill);

    int updateContractPdf(PurchaseContract bill);

    int updateBillStatus(PurchaseContract bill);

    int batchInsertEntry(@Param("list") List<PurchaseContractEntry> list);

    int deleteEntryByParentId(@Param("parentId") Long parentId, @Param("updateBy") String updateBy);

    int deletePurchaseContractById(@Param("id") Long id, @Param("updateBy") String updateBy);
}
