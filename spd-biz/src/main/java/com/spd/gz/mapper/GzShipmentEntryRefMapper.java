package com.spd.gz.mapper;

import java.util.List;

import com.spd.gz.domain.GzShipmentEntryRef;
import org.apache.ibatis.annotations.Param;

public interface GzShipmentEntryRefMapper
{
    int batchInsert(@Param("list") List<GzShipmentEntryRef> list);

    int deleteByParenShipmentId(@Param("parenId") Long parenId);

    List<GzShipmentEntryRef> selectByTgtMainId(@Param("tgtMainId") String tgtMainId, @Param("tgtBillKind") String tgtBillKind);

    List<GzShipmentEntryRef> selectOccupiedRefs(@Param("srcBillKind") String srcBillKind,
        @Param("tgtBillKind") String tgtBillKind,
        @Param("srcMainId") String srcMainId,
        @Param("excludeTgtMainId") String excludeTgtMainId,
        @Param("srcDetailIds") List<String> srcDetailIds);
}
