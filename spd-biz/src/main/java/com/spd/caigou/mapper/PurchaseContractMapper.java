package com.spd.caigou.mapper;

import com.spd.caigou.domain.PurchaseContract;
import com.spd.caigou.domain.PurchaseContractEntry;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 采购合同 Mapper
 */
public interface PurchaseContractMapper {

    PurchaseContract selectPurchaseContractById(Long id);

    List<PurchaseContract> selectPurchaseContractList(PurchaseContract query);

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
