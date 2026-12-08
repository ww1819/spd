package com.spd.framework.web.exception;

import java.net.SocketTimeoutException;
import java.sql.SQLTimeoutException;
import java.util.concurrent.TimeoutException;
import javax.servlet.http.HttpServletRequest;
import org.apache.catalina.connector.ClientAbortException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import com.spd.common.constant.HttpStatus;
import com.spd.common.core.domain.AjaxResult;
import com.spd.common.exception.DemoModeException;
import com.spd.common.exception.ServiceException;
import com.spd.common.exception.DocRefQtyValidationException;
import com.spd.common.exception.GzInventoryValidationException;
import com.spd.common.exception.user.CaptchaException;
import com.spd.common.exception.user.CaptchaExpireException;
import com.spd.common.exception.user.UserPasswordNotMatchException;
import com.spd.common.exception.user.UserPasswordRetryLimitExceedException;
import com.spd.common.utils.StringUtils;
import com.spd.common.utils.SecurityUtils;
import com.spd.framework.web.filter.RequestCostFilter;

/**
 * 全局异常处理器
 * 
 * @author spd
 */
@RestControllerAdvice
public class GlobalExceptionHandler
{
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 权限校验异常
     * 租户访问设备端被拒时提示：该功能已被限制使用
     */
    @ExceptionHandler(AccessDeniedException.class)
    public AjaxResult handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',权限校验失败'{}'", requestURI, e.getMessage());
        String msg = "没有权限，请联系管理员授权";
        try {
            if (requestURI != null && requestURI.contains("/equipment/")) {
                com.spd.common.core.domain.model.LoginUser user = SecurityUtils.getLoginUser();
                if (user != null && user.getUser() != null && StringUtils.isNotEmpty(user.getUser().getCustomerId())) {
                    msg = "该功能被暂停使用";
                }
            }
        } catch (Exception ignored) { }
        return AjaxResult.error(HttpStatus.FORBIDDEN, msg);
    }

    /**
     * 请求方式不支持
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public AjaxResult handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
            HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',不支持'{}'请求", requestURI, e.getMethod());
        return AjaxResult.error(e.getMessage());
    }

    /**
     * 业务异常
     */
    @ExceptionHandler(ServiceException.class)
    public AjaxResult handleServiceException(ServiceException e, HttpServletRequest request)
    {
        log.error(e.getMessage(), e);
        Integer code = e.getCode();
        return StringUtils.isNotNull(code) ? AjaxResult.error(code, e.getMessage()) : AjaxResult.error(e.getMessage());
    }

    /**
     * 密码错误：附带失败次数与是否须图形验证码，供登录页展示验证码
     */
    @ExceptionHandler(UserPasswordNotMatchException.class)
    public AjaxResult handleUserPasswordNotMatchException(UserPasswordNotMatchException e)
    {
        AjaxResult ajax = AjaxResult.error(e.getMessage());
        if (e.getRetryCount() != null)
        {
            ajax.put("retryCount", e.getRetryCount());
        }
        ajax.put("captchaRequired", e.isCaptchaRequired());
        return ajax;
    }

    /**
     * 验证码错误/过期：须让登录页展示验证码（密码错误达阈值后强制校验时尤为关键）
     */
    @ExceptionHandler({ CaptchaExpireException.class, CaptchaException.class })
    public AjaxResult handleCaptchaException(RuntimeException e)
    {
        AjaxResult ajax = AjaxResult.error(e.getMessage());
        ajax.put("captchaRequired", true);
        return ajax;
    }

    /**
     * 密码错误次数超限锁定
     */
    @ExceptionHandler(UserPasswordRetryLimitExceedException.class)
    public AjaxResult handleUserPasswordRetryLimitExceedException(UserPasswordRetryLimitExceedException e)
    {
        AjaxResult ajax = AjaxResult.error(e.getMessage());
        ajax.put("accountLocked", true);
        ajax.put("captchaRequired", true);
        return ajax;
    }

    /**
     * 高值备货库存明细校验失败（返回行级原因，code=602）
     */
    @ExceptionHandler(GzInventoryValidationException.class)
    public AjaxResult handleGzInventoryValidationException(GzInventoryValidationException e, HttpServletRequest request)
    {
        log.warn("高值库存校验未通过: {}", e.getMessage());
        return new AjaxResult(602, e.getMessage(), e.getLines());
    }

    /**
     * 低值耗材引用单据数量明细校验失败（code=603）
     */
    @ExceptionHandler(DocRefQtyValidationException.class)
    public AjaxResult handleDocRefQtyValidationException(DocRefQtyValidationException e, HttpServletRequest request)
    {
        log.warn("引用数量校验未通过: {}", e.getMessage());
        return new AjaxResult(603, e.getMessage(), e.getLines());
    }

    /**
     * 请求路径中缺少必需的路径变量
     */
    @ExceptionHandler(MissingPathVariableException.class)
    public AjaxResult handleMissingPathVariableException(MissingPathVariableException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求路径中缺少必需的路径变量'{}',发生系统异常.", requestURI, e);
        return AjaxResult.error(String.format("请求路径中缺少必需的路径变量[%s]", e.getVariableName()));
    }

    /**
     * 请求参数类型不匹配
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public AjaxResult handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        log.error("请求参数类型不匹配'{}',发生系统异常.", requestURI, e);
        Class<?> requiredType = e.getRequiredType();
        String requiredTypeName = (requiredType != null) ? requiredType.getName() : "未知类型";
        return AjaxResult.error(String.format("请求参数类型不匹配，参数[%s]要求类型为：'%s'，但输入值为：'%s'", e.getName(), requiredTypeName, e.getValue()));
    }

    /**
     * 超时类异常（DB socket / 连接池等待 / Future 超时等），生产备份按 TIMEOUT 关键字检索。
     */
    @ExceptionHandler({
        SocketTimeoutException.class,
        SQLTimeoutException.class,
        TimeoutException.class
    })
    public AjaxResult handleTimeoutException(Exception e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        String requestId = MDC.get(RequestCostFilter.MDC_REQUEST_ID);
        log.error("TIMEOUT requestId={} uri={} type={} msg={}",
            requestId, requestURI, e.getClass().getSimpleName(), e.getMessage(), e);
        return AjaxResult.error("请求处理超时，请稍后重试或联系管理员排查");
    }

    /**
     * 拦截未知的运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    public AjaxResult handleRuntimeException(RuntimeException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        String requestId = MDC.get(RequestCostFilter.MDC_REQUEST_ID);
        if (isTimeoutLike(e))
        {
            log.error("TIMEOUT requestId={} uri={} type={} msg={}",
                requestId, requestURI, e.getClass().getName(), e.getMessage(), e);
            return AjaxResult.error("请求处理超时，请稍后重试或联系管理员排查");
        }
        log.error("请求地址'{}' requestId={},发生未知异常.", requestURI, requestId, e);
        String errorMessage = e.getMessage() != null ? e.getMessage() : "系统运行时异常";
        return AjaxResult.error(errorMessage);
    }

    /**
     * 客户端已断开或读响应超时（常见于响应体过大、网络慢），无需再写 JSON 错误体。
     */
    @ExceptionHandler(ClientAbortException.class)
    public void handleClientAbort(ClientAbortException e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        String requestId = MDC.get(RequestCostFilter.MDC_REQUEST_ID);
        log.warn("CLIENT_ABORT requestId={} uri={}（客户端中止或响应写入超时）", requestId, requestURI);
    }

    /**
     * 系统异常
     */
    @ExceptionHandler(Exception.class)
    public AjaxResult handleException(Exception e, HttpServletRequest request)
    {
        String requestURI = request.getRequestURI();
        String requestId = MDC.get(RequestCostFilter.MDC_REQUEST_ID);
        if (isTimeoutLike(e))
        {
            log.error("TIMEOUT requestId={} uri={} type={} msg={}",
                requestId, requestURI, e.getClass().getName(), e.getMessage(), e);
            return AjaxResult.error("请求处理超时，请稍后重试或联系管理员排查");
        }
        log.error("请求地址'{}' requestId={},发生系统异常.", requestURI, requestId, e);
        String errorMessage = e.getMessage() != null ? e.getMessage() : "系统异常";
        return AjaxResult.error(errorMessage);
    }

    private static boolean isTimeoutLike(Throwable e)
    {
        Throwable cur = e;
        int depth = 0;
        while (cur != null && depth++ < 12)
        {
            if (cur instanceof SocketTimeoutException
                || cur instanceof SQLTimeoutException
                || cur instanceof TimeoutException)
            {
                return true;
            }
            String name = cur.getClass().getName();
            String msg = cur.getMessage() == null ? "" : cur.getMessage().toLowerCase();
            if (name.contains("Timeout") || msg.contains("timed out") || msg.contains("timeout")
                || (msg.contains("getconnection") && msg.contains("wait")))
            {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    /**
     * 自定义验证异常
     */
    @ExceptionHandler(BindException.class)
    public AjaxResult handleBindException(BindException e)
    {
        log.error(e.getMessage(), e);
        String message = "参数验证失败";
        if (e.getAllErrors() != null && !e.getAllErrors().isEmpty())
        {
            message = e.getAllErrors().get(0).getDefaultMessage();
        }
        return AjaxResult.error(message);
    }

    /**
     * 自定义验证异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleMethodArgumentNotValidException(MethodArgumentNotValidException e)
    {
        log.error(e.getMessage(), e);
        String message = "参数验证失败";
        org.springframework.validation.FieldError fieldError = e.getBindingResult().getFieldError();
        if (fieldError != null)
        {
            message = fieldError.getDefaultMessage();
        }
        return AjaxResult.error(message);
    }

    /**
     * 演示模式异常
     */
    @ExceptionHandler(DemoModeException.class)
    public AjaxResult handleDemoModeException(DemoModeException e)
    {
        return AjaxResult.error("演示模式，不允许操作");
    }
}
