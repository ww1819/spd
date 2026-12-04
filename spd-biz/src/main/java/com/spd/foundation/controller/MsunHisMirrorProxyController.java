package com.spd.foundation.controller;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.exception.ServiceException;
import com.spd.common.utils.SecurityUtils;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.http.HttpUtils;
import com.spd.foundation.mapper.MsunHisPushLogMapper;
import com.spd.foundation.service.IMsunHisBillPushService;
import com.spd.foundation.support.MsunHisInterfaceSupport;
import com.spd.foundation.support.MsunHisTenantSupport;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 众阳 HIS 镜像查询。
 * <p>
 * 单据推送记录直查本库 {@code m_msun_push_log}；明细批次镜像仍代理 scminterface。
 * </p>
 */
@RestController
@RequestMapping("/foundation/msunHis/mirror")
public class MsunHisMirrorProxyController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(MsunHisMirrorProxyController.class);

    private final IMsunHisBillPushService msunHisBillPushService;
    private final MsunHisInterfaceSupport interfaceSupport;
    private final MsunHisPushLogMapper msunHisPushLogMapper;

    public MsunHisMirrorProxyController(
            IMsunHisBillPushService msunHisBillPushService,
            MsunHisInterfaceSupport interfaceSupport,
            MsunHisPushLogMapper msunHisPushLogMapper)
    {
        this.msunHisBillPushService = msunHisBillPushService;
        this.interfaceSupport = interfaceSupport;
        this.msunHisPushLogMapper = msunHisPushLogMapper;
    }

    /**
     * 按 SPD 单号查推送日志（本库直查，不经接口包）。
     */
    @GetMapping("/bill-his")
    public AjaxResult billHis(
            @RequestParam String billId,
            @RequestParam(required = false) String billType)
    {
        String tenantId = SecurityUtils.getCustomerId();
        msunHisBillPushService.assertMsunIntegratedTenant(tenantId);
        if (StringUtils.isEmpty(billId))
        {
            return AjaxResult.error("billId 不能为空");
        }
        String hospitalKey = MsunHisTenantSupport.requireHospitalKey(tenantId);
        Map<String, Object> data = new LinkedHashMap<>(8);
        data.put("hospitalKey", hospitalKey);
        data.put("tenantId", tenantId);
        data.put("billId", billId);
        data.put("billType", billType);
        try
        {
            List<Map<String, Object>> pushLogs = msunHisPushLogMapper.selectBillPushLogs(
                    hospitalKey, tenantId, billId.trim(), StringUtils.trim(billType));
            data.put("pushLogs", pushLogs != null ? pushLogs : java.util.Collections.emptyList());
            return AjaxResult.success(data);
        }
        catch (DataAccessException ex)
        {
            log.warn("直查 m_msun_push_log 失败 billId={}: {}", billId, ex.getMessage());
            // 表未建或库不可达时返回空列表，避免弹窗超时
            data.put("pushLogs", java.util.Collections.emptyList());
            data.put("queryWarning", "推送日志表不可用或未初始化");
            return AjaxResult.success(data);
        }
    }

    @GetMapping("/entry-his")
    public AjaxResult entryHis(
            @RequestParam(required = false) String pharmacyStockId,
            @RequestParam(required = false) String deptId,
            @RequestParam(required = false) String drugId,
            @RequestParam(required = false) String drugSpecPackingId,
            @RequestParam(required = false) String batchNumber)
    {
        String tenantId = SecurityUtils.getCustomerId();
        msunHisBillPushService.assertMsunIntegratedTenant(tenantId);
        StringBuilder url = new StringBuilder(interfaceSupport.joinUrl(
            MsunHisTenantSupport.spdMirrorApiPrefix(tenantId) + "/entry-his?"));
        appendParam(url, "pharmacyStockId", pharmacyStockId);
        appendParam(url, "deptId", deptId);
        appendParam(url, "drugId", drugId);
        appendParam(url, "drugSpecPackingId", drugSpecPackingId);
        appendParam(url, "batchNumber", batchNumber);
        try
        {
            String raw = HttpUtils.sendGet(url.toString());
            JSONObject json = JSON.parseObject(raw);
            Integer code = json.getInteger("code");
            if (code != null && code == 200)
            {
                return AjaxResult.success(json.get("data"));
            }
            return AjaxResult.error(json.getString("msg") != null ? json.getString("msg") : "查询失败");
        }
        catch (Exception ex)
        {
            throw new ServiceException("HIS镜像查询失败: " + ex.getMessage());
        }
    }

    private static void appendParam(StringBuilder url, String name, String value)
    {
        if (StringUtils.isNotEmpty(value))
        {
            if (url.charAt(url.length() - 1) != '?')
            {
                url.append('&');
            }
            url.append(name).append('=').append(value);
        }
    }
}
