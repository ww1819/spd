package com.spd.caigou.service.impl;

import com.alibaba.fastjson2.JSON;
import com.spd.caigou.service.CaigouJihuaService;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.DateUtils;
import com.spd.common.utils.MasterDetailValidateUtil;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.rule.FillRuleUtil;
import com.spd.common.utils.uuid.UUID7;
import com.spd.department.domain.StkDepInventory;
import com.spd.department.mapper.StkDepInventoryMapper;
import com.spd.foundation.domain.FdMaterial;
import com.spd.foundation.mapper.FdMaterialMapper;
import com.spd.gz.domain.GzBillEntryChangeLog;
import com.spd.warehouse.mapper.StkBillEntryChangeLogMapper;
import com.spd.department.domain.HcKsFlow;
import com.spd.department.mapper.HcKsFlowMapper;
import com.spd.warehouse.domain.HcCkFlow;
import com.spd.warehouse.domain.StkBatch;
import com.spd.warehouse.domain.StkInventory;
import com.spd.warehouse.domain.StkIoBill;
import com.spd.warehouse.domain.StkIoBillEntry;
import com.spd.warehouse.mapper.HcCkFlowMapper;
import com.spd.warehouse.mapper.StkBatchMapper;
import com.spd.warehouse.mapper.StkInventoryMapper;
import com.spd.warehouse.utils.InventoryMaterialSnapshotHelper;
import com.spd.warehouse.mapper.StkIoBillMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 出入库Service业务层处理
 *
 * @author spd
 * @date 2023-12-17
 */
@Service
public class CaigouJihuaServiceImpl implements CaigouJihuaService
{
    @Autowired
    private StkIoBillMapper stkIoBillMapper;

    @Autowired
    private StkInventoryMapper stkInventoryMapper;

    @Autowired
    private StkDepInventoryMapper stkDepInventoryMapper;

    @Autowired
    private FdMaterialMapper fdMaterialMapper;

    @Autowired
    private StkBatchMapper stkBatchMapper;

    @Autowired
    private StkBillEntryChangeLogMapper stkBillEntryChangeLogMapper;

    @Autowired
    private HcCkFlowMapper hcCkFlowMapper;

    @Autowired
    private HcKsFlowMapper hcKsFlowMapper;

    /**
     * supplerId 字符串转 Long
     */
    private Long parseSupplerIdString(String s) {
        if (StringUtils.isEmpty(s)) {
            return null;
        }
        try {
            return Long.valueOf(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private Long resolveFlowSupplierCaigou(StkIoBill bill, StkInventory inv) {
        if (inv != null && inv.getSupplierId() != null) {
            return inv.getSupplierId();
        }
        return bill != null ? bill.getSupplerId() : null;
    }

    private Long resolveFlowFactoryCaigou(StkInventory inv) {
        return inv != null ? inv.getFactoryId() : null;
    }

    /**
     * 查询出入库
     *
     * @param id 出入库主键
     * @return 出入库
     */
    @Override
    public StkIoBill selectStkIoBillById(Long id)
    {
        StkIoBill stkIoBill = stkIoBillMapper.selectStkIoBillById(id);
        if (stkIoBill == null) {
            return null;
        }
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        List<FdMaterial> materialList = new ArrayList<FdMaterial>();
        for(StkIoBillEntry entry : stkIoBillEntryList){
            Long materialId = entry.getMaterialId();
            FdMaterial fdMaterial = fdMaterialMapper.selectFdMaterialById(materialId);
            materialList.add(fdMaterial);
        }
        stkIoBill.setMaterialList(materialList);
        return stkIoBill;
    }

    /**
     * 查询出入库列表
     *
     * @param stkIoBill 出入库
     * @return 出入库
     */
    @Override
    public List<StkIoBill> selectStkIoBillList(StkIoBill stkIoBill)
    {
        if (stkIoBill != null && StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        return stkIoBillMapper.selectStkIoBillList(stkIoBill);
    }

    /**
     * 新增入库
     *
     * @param stkIoBill 入库
     * @return 结果
     */
    @Transactional
    @Override
    public int insertStkIoBill(StkIoBill stkIoBill)
    {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, "入库");
        if (StringUtils.isEmpty(stkIoBill.getTenantId()) && StringUtils.isNotEmpty(SecurityUtils.getCustomerId())) {
            stkIoBill.setTenantId(SecurityUtils.getCustomerId());
        }
        stkIoBill.setBillNo(getNumber());
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        insertStkIoBillEntry(stkIoBill);
        return rows;
    }

    //str：单号前缀
    //date：日期
    //result：最终结果，需要的流水号
    private static final Object CG_RK_BILL_NO_LOCK = new Object();
    private static final Object CG_TK_BILL_NO_LOCK = new Object();
    private static final Object CG_TH_BILL_NO_LOCK = new Object();

    public String getNumber() {
        synchronized (CG_RK_BILL_NO_LOCK) {
            String str = "RK";
            String date = FillRuleUtil.getDateNum();
            String maxNum = stkIoBillMapper.selectMaxBillNo(date);
            return FillRuleUtil.getNumber(str, maxNum, date);
        }
    }


    /**
     * 修改出入库
     *
     * @param stkIoBill 出入库
     * @return 结果
     */
    @Transactional
    @Override
    public int updateStkIoBill(StkIoBill stkIoBill)
    {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, "入库");
        stkIoBill.setUpdateTime(DateUtils.getNowDate());
        syncStkIoBillEntry(stkIoBill);
        return stkIoBillMapper.updateStkIoBill(stkIoBill);
    }

//    /**
//     * 批量删除出入库
//     *
//     * @param ids 需要删除的出入库主键
//     * @return 结果
//     */
//    @Transactional
//    @Override
//    public int deleteStkIoBillByIds(Long[] ids)
//    {
//        stkIoBillMapper.deleteStkIoBillEntryByParenIds(ids);
//        return stkIoBillMapper.deleteStkIoBillByIds(ids);
//    }

    /**
     * 删除出入库信息
     *
     * @param id 出入库主键
     * @return 结果
     */
    @Transactional
    @Override
    public int deleteStkIoBillById(Long id)
    {
        StkIoBill stkIoBill = stkIoBillMapper.selectStkIoBillById(id);
        if(stkIoBill == null){
            throw new ServiceException(String.format("业务：%s，不存在!", id));
        }

        String deleteBy = SecurityUtils.getUserIdStr();
        Date deleteTime = new Date();
        stkIoBill.setDelFlag(1);
        stkIoBill.setUpdateBy(deleteBy);
        stkIoBill.setUpdateTime(deleteTime);
        stkIoBill.setDeleteBy(deleteBy);
        stkIoBill.setDeleteTime(deleteTime);

        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        if (stkIoBillEntryList != null) {
            for (StkIoBillEntry entry : stkIoBillEntryList) {
                entry.setDelFlag(1);
                entry.setParenId(id);
                entry.setDeleteBy(deleteBy);
                entry.setDeleteTime(deleteTime);
                stkIoBillMapper.updatestkIobillEntry(entry);
            }
        }

        return stkIoBillMapper.updateStkIoBill(stkIoBill);
    }

    /**
     * 审核入库信息
     * @param id
     * @return
     */
    @Override
    @Transactional
    public int auditStkIoBill(String id) {
        StkIoBill stkIoBill = stkIoBillMapper.selectStkIoBillById(Long.parseLong(id));
        if(stkIoBill == null){
            throw new ServiceException(String.format("入库业务ID：%s，不存在!", id));
        }
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();

        //更新库存
        updateInventory(stkIoBill,stkIoBillEntryList);

        stkIoBill.setBillStatus(2);//已审核状态
        stkIoBill.setAuditDate(new Date());
        int res = stkIoBillMapper.updateStkIoBill(stkIoBill);
        return res;
    }


    private void updateInventory(StkIoBill stkIoBill,List<StkIoBillEntry> stkIoBillEntryList){

        Integer billType = stkIoBill.getBillType();
        Long supplerId = stkIoBill.getSupplerId();
        StkInventory stkInventory = null;
        for(StkIoBillEntry entry : stkIoBillEntryList){

            if(entry.getQty() != null && BigDecimal.ZERO.compareTo(entry.getQty()) != 0){
                if(billType == 101){//入库
                    stkInventory = new StkInventory();
                    stkInventory.setBatchNo(entry.getBatchNo());
                    stkInventory.setMaterialNo(entry.getBatchNumber());
                    stkInventory.setMaterialId(entry.getMaterialId());
                    stkInventory.setWarehouseId(stkIoBill.getWarehouseId());
                    stkInventory.setQty(entry.getQty());
                    // 优先使用 unitPrice，如果为空则使用 price
                    BigDecimal unitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
                    stkInventory.setUnitPrice(unitPrice);
                    stkInventory.setAmt(entry.getAmt());
                    stkInventory.setMaterialDate(new Date());
                    stkInventory.setWarehouseDate(new Date());
                    stkInventory.setSupplierId(supplerId);
                    stkInventory.setBeginTime(entry.getBeginTime());
                    stkInventory.setEndTime(entry.getEndTime());
                    stkInventory.setReceiptOrderNo(stkIoBill.getBillNo());
                    stkInventory.setCreateTime(new Date());
                    stkInventory.setCreateBy(SecurityUtils.getUserIdStr());
            stkInventory.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(stkInventory.getTenantId())) {
                        stkInventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    }
                    InventoryMaterialSnapshotHelper.fillWarehouseRow(stkInventory, entry, fdMaterialMapper, stkIoBill.getTenantId());
                    stkInventoryMapper.insertStkInventory(stkInventory);
                    BigDecimal rkAmt = stkInventory.getUnitPrice() != null && entry.getQty() != null
                        ? entry.getQty().multiply(stkInventory.getUnitPrice())
                        : (entry.getAmt() != null ? entry.getAmt() : BigDecimal.ZERO);
                    HcCkFlow rkFlow = new HcCkFlow();
                    rkFlow.setBillId(stkIoBill.getId());
                    rkFlow.setEntryId(entry.getId());
                    rkFlow.setWarehouseId(stkIoBill.getWarehouseId());
                    rkFlow.setMaterialId(entry.getMaterialId());
                    rkFlow.setBatchNo(entry.getBatchNo());
                    rkFlow.setBatchNumber(entry.getBatchNumber());
                    rkFlow.setQty(entry.getQty());
                    rkFlow.setUnitPrice(stkInventory.getUnitPrice());
                    rkFlow.setAmt(rkAmt);
                    rkFlow.setBeginTime(entry.getBeginTime());
                    rkFlow.setEndTime(entry.getEndTime());
                    rkFlow.setMainBarcode(entry.getMainBarcode());
                    rkFlow.setSubBarcode(entry.getSubBarcode());
                    rkFlow.setSupplierId(resolveFlowSupplierCaigou(stkIoBill, stkInventory));
                    rkFlow.setFactoryId(resolveFlowFactoryCaigou(stkInventory));
                    rkFlow.setLx("RK");
                    rkFlow.setBatchId(stkInventory.getBatchId());
                    rkFlow.setOriginBusinessType("采购计划审核入库");
                    rkFlow.setKcNo(stkInventory.getId());
                    rkFlow.setFlowTime(new Date());
                    rkFlow.setDelFlag(0);
                    rkFlow.setCreateTime(new Date());
                    rkFlow.setCreateBy(SecurityUtils.getUserIdStr());
            rkFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(rkFlow.getTenantId())) {
                        rkFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    }
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(rkFlow, stkIoBill, entry, stkIoBill.getWarehouseId(), resolveFlowSupplierCaigou(stkIoBill, stkInventory), stkIoBill.getDepartmentId(), fdMaterialMapper);
                    hcCkFlowMapper.insertHcCkFlow(rkFlow);
                }else if(billType == 201){//出库
                    String batchNo = entry.getBatchNo();
                    BigDecimal qty = entry.getQty();
                    StkInventory inventory = stkInventoryMapper.selectStkInventoryOne(batchNo);

                    if(inventory == null){
                        throw new ServiceException(String.format("出库-批次号：%s，不存在!", batchNo));
                    }

                    validateInventory(batchNo,stkIoBillEntryList);

                    BigDecimal inventoryQty = inventory.getQty();//库存数量
                    BigDecimal unitPrice = inventory.getUnitPrice();//单价

                    //出库数量不能大于库存数量
                    if(qty.compareTo(inventoryQty) > 0){
                        throw new ServiceException(String.format("实际库存不足！出库数量：%s，实际库存：%s", qty,inventoryQty));
                    }
                    BigDecimal subQty = inventoryQty.subtract(qty);
                    inventory.setQty(subQty);
                    inventory.setAmt(subQty.multiply(unitPrice));
                    inventory.setUpdateTime(new Date());
                    inventory.setUpdateBy(SecurityUtils.getUserIdStr());
            inventory.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    //更新库存明细表
                    stkInventoryMapper.updateStkInventory(inventory);

                    //按批次号查询，不存在新增，则更新
                    updateDepInventory(inventory,stkIoBill,entry);

                    HcCkFlow ckFlow = new HcCkFlow();
                    ckFlow.setBillId(stkIoBill.getId());
                    ckFlow.setEntryId(entry.getId());
                    ckFlow.setWarehouseId(stkIoBill.getWarehouseId());
                    ckFlow.setMaterialId(entry.getMaterialId());
                    ckFlow.setBatchNo(entry.getBatchNo());
                    ckFlow.setBatchNumber(entry.getBatchNumber());
                    ckFlow.setQty(entry.getQty());
                    ckFlow.setUnitPrice(entry.getUnitPrice() != null ? entry.getUnitPrice() : inventory.getUnitPrice());
                    ckFlow.setAmt(entry.getAmt());
                    ckFlow.setBeginTime(entry.getBeginTime());
                    ckFlow.setEndTime(entry.getEndTime());
                    ckFlow.setMainBarcode(inventory.getMainBarcode());
                    ckFlow.setSubBarcode(inventory.getSubBarcode());
                    ckFlow.setSupplierId(resolveFlowSupplierCaigou(stkIoBill, inventory));
                    ckFlow.setFactoryId(resolveFlowFactoryCaigou(inventory));
                    ckFlow.setLx("CK");
                    ckFlow.setBatchId(inventory.getBatchId());
                    ckFlow.setOriginBusinessType("采购计划审核出库");
                    ckFlow.setKcNo(inventory.getId());
                    ckFlow.setFlowTime(new Date());
                    ckFlow.setDelFlag(0);
                    ckFlow.setCreateTime(new Date());
                    ckFlow.setCreateBy(SecurityUtils.getUserIdStr());
            ckFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(ckFlow.getTenantId())) {
                        ckFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    }
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(ckFlow, stkIoBill, entry, stkIoBill.getWarehouseId(), resolveFlowSupplierCaigou(stkIoBill, inventory), stkIoBill.getDepartmentId(), fdMaterialMapper);
                    hcCkFlowMapper.insertHcCkFlow(ckFlow);
                }else if(billType == 301){//退货
                    String batchNo = entry.getBatchNo();
                    BigDecimal qty = entry.getQty();
                    StkInventory inventory = stkInventoryMapper.selectStkInventoryOne(batchNo);

                    if(inventory == null){
                        throw new ServiceException(String.format("退货-批次号：%s，不存在!", batchNo));
                    }
                    BigDecimal inventoryQty = inventory.getQty();//实际库存数量
                    BigDecimal unitPrice = inventory.getUnitPrice();

                    //退货数量不能大于库存数量
                    if(qty.compareTo(inventoryQty) > 0){
                        throw new ServiceException(String.format("实际库存不足！退货数量：%s，实际库存：%s", qty,inventoryQty));
                    }else{
                        BigDecimal subQty = inventoryQty.subtract(qty);
                        inventory.setQty(subQty);
                        inventory.setAmt(subQty.multiply(unitPrice));
                        inventory.setUpdateTime(new Date());
                        inventory.setUpdateBy(SecurityUtils.getUserIdStr());
            inventory.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                        //更新库存明细表
                        stkInventoryMapper.updateStkInventory(inventory);
                        HcCkFlow thFlow = new HcCkFlow();
                        thFlow.setBillId(stkIoBill.getId());
                        thFlow.setEntryId(entry.getId());
                        thFlow.setWarehouseId(stkIoBill.getWarehouseId() != null ? stkIoBill.getWarehouseId() : inventory.getWarehouseId());
                        thFlow.setMaterialId(entry.getMaterialId());
                        thFlow.setBatchNo(entry.getBatchNo());
                        thFlow.setBatchNumber(entry.getBatchNumber());
                        thFlow.setQty(entry.getQty());
                        thFlow.setUnitPrice(inventory.getUnitPrice());
                        thFlow.setAmt(entry.getAmt());
                        thFlow.setBeginTime(entry.getBeginTime());
                        thFlow.setEndTime(entry.getEndTime());
                        thFlow.setSupplierId(resolveFlowSupplierCaigou(stkIoBill, inventory));
                        thFlow.setFactoryId(resolveFlowFactoryCaigou(inventory));
                        thFlow.setMainBarcode(inventory.getMainBarcode());
                        thFlow.setSubBarcode(inventory.getSubBarcode());
                        thFlow.setLx("TH");
                        thFlow.setBatchId(inventory.getBatchId());
                        thFlow.setOriginBusinessType("采购计划审核退货");
                        thFlow.setKcNo(inventory.getId());
                        thFlow.setFlowTime(new Date());
                        thFlow.setDelFlag(0);
                        thFlow.setCreateTime(new Date());
                        thFlow.setCreateBy(SecurityUtils.getUserIdStr());
            thFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                        if (StringUtils.isEmpty(thFlow.getTenantId())) {
                            thFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                        }
                        InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(thFlow, stkIoBill, entry, thFlow.getWarehouseId(), resolveFlowSupplierCaigou(stkIoBill, inventory), stkIoBill.getDepartmentId(), fdMaterialMapper);
                        hcCkFlowMapper.insertHcCkFlow(thFlow);
                    }

                }else if(billType == 401){//退库（优先按明细 kc_no=科室库存 id；否则按批次号）
                    BigDecimal qty = entry.getQty();//退库数量
                    if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new ServiceException("退库数量必须大于0");
                    }

                    Long returnWarehouseId = entry.getWarehouseId() != null ? entry.getWarehouseId() : stkIoBill.getWarehouseId();
                    if (returnWarehouseId == null) {
                        throw new ServiceException("退库目标仓库ID不能为空");
                    }

                    StkDepInventory stkDepInventory;
                    String batchNo = entry.getBatchNo();
                    Long depKeyCg = entry.resolveDepInventoryKeyForDepOps();
                    if (depKeyCg != null) {
                        stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryById(depKeyCg);
                        if (stkDepInventory == null) {
                            throw new ServiceException(String.format("退库-科室库存不存在或无权访问，id=%s", depKeyCg));
                        }
                        if (!returnWarehouseId.equals(stkDepInventory.getWarehouseId())) {
                            throw new ServiceException(String.format("退库-科室库存id：%s 与单据仓库不一致", depKeyCg));
                        }
                        if (stkDepInventory.getReceiptConfirmStatus() == null || stkDepInventory.getReceiptConfirmStatus() != 1) {
                            throw new ServiceException(String.format("退库-科室库存id：%s 未收货确认，不能退库", depKeyCg));
                        }
                        if (StringUtils.isNotEmpty(batchNo) && !batchNo.equals(stkDepInventory.getBatchNo())) {
                            throw new ServiceException("退库明细批次号与科室库存不一致，请刷新后重试");
                        }
                        if (StringUtils.isEmpty(batchNo)) {
                            batchNo = stkDepInventory.getBatchNo();
                            entry.setBatchNo(batchNo);
                        }
                    } else {
                        if (StringUtils.isEmpty(batchNo)) {
                            throw new ServiceException("退库批次号不能为空（或请指定科室库存id）");
                        }
                        stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryOne(batchNo, returnWarehouseId);
                        if(stkDepInventory == null){
                            throw new ServiceException(String.format("退库-批次号：%s，未收货确认或不存在，不能退库!", batchNo));
                        }
                        if(stkDepInventory.getReceiptConfirmStatus() == null || stkDepInventory.getReceiptConfirmStatus() != 1){
                            throw new ServiceException(String.format("退库-批次号：%s，科室库存未收货确认，不能退库!", batchNo));
                        }
                    }

                    BigDecimal stkDepInventoryQty = stkDepInventory.getQty();//科室库存实际数量
                    if(qty.compareTo(stkDepInventoryQty) > 0){
                        throw new ServiceException(String.format("科室库存不足！退库数量：%s，实际库存：%s", qty,stkDepInventoryQty));
                    }
                    BigDecimal depNewQty = stkDepInventoryQty.subtract(qty);
                    BigDecimal depUnitPrice = stkDepInventory.getUnitPrice() != null
                            ? stkDepInventory.getUnitPrice()
                            : (entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice());
                    stkDepInventory.setQty(depNewQty);
                    stkDepInventory.setAmt(depUnitPrice != null ? depNewQty.multiply(depUnitPrice) : BigDecimal.ZERO);
                    stkDepInventory.setUpdateTime(new Date());
                    stkDepInventory.setUpdateBy(SecurityUtils.getUserIdStr());
            stkDepInventory.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    stkDepInventoryMapper.updateStkDepInventory(stkDepInventory);

                    //更新库存数量
                    StkInventory inventory = stkInventoryMapper.selectStkInventoryByBatchNoAndWarehouse(batchNo, returnWarehouseId);
                    if (inventory == null) {
                        // 仓库库存不存在时：根据批次字典创建一条 qty=0 的库存明细，用于追溯来源
                        StkBatch stkBatch = stkBatchMapper.selectByBatchNo(batchNo);
                        if (stkBatch == null || stkBatch.getId() == null) {
                            throw new ServiceException(String.format("退库-批次字典不存在：%s", batchNo));
                        }
                        inventory = new StkInventory();
                        inventory.setBatchNo(entry.getBatchNo());
                        inventory.setBatchId(stkBatch.getId());
                        inventory.setMaterialNo(entry.getBatchNumber());
                        inventory.setMaterialId(entry.getMaterialId());
                        inventory.setWarehouseId(returnWarehouseId);
                        inventory.setQty(BigDecimal.ZERO);

                        BigDecimal unitPrice = entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice();
                        inventory.setUnitPrice(unitPrice);
                        inventory.setAmt(BigDecimal.ZERO);

                        inventory.setMaterialDate(new Date());
                        inventory.setWarehouseDate(new Date());
                        inventory.setSupplierId(parseSupplerIdString(stkDepInventory.getSupplierId()));
                        inventory.setMainBarcode(entry.getMainBarcode());
                        inventory.setSubBarcode(entry.getSubBarcode());
                        inventory.setBeginTime(entry.getBeginTime());
                        inventory.setEndTime(entry.getEndTime());
                        inventory.setReceiptOrderNo(stkIoBill.getBillNo());
                        inventory.setBatchNumber(entry.getBatchNumber());
                        inventory.setCreateTime(new Date());
                        inventory.setCreateBy(SecurityUtils.getUserIdStr());
            inventory.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                        if (StringUtils.isEmpty(inventory.getTenantId())) {
                            inventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                        }
                        if (StringUtils.isNotEmpty(stkIoBill.getSettlementType())) {
                            inventory.setSettlementType(stkIoBill.getSettlementType());
                        }
                        stkInventoryMapper.insertStkInventory(inventory);
                    }

                    BigDecimal inventoryQty = inventory.getQty();
                    inventoryQty = inventoryQty.add(qty);

                    inventory.setQty(inventoryQty);
                    BigDecimal unitPrice = inventory.getUnitPrice() != null ? inventory.getUnitPrice() : BigDecimal.ZERO;
                    inventory.setAmt(inventoryQty.multiply(unitPrice));
                    inventory.setUpdateTime(new Date());
                    inventory.setUpdateBy(SecurityUtils.getUserIdStr());
            inventory.setUpdateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    stkInventoryMapper.updateStkInventory(inventory);

                    BigDecimal unitPriceTk = inventory.getUnitPrice() != null ? inventory.getUnitPrice() : BigDecimal.ZERO;
                    BigDecimal returnAmtTk = entry.getAmt() != null ? entry.getAmt() : qty.multiply(unitPriceTk);
                    BigDecimal depUnitPriceTk = stkDepInventory.getUnitPrice() != null
                        ? stkDepInventory.getUnitPrice()
                        : (entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice());

                    HcCkFlow tkFlow = new HcCkFlow();
                    tkFlow.setBillId(stkIoBill.getId());
                    tkFlow.setEntryId(entry.getId());
                    tkFlow.setWarehouseId(returnWarehouseId);
                    tkFlow.setMaterialId(entry.getMaterialId());
                    tkFlow.setBatchNo(entry.getBatchNo());
                    tkFlow.setBatchNumber(entry.getBatchNumber());
                    tkFlow.setQty(entry.getQty());
                    tkFlow.setUnitPrice(unitPriceTk);
                    tkFlow.setAmt(returnAmtTk);
                    tkFlow.setBeginTime(entry.getBeginTime());
                    tkFlow.setEndTime(entry.getEndTime());
                    tkFlow.setSupplierId(resolveFlowSupplierCaigou(stkIoBill, inventory));
                    tkFlow.setFactoryId(resolveFlowFactoryCaigou(inventory));
                    tkFlow.setMainBarcode(inventory.getMainBarcode());
                    tkFlow.setSubBarcode(inventory.getSubBarcode());
                    tkFlow.setLx("TK");
                    tkFlow.setBatchId(inventory.getBatchId());
                    tkFlow.setOriginBusinessType("采购计划审核退库");
                    tkFlow.setKcNo(inventory.getId());
                    tkFlow.setFlowTime(new Date());
                    tkFlow.setDelFlag(0);
                    tkFlow.setCreateTime(new Date());
                    tkFlow.setCreateBy(SecurityUtils.getUserIdStr());
            tkFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(tkFlow.getTenantId())) {
                        tkFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    }
                    InventoryMaterialSnapshotHelper.enrichHcCkFlowAfterStkIo(tkFlow, stkIoBill, entry, returnWarehouseId, resolveFlowSupplierCaigou(stkIoBill, inventory), stkIoBill.getDepartmentId(), fdMaterialMapper);
                    hcCkFlowMapper.insertHcCkFlow(tkFlow);

                    HcKsFlow ksTkFlow = new HcKsFlow();
                    ksTkFlow.setBillId(stkIoBill.getId());
                    ksTkFlow.setEntryId(entry.getId());
                    ksTkFlow.setDepartmentId(stkIoBill.getDepartmentId());
                    ksTkFlow.setWarehouseId(returnWarehouseId);
                    ksTkFlow.setMaterialId(entry.getMaterialId());
                    ksTkFlow.setBatchNo(entry.getBatchNo());
                    ksTkFlow.setBatchNumber(entry.getBatchNumber());
                    ksTkFlow.setBatchId(inventory.getBatchId());
                    ksTkFlow.setQty(entry.getQty());
                    ksTkFlow.setUnitPrice(depUnitPriceTk);
                    ksTkFlow.setAmt(depUnitPriceTk != null ? qty.multiply(depUnitPriceTk) : returnAmtTk);
                    ksTkFlow.setBeginTime(entry.getBeginTime());
                    ksTkFlow.setEndTime(entry.getEndTime());
                    Long ksSup = resolveFlowSupplierCaigou(stkIoBill, inventory);
                    ksTkFlow.setSupplierId(ksSup != null ? String.valueOf(ksSup) : null);
                    ksTkFlow.setFactoryId(resolveFlowFactoryCaigou(inventory));
                    ksTkFlow.setMainBarcode(inventory.getMainBarcode());
                    ksTkFlow.setSubBarcode(inventory.getSubBarcode());
                    ksTkFlow.setKcNo(stkDepInventory.getId());
                    ksTkFlow.setLx("TK");
                    ksTkFlow.setOriginBusinessType("采购计划审核退库");
                    ksTkFlow.setFlowTime(new Date());
                    ksTkFlow.setDelFlag(0);
                    ksTkFlow.setCreateTime(new Date());
                    ksTkFlow.setCreateBy(SecurityUtils.getUserIdStr());
            ksTkFlow.setCreateByName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
                    if (StringUtils.isEmpty(ksTkFlow.getTenantId())) {
                        ksTkFlow.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
                    }
                    InventoryMaterialSnapshotHelper.enrichHcKsFlowAfterStkIo(ksTkFlow, stkIoBill, entry, returnWarehouseId, stkIoBill.getDepartmentId(), fdMaterialMapper);
                    hcKsFlowMapper.insertHcKsFlow(ksTkFlow);
                }
            }
        }
    }

    /**
     * 更新科室库存
     * @param inventory 库存明细
     * @param stkIoBill 出入库库存表
     * @param entry 出入库库存明细表
     */
    private void updateDepInventory(StkInventory inventory,StkIoBill stkIoBill,StkIoBillEntry entry){

        String batchNo = entry.getBatchNo();
        Long warehouseId = entry.getWarehouseId() != null ? entry.getWarehouseId() : stkIoBill.getWarehouseId();
        if (warehouseId == null) {
            throw new ServiceException("warehouseId不能为空");
        }
        StkDepInventory stkDepInventory = stkDepInventoryMapper.selectStkDepInventoryOne(batchNo, warehouseId);

        if(stkDepInventory == null){
            //更新科室库存明细表
            stkDepInventory = new StkDepInventory();
            stkDepInventory.setMaterialId(entry.getMaterialId());
            stkDepInventory.setMaterialNo(entry.getBatchNumber());
            stkDepInventory.setDepartmentId(stkIoBill.getDepartmentId());
            stkDepInventory.setWarehouseId(warehouseId);
            stkDepInventory.setQty(entry.getQty());
            stkDepInventory.setUnitPrice(entry.getUnitPrice());
            stkDepInventory.setAmt(entry.getAmt());
            stkDepInventory.setBatchNo(entry.getBatchNo());
            // batch_number 为产品生产批号；batch_no 为系统追溯批次号
            stkDepInventory.setBatchNumber(entry.getBatchNumber());
            stkDepInventory.setMaterialNo(inventory.getMaterialNo());
            stkDepInventory.setBatchId(inventory.getBatchId());
            stkDepInventory.setMaterialDate(inventory.getMaterialDate());
            stkDepInventory.setWarehouseDate(inventory.getWarehouseDate());
            if (StringUtils.isEmpty(stkDepInventory.getTenantId())) {
                stkDepInventory.setTenantId(StringUtils.isNotEmpty(stkIoBill.getTenantId()) ? stkIoBill.getTenantId() : SecurityUtils.getCustomerId());
            }
            if (inventory.getId() != null) {
                stkDepInventory.setKcNo(inventory.getId());
            }
            stkDepInventoryMapper.insertStkDepInventory(stkDepInventory);
        }else{
            BigDecimal oldQty = stkDepInventory.getQty();
            BigDecimal qty = entry.getQty();

            stkDepInventory.setQty(oldQty.add(qty));//数量
            BigDecimal unitPrice = stkDepInventory.getUnitPrice() != null
                    ? stkDepInventory.getUnitPrice()
                    : (entry.getUnitPrice() != null ? entry.getUnitPrice() : entry.getPrice());
            stkDepInventory.setAmt(unitPrice != null ? oldQty.add(qty).multiply(unitPrice) : BigDecimal.ZERO);
            if (stkDepInventory.getBatchNumber() == null) {
                stkDepInventory.setBatchNumber(entry.getBatchNumber());
            }
            if (stkDepInventory.getKcNo() == null && inventory.getId() != null) {
                stkDepInventory.setKcNo(inventory.getId());
            }
            stkDepInventoryMapper.updateStkDepInventory(stkDepInventory);
        }
    }

    public String getBatchNumber() {
        String str = "PC";
        String createNo = FillRuleUtil.createBatchNo();
        String batchNo = str + createNo;
        return batchNo;
    }

    /**
     * 新增出入库明细信息
     *
     * @param stkIoBill 出入库对象
     */
    public void insertStkIoBillEntry(StkIoBill stkIoBill)
    {
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList)
            {
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                stkIoBillEntry.setBatchNo(getBatchNumber());
                stkIoBillEntry.setDelFlag(0);
                list.add(stkIoBillEntry);
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
    }

    /**
     * 更新出入库明细信息
     *
     * @param stkIoBill 出入库对象
     */
    public void updateStkIoBillEntry(StkIoBill stkIoBill)
    {
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList)
            {
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                if (stkIoBillEntry.getDelFlag() == null) {
                    stkIoBillEntry.setDelFlag(0);
                }
                if(StringUtils.isEmpty(stkIoBillEntry.getBatchNo())){
                    stkIoBillEntry.setBatchNo(getBatchNumber());
                }
                list.add(stkIoBillEntry);
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
    }

    private void syncStkIoBillEntry(StkIoBill stkIoBill) {
        List<StkIoBillEntry> entries = stkIoBill.getStkIoBillEntryList();
        if (entries == null || entries.isEmpty()) {
            return;
        }
        Long id = stkIoBill.getId();
        List<StkIoBillEntry> prepared = new ArrayList<>();
        for (StkIoBillEntry e : entries) {
            if (e == null) {
                continue;
            }
            e.setParenId(id);
            e.setBillNo(stkIoBill.getBillNo());
            if (e.getDelFlag() == null) {
                e.setDelFlag(0);
            }
            if (StringUtils.isEmpty(e.getBatchNo())) {
                e.setBatchNo(getBatchNumber());
            }
            prepared.add(e);
        }
        applyIncrementalSync(id, prepared, stkIoBill.getBillType(), stkIoBill.getTenantId());
    }

    /**
     * 新增出库
     *
     * @param stkIoBill 出库
     * @return 结果
     */
    @Transactional
    @Override
    public int insertOutStkIoBill(StkIoBill stkIoBill)
    {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, "出库");
        if (stkIoBill.getBillType() == null) {
            stkIoBill.setBillType(201);
        }
        stkIoBill.setBillNo(getBillNumber("CK"));
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        insertOutStkIoBillEntry(stkIoBill);
        return rows;
    }

    private static final Object CK_BILL_NO_LOCK = new Object();

    public String getBillNumber(String str) {
        synchronized (CK_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            Long maxSerial = stkIoBillMapper.selectOutMaxCkSerial(date);
            return FillRuleUtil.buildBillNo(str, date, maxSerial);
        }
    }

    @Transactional
    @Override
    public int updateOutStkIoBill(StkIoBill stkIoBill) {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, "出库");
        stkIoBill.setUpdateTime(DateUtils.getNowDate());
        syncOutStkIoBillEntry(stkIoBill);
        return stkIoBillMapper.updateStkIoBill(stkIoBill);
    }

    @Transactional
    @Override
    public int insertTkStkIoBill(StkIoBill stkIoBill) {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, "退库");
        stkIoBill.setBillNo(getTKNumber("TK"));
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        insertTKStkIoBillEntry(stkIoBill);
        return rows;
    }

    public String getTKNumber(String str) {
        synchronized (CG_TK_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            String maxNum = stkIoBillMapper.selectTKMaxBillNo(date);
            return FillRuleUtil.getNumber(str, maxNum, date);
        }
    }

    public String getTHNumber(String str) {
        synchronized (CG_TH_BILL_NO_LOCK) {
            String date = FillRuleUtil.getDateNum();
            String maxNum = stkIoBillMapper.selectTHMaxBillNo(date);
            return FillRuleUtil.getNumber(str, maxNum, date);
        }
    }

    @Transactional
    @Override
    public int insertTHStkIoBill(StkIoBill stkIoBill) {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, "退货");
        stkIoBill.setBillNo(getTHNumber("TH"));
        stkIoBill.setCreateTime(DateUtils.getNowDate());
        int rows = stkIoBillMapper.insertStkIoBill(stkIoBill);
        insertOutStkIoBillEntry(stkIoBill);
        return rows;
    }

    @Transactional
    @Override
    public int updateTKStkIoBill(StkIoBill stkIoBill) {
        MasterDetailValidateUtil.assertHasMaterialLine(
            stkIoBill.getStkIoBillEntryList(), StkIoBillEntry::getMaterialId, "退库");
        stkIoBill.setUpdateTime(DateUtils.getNowDate());
        syncTKStkIoBillEntry(stkIoBill);
        return stkIoBillMapper.updateStkIoBill(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectRTHStkIoBillList(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectRTHStkIoBillList(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectCTKStkIoBillList(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectCTKStkIoBillList(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectRTHStkIoBillSummaryList(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectRTHStkIoBillSummaryList(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectCTKStkIoBillListSummary(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectCTKStkIoBillListSummary(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectHistoryInventory(String previousDateString) {
        return stkIoBillMapper.selectHistoryInventory(previousDateString);
    }

    /**
     * 查询进销存明细列表
     * @param stkIoBill
     * @return
     */
    @Override
    public List<Map<String, Object>> selectListPurInventory(StkIoBill stkIoBill) {
        return stkIoBillMapper.selectListPurInventory(stkIoBill);
    }

    @Override
    public List<Map<String, Object>> selectMonthInitDataList(String beginDate, String endDate, String toStatDate, String toEndDate, Long warehouseId) {
        return stkIoBillMapper.selectMonthInitDataList(beginDate, endDate, toStatDate, toEndDate, warehouseId);
    }

    @Override
    public List<StkIoBill> getMonthHandleDataList(String beginDate, String endDate) {
        return stkIoBillMapper.getMonthHandleDataList(beginDate,endDate);
    }

    /**
     * 新增退库明细信息
     *
     * @param stkIoBill 出库对象
     */
    public void insertTKStkIoBillEntry(StkIoBill stkIoBill)
    {
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            Long whId = stkIoBill.getWarehouseId();
            validateTKStkIoBillEntries(whId, stkIoBillEntryList);
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList)
            {
                stkIoBillEntry.setWarehouseId(whId);
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                stkIoBillEntry.setDelFlag(0);
                list.add(stkIoBillEntry);
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
    }

    /** 与 StkIoBillServiceImpl 退库校验一致：有 kc_no 按科室库存行汇总，无则按批次汇总 */
    private void validateTKStkIoBillEntries(Long warehouseId, List<StkIoBillEntry> stkIoBillEntryList) {
        if (stkIoBillEntryList == null || warehouseId == null) {
            return;
        }
        Map<Long, BigDecimal> qtyByDepInvId = new HashMap<>();
        for (StkIoBillEntry e : stkIoBillEntryList) {
            if (e == null || e.getQty() == null) {
                continue;
            }
            Long depKeyCg = e.resolveDepInventoryKeyForDepOps();
            if (depKeyCg != null) {
                qtyByDepInvId.merge(depKeyCg, e.getQty(), BigDecimal::add);
            }
        }
        for (Map.Entry<Long, BigDecimal> en : qtyByDepInvId.entrySet()) {
            StkDepInventory di = stkDepInventoryMapper.selectStkDepInventoryById(en.getKey());
            if (di == null) {
                throw new ServiceException(String.format("科室库存不存在或无权访问，id=%s", en.getKey()));
            }
            if (!warehouseId.equals(di.getWarehouseId())) {
                throw new ServiceException(String.format("科室库存id：%s 与退库仓库不一致", en.getKey()));
            }
            if (di.getReceiptConfirmStatus() == null || di.getReceiptConfirmStatus() != 1) {
                throw new ServiceException(String.format("科室库存id：%s 未收货确认，不能退库", en.getKey()));
            }
            BigDecimal invQty = di.getQty() != null ? di.getQty() : BigDecimal.ZERO;
            if (en.getValue().compareTo(invQty) > 0) {
                throw new ServiceException(String.format("科室库存不足！申请退库数量：%s，科室库存：%s（库存id=%s）", en.getValue(), invQty, en.getKey()));
            }
        }
        Map<String, BigDecimal> qtyByBatch = new HashMap<>();
        for (StkIoBillEntry e : stkIoBillEntryList) {
            if (e == null || e.getQty() == null || e.resolveDepInventoryKeyForDepOps() != null) {
                continue;
            }
            String bn = e.getBatchNo();
            if (StringUtils.isEmpty(bn)) {
                throw new ServiceException("退库明细缺少科室库存id时，批次号不能为空");
            }
            qtyByBatch.merge(bn.trim(), e.getQty(), BigDecimal::add);
        }
        for (Map.Entry<String, BigDecimal> en : qtyByBatch.entrySet()) {
            BigDecimal inventoryQty = stkDepInventoryMapper.selectTKStkInvntoryByBatchNo(en.getKey(), warehouseId);
            if (inventoryQty == null) {
                inventoryQty = BigDecimal.ZERO;
            }
            if (en.getValue().compareTo(inventoryQty) > 0) {
                throw new ServiceException(String.format("科室库存不足！退库数量：%s，批次「%s」实际库存：%s", en.getValue(), en.getKey(), inventoryQty));
            }
        }
    }

    /**
     * 新增出库明细信息
     *
     * @param stkIoBill 出库对象
     */
    public void insertOutStkIoBillEntry(StkIoBill stkIoBill)
    {
        List<StkIoBillEntry> stkIoBillEntryList = stkIoBill.getStkIoBillEntryList();
        Long id = stkIoBill.getId();
        if (StringUtils.isNotNull(stkIoBillEntryList))
        {
            List<StkIoBillEntry> list = new ArrayList<StkIoBillEntry>();
            for (StkIoBillEntry stkIoBillEntry : stkIoBillEntryList)
            {
                validateInventory(stkIoBillEntry.getBatchNo(),stkIoBillEntryList);
                stkIoBillEntry.setParenId(id);
                stkIoBillEntry.setBillNo(stkIoBill.getBillNo());
                stkIoBillEntry.setDelFlag(0);
                list.add(stkIoBillEntry);
            }
            if (list.size() > 0)
            {
                stkIoBillMapper.batchStkIoBillEntry(list);
            }
        }
    }

    private void syncOutStkIoBillEntry(StkIoBill stkIoBill) {
        List<StkIoBillEntry> entries = stkIoBill.getStkIoBillEntryList();
        if (entries == null || entries.isEmpty()) {
            return;
        }
        Long id = stkIoBill.getId();
        List<StkIoBillEntry> prepared = new ArrayList<>();
        for (StkIoBillEntry e : entries) {
            if (e == null) {
                continue;
            }
            validateInventory(e.getBatchNo(), entries);
            e.setParenId(id);
            e.setBillNo(stkIoBill.getBillNo());
            e.setDelFlag(0);
            prepared.add(e);
        }
        applyIncrementalSync(id, prepared, stkIoBill.getBillType(), stkIoBill.getTenantId());
    }

    private void syncTKStkIoBillEntry(StkIoBill stkIoBill) {
        List<StkIoBillEntry> entries = stkIoBill.getStkIoBillEntryList();
        if (entries == null || entries.isEmpty()) {
            return;
        }
        Long id = stkIoBill.getId();
        Long whId = stkIoBill.getWarehouseId();
        validateTKStkIoBillEntries(whId, entries);
        List<StkIoBillEntry> prepared = new ArrayList<>();
        for (StkIoBillEntry e : entries) {
            if (e == null) {
                continue;
            }
            e.setWarehouseId(whId);
            e.setParenId(id);
            e.setBillNo(stkIoBill.getBillNo());
            e.setDelFlag(0);
            prepared.add(e);
        }
        applyIncrementalSync(id, prepared, stkIoBill.getBillType(), stkIoBill.getTenantId());
    }

    private void applyIncrementalSync(Long parenId, List<StkIoBillEntry> preparedEntries, Integer billType, String tenantId) {
        List<Long> existingIds = stkIoBillMapper.selectActiveStkIoBillEntryIdsByParenId(parenId);
        Map<Long, StkIoBillEntry> oldEntryMap = stkIoBillMapper.selectActiveStkIoBillEntriesByParenId(parenId)
            .stream().collect(Collectors.toMap(StkIoBillEntry::getId, e -> e, (a, b) -> a));
        Map<Long, StkIoBillEntry> incomingById = new HashMap<>();
        List<StkIoBillEntry> newEntries = new ArrayList<>();
        for (StkIoBillEntry e : preparedEntries) {
            if (e.getId() != null) {
                incomingById.put(e.getId(), e);
            } else {
                newEntries.add(e);
            }
        }
        String operator = SecurityUtils.getUserIdStr();
        Date now = new Date();
        if (existingIds != null) {
            for (Long existingId : existingIds) {
                StkIoBillEntry incoming = incomingById.get(existingId);
                if (incoming != null) {
                    incoming.setUpdateBy(operator);
                    incoming.setUpdateTime(now);
                    incoming.setDeleteBy(null);
                    incoming.setDeleteTime(null);
                    incoming.setDelFlag(0);
                    stkIoBillMapper.updateStkIoBillEntryById(incoming);
                    StkIoBillEntry old = oldEntryMap.get(existingId);
                    if (old != null && isStkIoBillEntryChanged(old, incoming)) {
                        saveEntryChangeLog(resolveStkBillTypeForChangeLog(billType), parenId, "STK_IO_BILL_ENTRY", existingId,
                            "UPDATE", old, incoming, operator, tenantId);
                    }
                } else {
                    StkIoBillEntry deleted = new StkIoBillEntry();
                    deleted.setId(existingId);
                    deleted.setDelFlag(1);
                    deleted.setDeleteBy(operator);
                    deleted.setDeleteTime(now);
                    deleted.setUpdateBy(operator);
                    deleted.setUpdateTime(now);
                    stkIoBillMapper.updateStkIoBillEntryById(deleted);
                    saveEntryChangeLog(resolveStkBillTypeForChangeLog(billType), parenId, "STK_IO_BILL_ENTRY", existingId,
                        "DELETE", oldEntryMap.get(existingId), null, operator, tenantId);
                }
            }
        }
        if (!newEntries.isEmpty()) {
            stkIoBillMapper.batchStkIoBillEntry(newEntries);
            for (StkIoBillEntry inserted : newEntries) {
                saveEntryChangeLog(resolveStkBillTypeForChangeLog(billType), parenId, "STK_IO_BILL_ENTRY", null,
                    "INSERT", null, inserted, operator, tenantId);
            }
        }
    }

    private String resolveStkBillTypeForChangeLog(Integer billType) {
        if (billType == null) {
            return "STK_IO_BILL";
        }
        return "STK_IO_BILL_" + billType;
    }

    private void saveEntryChangeLog(String billType, Long billId, String entryType, Long entryId, String actionType,
                                    Object before, Object after, String operator, String tenantId) {
        GzBillEntryChangeLog rec = new GzBillEntryChangeLog();
        rec.setId(UUID7.generateUUID7());
        rec.setBillType(billType);
        rec.setBillId(billId);
        rec.setEntryType(entryType);
        rec.setEntryId(entryId);
        rec.setActionType(actionType);
        rec.setBeforeJson(before == null ? null : JSON.toJSONString(before));
        rec.setAfterJson(after == null ? null : JSON.toJSONString(after));
        rec.setOperator(operator);
        rec.setOperatorName(com.spd.common.utils.SecurityUtils.getUsernameSafe());
        rec.setChangeTime(DateUtils.getNowDate());
        rec.setTenantId(StringUtils.isNotEmpty(tenantId) ? tenantId : SecurityUtils.requiredScopedTenantIdForSql());
        stkBillEntryChangeLogMapper.insert(rec);
    }

    private boolean isStkIoBillEntryChanged(StkIoBillEntry oldRow, StkIoBillEntry newRow) {
        if (oldRow == null || newRow == null) {
            return false;
        }
        return !Objects.equals(oldRow.getMaterialId(), newRow.getMaterialId())
            || !Objects.equals(oldRow.getQty(), newRow.getQty())
            || !Objects.equals(oldRow.getPrice(), newRow.getPrice())
            || !Objects.equals(oldRow.getAmt(), newRow.getAmt())
            || !Objects.equals(oldRow.getBatchNo(), newRow.getBatchNo())
            || !Objects.equals(oldRow.getBatchNumber(), newRow.getBatchNumber())
            || !Objects.equals(oldRow.getBeginTime(), newRow.getBeginTime())
            || !Objects.equals(oldRow.getEndTime(), newRow.getEndTime())
            || !Objects.equals(oldRow.getMainBarcode(), newRow.getMainBarcode())
            || !Objects.equals(oldRow.getSubBarcode(), newRow.getSubBarcode())
            || !Objects.equals(oldRow.getSupplerId(), newRow.getSupplerId())
            || !Objects.equals(oldRow.getWarehouseId(), newRow.getWarehouseId())
            || !Objects.equals(oldRow.getBillNo(), newRow.getBillNo())
            || !Objects.equals(oldRow.getRemark(), newRow.getRemark());
    }

    /**
     * 校验商品库存
     * @param stkIoBillEntryList
     */
    private void validateInventory(String oldBatchNo,List<StkIoBillEntry> stkIoBillEntryList){
        for(StkIoBillEntry stkIoBillEntry : stkIoBillEntryList){
            String batchNo = stkIoBillEntry.getBatchNo();
            BigDecimal qty = stkIoBillEntry.getQty();//出库数量

            if(!oldBatchNo.equals(batchNo)){
                continue;
            }

            //当前批次实际数量
            BigDecimal inventoryQty = stkInventoryMapper.selectStkInvntoryByBatchNo(batchNo);

            if(qty.compareTo(inventoryQty) > 0){
                throw new ServiceException(String.format("实际库存不足！出库数量：%s，实际库存：%s", qty,inventoryQty));
            }

        }
    }
}
