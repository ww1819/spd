package com.spd.gz.mapper;

import java.util.List;

import com.spd.gz.domain.GzRefundGoodsEntryRef;
import org.apache.ibatis.annotations.Param;

public interface GzRefundGoodsEntryRefMapper
{
    int batchInsert(@Param("list") List<GzRefundGoodsEntryRef> list);

    int deleteByParenRefundGoodsId(@Param("parenId") Long parenId);

    int deleteByTgtMainIdAndKind(@Param("tgtMainId") String tgtMainId, @Param("tgtBillKind") String tgtBillKind);

    List<GzRefundGoodsEntryRef> selectByTgtMainId(@Param("tgtMainId") String tgtMainId, @Param("tgtBillKind") String tgtBillKind);

    List<GzRefundGoodsEntryRef> selectOccupiedRefs(@Param("srcBillKind") String srcBillKind,
        @Param("tgtBillKind") String tgtBillKind,
        @Param("srcMainId") String srcMainId,
        @Param("excludeTgtMainId") String excludeTgtMainId,
        @Param("srcDetailIds") List<String> srcDetailIds);
}
