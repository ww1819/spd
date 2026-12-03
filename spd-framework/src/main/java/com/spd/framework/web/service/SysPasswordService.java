package com.spd.framework.web.service;

import java.util.Date;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import com.spd.common.constant.CacheConstants;
import com.spd.common.constant.Constants;
import com.spd.common.core.domain.entity.SysUser;
import com.spd.common.core.redis.RedisCache;
import com.spd.common.exception.user.UserPasswordNotMatchException;
import com.spd.common.exception.user.UserPasswordRetryLimitExceedException;
import com.spd.common.utils.MessageUtils;
import com.spd.common.utils.SecurityUtils;
import com.spd.framework.manager.AsyncManager;
import com.spd.framework.manager.factory.AsyncFactory;
import com.spd.framework.security.context.AuthenticationContextHolder;

/**
 * 登录密码方法
 * 
 * @author spd
 */
@Component
public class SysPasswordService
{
    @Autowired
    private RedisCache redisCache;

    @Value(value = "${user.password.maxRetryCount}")
    private int maxRetryCount;

    @Value(value = "${user.password.lockTime}")
    private int lockTime;

    /** 连续密码错误达到该次数后，须图形验证码（默认 3） */
    @Value(value = "${user.password.captchaThreshold:3}")
    private int captchaThreshold;

    /**
     * 登录账户密码错误次数缓存键名
     * 
     * @param username 用户名
     * @return 缓存键key
     */
    private String getCacheKey(String username)
    {
        return CacheConstants.PWD_ERR_CNT_KEY + username;
    }

    /**
     * 当前密码错误累计次数（无记录返回 0）
     */
    public int getRetryCount(String username)
    {
        if (username == null || username.trim().isEmpty())
        {
            return 0;
        }
        Integer retryCount = redisCache.getCacheObject(getCacheKey(username.trim()));
        return retryCount == null ? 0 : retryCount.intValue();
    }

    /**
     * 是否已达「须图形验证码」阈值（含全局关闭时按失败次数触发）
     */
    public boolean isCaptchaRequired(String username)
    {
        return getRetryCount(username) >= captchaThreshold;
    }

    public int getCaptchaThreshold()
    {
        return captchaThreshold;
    }

    public int getMaxRetryCount()
    {
        return maxRetryCount;
    }

    public void validate(SysUser user)
    {
        Authentication usernamePasswordAuthenticationToken = AuthenticationContextHolder.getContext();
        String username = usernamePasswordAuthenticationToken.getName();
        String password = usernamePasswordAuthenticationToken.getCredentials().toString();

        Integer retryCount = redisCache.getCacheObject(getCacheKey(username));

        if (retryCount == null)
        {
            retryCount = 0;
        }

        if (retryCount >= Integer.valueOf(maxRetryCount).intValue())
        {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL,
                    MessageUtils.message("user.password.retry.limit.exceed", maxRetryCount, lockTime)));
            throw new UserPasswordRetryLimitExceedException(maxRetryCount, lockTime);
        }

        if (!matches(user, password))
        {
            retryCount = retryCount + 1;
            redisCache.setCacheObject(getCacheKey(username), retryCount, lockTime, TimeUnit.MINUTES);
            // 第 6 次错误当场锁定；第 3 次起须图形验证码
            if (retryCount >= Integer.valueOf(maxRetryCount).intValue())
            {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL,
                        MessageUtils.message("user.password.retry.limit.exceed", maxRetryCount, lockTime)));
                throw new UserPasswordRetryLimitExceedException(maxRetryCount, lockTime);
            }
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL,
                    MessageUtils.message("user.password.retry.limit.count", retryCount)));
            boolean captchaRequired = retryCount >= captchaThreshold;
            throw new UserPasswordNotMatchException(retryCount, captchaRequired);
        }
        else
        {
            clearLoginRecordCache(username);
        }
    }

    public boolean matches(SysUser user, String rawPassword)
    {
        return SecurityUtils.matchesPassword(rawPassword, user.getPassword());
    }

    public void clearLoginRecordCache(String loginName)
    {
        if (redisCache.hasKey(getCacheKey(loginName)))
        {
            redisCache.deleteObject(getCacheKey(loginName));
        }
    }

    /**
     * 查询账户是否因密码错误次数超限被锁定，及预计自动解锁时间（Redis TTL）。
     */
    public PasswordLockStatus getLockStatus(String username)
    {
        PasswordLockStatus status = new PasswordLockStatus();
        if (username == null || username.trim().isEmpty())
        {
            return status;
        }
        String key = getCacheKey(username.trim());
        if (!Boolean.TRUE.equals(redisCache.hasKey(key)))
        {
            return status;
        }
        Integer retryCount = redisCache.getCacheObject(key);
        if (retryCount == null)
        {
            retryCount = 0;
        }
        status.setErrCount(retryCount);
        boolean locked = retryCount >= maxRetryCount;
        status.setLocked(locked);
        if (locked)
        {
            long ttlSeconds = redisCache.getExpire(key);
            if (ttlSeconds > 0)
            {
                status.setUnlockTime(new Date(System.currentTimeMillis() + ttlSeconds * 1000L));
            }
        }
        return status;
    }

    public static final class PasswordLockStatus
    {
        private boolean locked;
        private Integer errCount;
        private Date unlockTime;

        public boolean isLocked()
        {
            return locked;
        }

        public void setLocked(boolean locked)
        {
            this.locked = locked;
        }

        public Integer getErrCount()
        {
            return errCount;
        }

        public void setErrCount(Integer errCount)
        {
            this.errCount = errCount;
        }

        public Date getUnlockTime()
        {
            return unlockTime;
        }

        public void setUnlockTime(Date unlockTime)
        {
            this.unlockTime = unlockTime;
        }
    }
}
