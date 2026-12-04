package com.spd.web.controller.monitor;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.spd.common.annotation.Log;
import com.spd.common.core.controller.BaseController;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.enums.BusinessType;
import com.spd.common.utils.StringUtils;
import com.spd.framework.runner.SqlInitRunner;

/**
 * 数据结构补全（不停服手工触发 material 脚本）。
 */
@RestController
@RequestMapping("/monitor/sqlInit")
public class SqlInitController extends BaseController
{
    @Autowired(required = false)
    private SqlInitRunner sqlInitRunner;

    /**
     * 查询结构版本与最近手工执行状态。
     */
    @PreAuthorize("@ss.hasPermi('monitor:sqlinit:run') or @ss.hasPermi('system:config:edit')")
    @GetMapping("/status")
    public AjaxResult status()
    {
        if (sqlInitRunner == null)
        {
            return error("SqlInitRunner 未启用");
        }
        return success(sqlInitRunner.manualStatus());
    }

    /**
     * 执行结构补全。body 可选：{@code forceFull=true} 跑全量脚本。
     */
    @PreAuthorize("@ss.hasPermi('monitor:sqlinit:run') or @ss.hasPermi('system:config:edit')")
    @Log(title = "数据结构补全", businessType = BusinessType.OTHER)
    @PostMapping("/run")
    public AjaxResult run(@RequestBody(required = false) Map<String, Object> body)
    {
        if (sqlInitRunner == null)
        {
            return error("SqlInitRunner 未启用");
        }
        boolean forceFull = false;
        if (body != null && body.get("forceFull") != null)
        {
            Object v = body.get("forceFull");
            forceFull = Boolean.TRUE.equals(v) || "true".equalsIgnoreCase(String.valueOf(v)) || "1".equals(String.valueOf(v));
        }
        String operator = getUserIdStr();
        if (StringUtils.isEmpty(operator))
        {
            operator = getUsername();
        }
        Map<String, Object> result = sqlInitRunner.runManual(forceFull, operator);
        if (Boolean.TRUE.equals(result.get("busy")))
        {
            return AjaxResult.error(String.valueOf(result.get("message")), result);
        }
        if (Boolean.TRUE.equals(result.get("success")))
        {
            return AjaxResult.success("结构补全完成", result);
        }
        return AjaxResult.error(result.get("message") != null ? String.valueOf(result.get("message")) : "结构补全失败", result);
    }
}
