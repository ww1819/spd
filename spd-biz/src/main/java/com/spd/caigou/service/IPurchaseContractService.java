package com.spd.caigou.service;

import com.spd.caigou.domain.PurchaseContract;

import java.util.List;

/**
 * 采购合同
 */
public interface IPurchaseContractService {

    PurchaseContract selectPurchaseContractById(Long id);

    List<PurchaseContract> selectPurchaseContractList(PurchaseContract query);

    PurchaseContract insertPurchaseContract(PurchaseContract bill);

    int updatePurchaseContract(PurchaseContract bill);

    int submitPurchaseContractByIds(Long[] ids);

    int auditPurchaseContractByIds(Long[] ids);

    int deletePurchaseContractByIds(Long[] ids);
}
