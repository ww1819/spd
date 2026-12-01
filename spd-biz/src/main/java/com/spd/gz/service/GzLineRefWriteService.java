package com.spd.gz.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.uuid.UUID7;
import com.spd.foundation.mapper.FdMaterialMapper;
import com.spd.gz.domain.GzOrderEntryCodeRef;
import com.spd.gz.domain.GzRefundGoods;
import com.spd.gz.domain.GzRefundGoodsEntry;
import com.spd.gz.domain.GzRefundGoodsEntryRef;
import com.spd.gz.domain.GzShipment;
import com.spd.gz.domain.GzShipmentEntry;
import com.spd.gz.domain.GzShipmentEntryRef;
import com.spd.common.exception.ServiceException;
import com.spd.gz.mapper.GzOrderEntryCodeRefMapper;
import com.spd.gz.mapper.GzRefundGoodsEntryRefMapper;
import com.spd.gz.mapper.GzShipmentEntryRefMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 高值单据明细引用关系写入（UUID7）
 */
@Service
public class GzLineRefWriteService
{
    public static final String KIND_ACCEPTANCE = "GZ_ACCEPTANCE";
    public static final String KIND_SHIPMENT = "GZ_SHIPMENT";
    public static final String KIND_REFUND_GOODS = "GZ_REFUND_GOODS";
    public static final String KIND_REFUND_STOCK = "GZ_REFUND_STOCK";

    @Autowired
    private GzOrderEntryCodeRefMapper gzOrderEntryCodeRefMapper;

    @Autowired
    private GzShipmentEntryRefMapper gzShipmentEntryRefMapper;

    @Autowired
    private GzRefundGoodsEntryRefMapper gzRefundGoodsEntryRefMapper;

    @Autowired
    private FdMaterialMapper fdMaterialMapper;

    @Autowired
    private GzShipmentRefStatusService gzShipmentRefStatusService;

    @Autowired
    private GzShipRefStatusService gzShipRefStatusService;

    @Autowired
    private GzThRefStatusService gzThRefStatusService;

    public void deleteOutboundRefs(Long shipmentId)
    {
        if (shipmentId == null)
        {
            return;
        }
        String mid = String.valueOf(shipmentId);
        List<String> acceptanceIds = gzOrderEntryCodeRefMapper.selectSrcAcceptanceIdsByTgtMainId(mid, KIND_SHIPMENT);
        List<GzShipmentEntryRef> shipRefs = gzShipmentEntryRefMapper.selectByTgtMainId(mid, KIND_SHIPMENT);
        java.util.Set<Long> refundStockIds = new java.util.HashSet<>();
        if (shipRefs != null)
        {
            for (GzShipmentEntryRef r : shipRefs)
            {
                if (r == null || !KIND_REFUND_STOCK.equals(r.getSrcBillKind()) || StringUtils.isEmpty(r.getSrcMainId()))
                {
                    continue;
                }
                try
                {
                    refundStockIds.add(Long.parseLong(r.getSrcMainId().trim()));
                }
                catch (NumberFormatException ignored)
                {
                    // ignore
                }
            }
        }
        gzOrderEntryCodeRefMapper.deleteByTgtMainIdAndKind(mid, KIND_SHIPMENT);
        gzShipmentEntryRefMapper.deleteByParenShipmentId(shipmentId);
        gzShipmentRefStatusService.recalculateByAcceptanceIdStr(acceptanceIds);
        gzShipRefStatusService.recalculateBatch(refundStockIds);
    }

    /**
     * 保存前校验：验收条码在出库维度未被其他出库单占用
     */
    public void assertBarcodeNotOccupiedByOthers(List<GzShipmentEntry> entries, Long currentShipmentId)
    {
        if (entries == null || entries.isEmpty())
        {
            return;
        }
        List<String> lineIds = new ArrayList<>();
        for (GzShipmentEntry e : entries)
        {
            if (e != null && StringUtils.isNotEmpty(e.getRefSrcBarcodeLineId()))
            {
                lineIds.add(e.getRefSrcBarcodeLineId().trim());
            }
        }
        if (lineIds.isEmpty())
        {
            return;
        }
        String exclude = currentShipmentId != null ? String.valueOf(currentShipmentId) : null;
        List<java.util.Map<String, Object>> occupied =
            gzOrderEntryCodeRefMapper.selectOccupiedByBarcodeLineIds(lineIds, KIND_SHIPMENT, exclude);
        if (occupied != null && !occupied.isEmpty())
        {
            java.util.Map<String, Object> first = occupied.get(0);
            String code = first.get("inHospitalCode") != null ? String.valueOf(first.get("inHospitalCode")) : "";
            String billNo = first.get("tgtBillNo") != null ? String.valueOf(first.get("tgtBillNo")) : "";
            throw new ServiceException(String.format(
                "院内码 %s 已被出库单 %s 引用，不可重复引用", code, billNo));
        }
    }

    public void persistOutboundRefs(GzShipment sh, List<GzShipmentEntry> entries)
    {
        if (sh == null || sh.getId() == null || entries == null || entries.isEmpty())
        {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(sh.getTenantId()) ? sh.getTenantId() : SecurityUtils.getCustomerId();
        String userId = SecurityUtils.getUserIdStr();
        String userName = SecurityUtils.getUsernameSafe();
        Date now = new Date();
        String mainId = String.valueOf(sh.getId());
        String billNo = sh.getShipmentNo();
        Long whId = sh.getWarehouseId();

        List<GzOrderEntryCodeRef> codeList = new ArrayList<>();
        List<GzShipmentEntryRef> shipList = new ArrayList<>();

        for (GzShipmentEntry e : entries)
        {
            if (e == null || e.getId() == null)
            {
                continue;
            }
            if (hasOutboundRefundStockRef(e))
            {
                if (hasOutboundAcceptanceRef(e))
                {
                    throw new ServiceException("同一明细不可同时引用备货验收单与备货退库单");
                }
                shipList.add(buildShipmentRef(sh, e, tenantId, userId, userName, now, mainId, billNo,
                    KIND_REFUND_STOCK, e.getRefSrcRefundStockId(), e.getRefSrcRefundStockNo(),
                    e.getRefSrcRefundStockEntryId(), "引用备货退库生成备货出库明细"));
                continue;
            }
            if (!hasOutboundAcceptanceRef(e))
            {
                continue;
            }
            String tgtEid = String.valueOf(e.getId());
            String matName = resolveMaterialName(e.getMaterialId());

            GzOrderEntryCodeRef cr = new GzOrderEntryCodeRef();
            cr.setId(UUID7.generateUUID7());
            cr.setTenantId(tenantId);
            cr.setSrcAcceptanceId(e.getRefSrcAcceptanceId());
            cr.setSrcAcceptanceNo(e.getRefSrcAcceptanceNo());
            cr.setSrcOrderEntryId(e.getRefSrcOrderEntryId());
            cr.setSrcBarcodeLineId(e.getRefSrcBarcodeLineId());
            cr.setSrcInHospitalCode(e.getInHospitalCode());
            cr.setTgtBillKind(KIND_SHIPMENT);
            cr.setTgtMainId(mainId);
            cr.setTgtBillNo(billNo);
            cr.setTgtEntryId(tgtEid);
            cr.setRefPurpose("引用备货验收生成备货出库明细");
            cr.setMaterialId(e.getMaterialId());
            cr.setMaterialName(matName);
            cr.setWarehouseId(whId);
            cr.setCreateBy(userId);
            cr.setCreateByName(userName);
            cr.setCreateTime(now);
            codeList.add(cr);

            shipList.add(buildShipmentRef(sh, e, tenantId, userId, userName, now, mainId, billNo,
                KIND_ACCEPTANCE, e.getRefSrcAcceptanceId(), e.getRefSrcAcceptanceNo(),
                StringUtils.isNotEmpty(e.getRefSrcBarcodeLineId()) ? e.getRefSrcBarcodeLineId() : e.getRefSrcOrderEntryId(),
                "引用备货验收生成备货出库明细"));
        }

        if (!codeList.isEmpty())
        {
            gzOrderEntryCodeRefMapper.batchInsert(codeList);
        }
        if (!shipList.isEmpty())
        {
            gzShipmentEntryRefMapper.batchInsert(shipList);
        }

        java.util.Set<String> acceptanceIds = new java.util.HashSet<>();
        for (GzShipmentEntry e : entries)
        {
            if (e != null && StringUtils.isNotEmpty(e.getRefSrcAcceptanceId()))
            {
                acceptanceIds.add(e.getRefSrcAcceptanceId());
            }
        }
        gzShipmentRefStatusService.recalculateByAcceptanceIdStr(acceptanceIds);
        gzShipRefStatusService.recalculateFromShipmentEntries(entries);
    }

    private boolean hasOutboundAcceptanceRef(GzShipmentEntry e)
    {
        return StringUtils.isNotEmpty(e.getRefSrcAcceptanceId())
            && (StringUtils.isNotEmpty(e.getRefSrcBarcodeLineId()) || StringUtils.isNotEmpty(e.getRefSrcOrderEntryId()));
    }

    private boolean hasOutboundRefundStockRef(GzShipmentEntry e)
    {
        return e != null && StringUtils.isNotEmpty(e.getRefSrcRefundStockId())
            && StringUtils.isNotEmpty(e.getRefSrcRefundStockEntryId());
    }

    private GzShipmentEntryRef buildShipmentRef(GzShipment sh, GzShipmentEntry e, String tenantId, String userId,
        String userName, Date now, String mainId, String billNo, String srcKind, String srcMainId, String srcBillNo,
        String srcDetailId, String purpose)
    {
        String tgtEid = String.valueOf(e.getId());
        GzShipmentEntryRef sr = new GzShipmentEntryRef();
        sr.setId(UUID7.generateUUID7());
        sr.setTenantId(tenantId);
        sr.setShipmentEntryId(tgtEid);
        sr.setSrcBillKind(srcKind);
        sr.setSrcMainId(srcMainId);
        sr.setSrcBillNo(srcBillNo);
        sr.setSrcDetailId(srcDetailId);
        sr.setSrcInHospitalCode(e.getInHospitalCode());
        sr.setTgtBillKind(KIND_SHIPMENT);
        sr.setTgtMainId(mainId);
        sr.setTgtBillNo(billNo);
        sr.setTgtEntryId(tgtEid);
        sr.setRefPurpose(purpose);
        sr.setMaterialId(e.getMaterialId());
        sr.setMaterialName(resolveMaterialName(e.getMaterialId()));
        sr.setCreateBy(userId);
        sr.setCreateByName(userName);
        sr.setCreateTime(now);
        return sr;
    }

    public void assertRefundStockNotOccupiedByOthers(List<GzShipmentEntry> entries, Long currentShipmentId)
    {
        if (entries == null || entries.isEmpty())
        {
            return;
        }
        List<String> detailIds = new ArrayList<>();
        for (GzShipmentEntry e : entries)
        {
            if (hasOutboundRefundStockRef(e))
            {
                detailIds.add(e.getRefSrcRefundStockEntryId().trim());
            }
        }
        if (detailIds.isEmpty())
        {
            return;
        }
        String exclude = currentShipmentId != null ? String.valueOf(currentShipmentId) : null;
        List<GzShipmentEntryRef> occupied = gzShipmentEntryRefMapper.selectOccupiedRefs(
            KIND_REFUND_STOCK, KIND_SHIPMENT, null, exclude, detailIds);
        if (occupied != null && !occupied.isEmpty())
        {
            GzShipmentEntryRef first = occupied.get(0);
            String code = first.getSrcInHospitalCode() != null ? first.getSrcInHospitalCode() : "";
            String billNo = first.getTgtBillNo() != null ? first.getTgtBillNo() : "";
            throw new ServiceException(String.format("退库明细 %s 已被出库单 %s 引用，不可重复引用", code, billNo));
        }
    }

    public void hydrateShipmentEntryRefs(GzShipment sh)
    {
        if (sh == null || sh.getId() == null || sh.getGzShipmentEntryList() == null)
        {
            return;
        }
        List<GzShipmentEntryRef> refs = gzShipmentEntryRefMapper.selectByTgtMainId(String.valueOf(sh.getId()), KIND_SHIPMENT);
        if (refs == null || refs.isEmpty())
        {
            return;
        }
        Map<String, GzShipmentEntryRef> byEntry = new HashMap<>();
        for (GzShipmentEntryRef r : refs)
        {
            String key = StringUtils.isNotEmpty(r.getTgtEntryId()) ? r.getTgtEntryId() : r.getShipmentEntryId();
            if (StringUtils.isNotEmpty(key))
            {
                byEntry.put(key, r);
            }
        }
        for (GzShipmentEntry e : sh.getGzShipmentEntryList())
        {
            if (e == null || e.getId() == null)
            {
                continue;
            }
            GzShipmentEntryRef r = byEntry.get(String.valueOf(e.getId()));
            if (r == null)
            {
                continue;
            }
            if (KIND_REFUND_STOCK.equals(r.getSrcBillKind()))
            {
                e.setRefSrcRefundStockId(r.getSrcMainId());
                e.setRefSrcRefundStockNo(r.getSrcBillNo());
                e.setRefSrcRefundStockEntryId(r.getSrcDetailId());
            }
            else if (KIND_ACCEPTANCE.equals(r.getSrcBillKind()))
            {
                e.setRefSrcAcceptanceId(r.getSrcMainId());
                e.setRefSrcAcceptanceNo(r.getSrcBillNo());
                if (StringUtils.isEmpty(e.getRefSrcBarcodeLineId()) && StringUtils.isEmpty(e.getRefSrcOrderEntryId()))
                {
                    e.setRefSrcBarcodeLineId(r.getSrcDetailId());
                }
            }
        }
    }

    public void hydrateRefundGoodsEntryRefs(GzRefundGoods bill)
    {
        if (bill == null || bill.getId() == null || bill.getGzRefundGoodsEntryList() == null)
        {
            return;
        }
        List<GzRefundGoodsEntryRef> refs = gzRefundGoodsEntryRefMapper.selectByTgtMainId(
            String.valueOf(bill.getId()), KIND_REFUND_GOODS);
        if (refs == null || refs.isEmpty())
        {
            return;
        }
        Map<String, GzRefundGoodsEntryRef> byEntry = new HashMap<>();
        for (GzRefundGoodsEntryRef r : refs)
        {
            String key = StringUtils.isNotEmpty(r.getTgtEntryId()) ? r.getTgtEntryId() : r.getRefundGoodsEntryId();
            if (StringUtils.isNotEmpty(key))
            {
                byEntry.put(key, r);
            }
        }
        for (GzRefundGoodsEntry e : bill.getGzRefundGoodsEntryList())
        {
            if (e == null || e.getId() == null)
            {
                continue;
            }
            GzRefundGoodsEntryRef r = byEntry.get(String.valueOf(e.getId()));
            if (r == null)
            {
                continue;
            }
            if (KIND_REFUND_STOCK.equals(r.getSrcBillKind()))
            {
                e.setRefSrcRefundStockId(r.getSrcMainId());
                e.setRefSrcRefundStockNo(r.getSrcBillNo());
                e.setRefSrcRefundStockEntryId(r.getSrcDetailId());
            }
            else if (KIND_ACCEPTANCE.equals(r.getSrcBillKind()))
            {
                e.setRefSrcAcceptanceId(r.getSrcMainId());
                e.setRefSrcAcceptanceNo(r.getSrcBillNo());
                if (StringUtils.isEmpty(e.getRefSrcBarcodeLineId()) && StringUtils.isEmpty(e.getRefSrcOrderEntryId()))
                {
                    e.setRefSrcBarcodeLineId(r.getSrcDetailId());
                }
            }
        }
    }

    /** 备货退库：按 GZ_REFUND_STOCK 目标回填引用的出库来源 */
    public void hydrateRefundStockEntryRefs(GzRefundGoods bill)
    {
        if (bill == null || bill.getId() == null || bill.getGzRefundGoodsEntryList() == null)
        {
            return;
        }
        List<GzRefundGoodsEntryRef> refs = gzRefundGoodsEntryRefMapper.selectByTgtMainId(
            String.valueOf(bill.getId()), KIND_REFUND_STOCK);
        if (refs == null || refs.isEmpty())
        {
            return;
        }
        Map<String, GzRefundGoodsEntryRef> byEntry = new HashMap<>();
        for (GzRefundGoodsEntryRef r : refs)
        {
            String key = StringUtils.isNotEmpty(r.getTgtEntryId()) ? r.getTgtEntryId() : r.getRefundGoodsEntryId();
            if (StringUtils.isNotEmpty(key))
            {
                byEntry.put(key, r);
            }
        }
        for (GzRefundGoodsEntry e : bill.getGzRefundGoodsEntryList())
        {
            if (e == null || e.getId() == null)
            {
                continue;
            }
            GzRefundGoodsEntryRef r = byEntry.get(String.valueOf(e.getId()));
            if (r == null)
            {
                continue;
            }
            if (KIND_SHIPMENT.equals(r.getSrcBillKind()))
            {
                e.setRefSrcShipmentId(r.getSrcMainId());
                e.setRefSrcShipmentNo(r.getSrcBillNo());
                e.setRefSrcShipmentEntryId(r.getSrcDetailId());
            }
        }
    }

    public void deleteRefundGoodsRefs(Long refundGoodsParenId)
    {
        if (refundGoodsParenId == null)
        {
            return;
        }
        String mainId = String.valueOf(refundGoodsParenId);
        List<GzRefundGoodsEntryRef> refs = gzRefundGoodsEntryRefMapper.selectByTgtMainId(mainId, KIND_REFUND_GOODS);
        java.util.Set<String> acceptanceIds = new java.util.HashSet<>();
        if (refs != null)
        {
            for (GzRefundGoodsEntryRef r : refs)
            {
                if (r != null && KIND_ACCEPTANCE.equals(r.getSrcBillKind()) && StringUtils.isNotEmpty(r.getSrcMainId()))
                {
                    acceptanceIds.add(r.getSrcMainId().trim());
                }
            }
        }
        gzRefundGoodsEntryRefMapper.deleteByTgtMainIdAndKind(mainId, KIND_REFUND_GOODS);
        gzRefundGoodsEntryRefMapper.deleteByTgtMainIdAndKind(mainId, KIND_REFUND_STOCK);
        gzThRefStatusService.recalculateByAcceptanceIdStr(acceptanceIds);
    }

    public void persistRefundGoodsRefs(GzRefundGoods bill, List<GzRefundGoodsEntry> entries, boolean warehouseStockRefund)
    {
        if (bill == null || bill.getId() == null || entries == null || entries.isEmpty())
        {
            return;
        }
        String tenantId = StringUtils.isNotEmpty(bill.getTenantId()) ? bill.getTenantId() : SecurityUtils.getCustomerId();
        String userId = SecurityUtils.getUserIdStr();
        String userName = SecurityUtils.getUsernameSafe();
        Date now = new Date();
        String mainId = String.valueOf(bill.getId());
        String billNo = bill.getGoodsNo();

        List<GzRefundGoodsEntryRef> list = new ArrayList<>();
        for (GzRefundGoodsEntry e : entries)
        {
            if (e == null || e.getId() == null)
            {
                continue;
            }
            String entryIdStr = String.valueOf(e.getId());
            String matName = resolveMaterialName(e.getMaterialId());

            if (warehouseStockRefund)
            {
                if (StringUtils.isEmpty(e.getRefSrcShipmentId()) || StringUtils.isEmpty(e.getRefSrcShipmentEntryId()))
                {
                    continue;
                }
                GzRefundGoodsEntryRef r = new GzRefundGoodsEntryRef();
                r.setId(UUID7.generateUUID7());
                r.setTenantId(tenantId);
                r.setRefundGoodsEntryId(entryIdStr);
                r.setSrcBillKind(KIND_SHIPMENT);
                r.setSrcMainId(e.getRefSrcShipmentId());
                r.setSrcBillNo(e.getRefSrcShipmentNo());
                r.setSrcDetailId(e.getRefSrcShipmentEntryId());
                r.setSrcInHospitalCode(e.getInHospitalCode());
                r.setTgtBillKind(KIND_REFUND_STOCK);
                r.setTgtMainId(mainId);
                r.setTgtBillNo(billNo);
                r.setTgtEntryId(entryIdStr);
                r.setRefPurpose("引用备货出库生成备货退库明细");
                r.setMaterialId(e.getMaterialId());
                r.setMaterialName(matName);
                r.setCreateBy(userId);
                r.setCreateByName(userName);
                r.setCreateTime(now);
                list.add(r);
            }
            else
            {
                boolean stockRef = StringUtils.isNotEmpty(e.getRefSrcRefundStockId())
                    && StringUtils.isNotEmpty(e.getRefSrcRefundStockEntryId());
                boolean acceptanceRef = StringUtils.isNotEmpty(e.getRefSrcAcceptanceId())
                    && (StringUtils.isNotEmpty(e.getRefSrcBarcodeLineId()) || StringUtils.isNotEmpty(e.getRefSrcOrderEntryId()));
                if (stockRef && acceptanceRef)
                {
                    throw new ServiceException("同一明细不可同时引用备货验收单与备货退库单");
                }
                if (stockRef)
                {
                    GzRefundGoodsEntryRef r = new GzRefundGoodsEntryRef();
                    r.setId(UUID7.generateUUID7());
                    r.setTenantId(tenantId);
                    r.setRefundGoodsEntryId(entryIdStr);
                    r.setSrcBillKind(KIND_REFUND_STOCK);
                    r.setSrcMainId(e.getRefSrcRefundStockId());
                    r.setSrcBillNo(e.getRefSrcRefundStockNo());
                    r.setSrcDetailId(e.getRefSrcRefundStockEntryId());
                    r.setSrcInHospitalCode(e.getInHospitalCode());
                    r.setTgtBillKind(KIND_REFUND_GOODS);
                    r.setTgtMainId(mainId);
                    r.setTgtBillNo(billNo);
                    r.setTgtEntryId(entryIdStr);
                    r.setRefPurpose("引用备货退库生成备货退货明细");
                    r.setMaterialId(e.getMaterialId());
                    r.setMaterialName(matName);
                    r.setCreateBy(userId);
                    r.setCreateByName(userName);
                    r.setCreateTime(now);
                    list.add(r);
                    continue;
                }
                if (!acceptanceRef)
                {
                    continue;
                }
                GzRefundGoodsEntryRef r = new GzRefundGoodsEntryRef();
                r.setId(UUID7.generateUUID7());
                r.setTenantId(tenantId);
                r.setRefundGoodsEntryId(entryIdStr);
                r.setSrcBillKind(KIND_ACCEPTANCE);
                r.setSrcMainId(e.getRefSrcAcceptanceId());
                r.setSrcBillNo(e.getRefSrcAcceptanceNo());
                r.setSrcDetailId(StringUtils.isNotEmpty(e.getRefSrcBarcodeLineId()) ? e.getRefSrcBarcodeLineId() : e.getRefSrcOrderEntryId());
                r.setSrcInHospitalCode(e.getInHospitalCode());
                r.setTgtBillKind(KIND_REFUND_GOODS);
                r.setTgtMainId(mainId);
                r.setTgtBillNo(billNo);
                r.setTgtEntryId(entryIdStr);
                r.setRefPurpose("引用备货验收生成备货退货明细");
                r.setMaterialId(e.getMaterialId());
                r.setMaterialName(matName);
                r.setCreateBy(userId);
                r.setCreateByName(userName);
                r.setCreateTime(now);
                list.add(r);
            }
        }

        if (!warehouseStockRefund)
        {
            assertRefundStockNotOccupiedForTh(entries, mainId);
        }
        if (!list.isEmpty())
        {
            gzRefundGoodsEntryRefMapper.batchInsert(list);
        }
        if (!warehouseStockRefund)
        {
            java.util.Set<String> acceptanceIds = new java.util.HashSet<>();
            for (GzRefundGoodsEntry e : entries)
            {
                if (e != null && StringUtils.isNotEmpty(e.getRefSrcAcceptanceId()))
                {
                    acceptanceIds.add(e.getRefSrcAcceptanceId().trim());
                }
            }
            gzThRefStatusService.recalculateByAcceptanceIdStr(acceptanceIds);
        }
    }

    private void assertRefundStockNotOccupiedForTh(List<GzRefundGoodsEntry> entries, String excludeMainId)
    {
        List<String> detailIds = new ArrayList<>();
        for (GzRefundGoodsEntry e : entries)
        {
            if (e != null && StringUtils.isNotEmpty(e.getRefSrcRefundStockEntryId()))
            {
                detailIds.add(e.getRefSrcRefundStockEntryId().trim());
            }
        }
        if (detailIds.isEmpty())
        {
            return;
        }
        List<GzRefundGoodsEntryRef> occupied = gzRefundGoodsEntryRefMapper.selectOccupiedRefs(
            KIND_REFUND_STOCK, KIND_REFUND_GOODS, null, excludeMainId, detailIds);
        if (occupied != null && !occupied.isEmpty())
        {
            GzRefundGoodsEntryRef first = occupied.get(0);
            String code = first.getSrcInHospitalCode() != null ? first.getSrcInHospitalCode() : "";
            String billNo = first.getTgtBillNo() != null ? first.getTgtBillNo() : "";
            throw new ServiceException(String.format("退库明细 %s 已被退货单 %s 引用，不可重复引用", code, billNo));
        }
    }

    private String resolveMaterialName(Long materialId)
    {
        if (materialId == null)
        {
            return null;
        }
        try
        {
            com.spd.foundation.domain.FdMaterial m = fdMaterialMapper.selectFdMaterialById(materialId);
            return m != null ? m.getName() : null;
        }
        catch (Exception ex)
        {
            return null;
        }
    }
}
