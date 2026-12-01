package com.spd.gz.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.spd.common.utils.StringUtils;
import com.spd.gz.domain.GzShipmentEntry;
import com.spd.gz.mapper.GzRefundGoodsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 备货退库被出库引用状态（ship_ref_status）重算
 */
@Service
public class GzShipRefStatusService
{
    @Autowired
    private GzRefundGoodsMapper gzRefundGoodsMapper;

    public void recalculate(Long refundStockId)
    {
        if (refundStockId == null)
        {
            return;
        }
        long total = gzRefundGoodsMapper.countRefundStockEntryLines(refundStockId);
        long occupied = gzRefundGoodsMapper.countShipOccupiedRefundStockEntryLines(refundStockId);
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
        gzRefundGoodsMapper.updateShipRefStatus(refundStockId, status);
    }

    public void recalculateBatch(Collection<Long> refundStockIds)
    {
        if (refundStockIds == null || refundStockIds.isEmpty())
        {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (Long id : refundStockIds)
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

    public void recalculateFromShipmentEntries(List<GzShipmentEntry> entries)
    {
        if (entries == null || entries.isEmpty())
        {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (GzShipmentEntry e : entries)
        {
            if (e == null || StringUtils.isEmpty(e.getRefSrcRefundStockId()))
            {
                continue;
            }
            try
            {
                ids.add(Long.parseLong(e.getRefSrcRefundStockId().trim()));
            }
            catch (NumberFormatException ignored)
            {
                // ignore
            }
        }
        recalculateBatch(ids);
    }
}
