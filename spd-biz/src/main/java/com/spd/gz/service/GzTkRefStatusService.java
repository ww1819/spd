package com.spd.gz.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.spd.common.utils.StringUtils;
import com.spd.gz.domain.GzRefundGoodsEntry;
import com.spd.gz.mapper.GzShipmentMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 备货出库被退库引用状态（tk_ref_status）重算
 */
@Service
public class GzTkRefStatusService
{
    @Autowired
    private GzShipmentMapper gzShipmentMapper;

    public void recalculate(Long shipmentId)
    {
        if (shipmentId == null)
        {
            return;
        }
        long total = gzShipmentMapper.countShipmentEntryLines(shipmentId);
        long occupied = gzShipmentMapper.countTkOccupiedShipmentEntryLines(shipmentId);
        int status = 0;
        if (total > 0)
        {
            if (occupied <= 0)
            {
                status = 0;
            }
            else if (occupied >= total)
            {
                status = 2;
            }
            else
            {
                status = 1;
            }
        }
        gzShipmentMapper.updateTkRefStatus(shipmentId, status);
    }

    public void recalculateBatch(Collection<Long> shipmentIds)
    {
        if (shipmentIds == null || shipmentIds.isEmpty())
        {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (Long id : shipmentIds)
        {
            if (id != null)
            {
                ids.add(id);
            }
        }
        for (Long id : ids)
        {
            recalculate(id);
        }
    }

    public void recalculateFromRefundStockEntries(List<GzRefundGoodsEntry> entries)
    {
        if (entries == null || entries.isEmpty())
        {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (GzRefundGoodsEntry e : entries)
        {
            if (e == null || StringUtils.isEmpty(e.getRefSrcShipmentId()))
            {
                continue;
            }
            try
            {
                ids.add(Long.parseLong(e.getRefSrcShipmentId().trim()));
            }
            catch (NumberFormatException ignored)
            {
                // ignore
            }
        }
        recalculateBatch(ids);
    }
}
