package com.spd.common.exception.user;

/**
 * 用户密码不正确或不符合规范异常类
 *
 * @author spd
 */
public class UserPasswordNotMatchException extends UserException
{
    private static final long serialVersionUID = 1L;

    /** 当前已累计密码错误次数 */
    private Integer retryCount;

    /** 是否已达阈值，下次须图形验证码 */
    private boolean captchaRequired;

    public UserPasswordNotMatchException()
    {
        super("user.password.not.match", null);
    }

    public UserPasswordNotMatchException(Integer retryCount, boolean captchaRequired)
    {
        super("user.password.not.match", null);
        this.retryCount = retryCount;
        this.captchaRequired = captchaRequired;
    }

    public Integer getRetryCount()
    {
        return retryCount;
    }

    public boolean isCaptchaRequired()
    {
        return captchaRequired;
    }
}
