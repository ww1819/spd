package com.spd.gz.service;

import java.util.List;

import com.spd.gz.domain.GzDepotInventory;
import com.spd.gz.domain.GzOrder;
import com.spd.gz.domain.GzRefundGoods;
import com.spd.gz.domain.GzRefundGoodsEntry;
import com.spd.gz.domain.GzShipment;
import com.spd.gz.domain.GzShipmentEntry;
import com.spd.gz.domain.vo.GzAcceptanceRefPreviewVo;

/**
 * 高值单据引用（低敏感查询）：备货验收/出库等
 */
public interface IGzRefDocService
{
    /** 已审核的备货验收单列表（入库 101） */
    List<GzOrder> listAuditedAcceptance(GzOrder query);

    /** 指定验收单在指定仓库下仍有库存的备货行（用于出库引用） */
    List<GzDepotInventory> listAcceptanceDepotLines(Long acceptanceOrderId, Long warehouseId);

    /** 引用确认预览：可带入行 + 无库存/已占用缺失条码 */
    GzAcceptanceRefPreviewVo previewAcceptanceRef(Long acceptanceOrderId, Long warehouseId, Long excludeShipmentId);

    /** 已审核备货出库单 */
    List<GzShipment> listAuditedShipment(GzShipment query);

    /** 出库单明细中，在指定科室仍有库存的行（用于退库引用） */
    List<GzShipmentEntry> listShipmentLinesForTk(Long shipmentId, Long departmentId);

    /** 已审核备货退库（refund_status=2），可选仓库、科室 */
    List<GzRefundGoods> listAuditedRefundStock(GzRefundGoods query);

    /**
     * 退库明细中，指定仓库 gz_depot_inventory 数量大于 0、且未被其他出库占用的行。
     * excludeShipmentId 排除当前出库单自身占用。
     */
    List<GzRefundGoodsEntry> listRefundStockLinesForShip(Long refundStockId, Long warehouseId, Long excludeShipmentId);

    /**
     * 退库明细中，指定仓库有库存且供应商与表头一致（明细供应商或库存供应商）的行，供退货引用。
     * supplierId 为空时不按供应商收窄。excludeRefundGoodsId 排除当前退货单自身占用。
     */
    List<GzRefundGoodsEntry> listRefundStockLinesForTh(Long refundStockId, Long warehouseId, Long supplierId, Long excludeRefundGoodsId);
}
