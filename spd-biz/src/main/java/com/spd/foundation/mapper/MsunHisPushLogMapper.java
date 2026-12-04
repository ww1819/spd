package com.spd.foundation.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 众阳 HIS 推送日志（m_msun_push_log）只读查询。
 */
public interface MsunHisPushLogMapper
{
    /**
     * 按 SPD 主单查询推送日志（最近 50 条）。
     *
     * @param hospitalKey 医院客户键
     * @param tenantId 租户 ID
     * @param billId SPD 主单 ID
     * @param billType 单据类型（可空，如 201/401）
     * @return 推送日志行（字段名与前端约定：api_code、push_status 等）
     */
    List<Map<String, Object>> selectBillPushLogs(
            @Param("hospitalKey") String hospitalKey,
            @Param("tenantId") String tenantId,
            @Param("billId") String billId,
            @Param("billType") String billType);
}
