package com.apartment.auth;

import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;

/**
 * 当前请求的登录身份，由拦截器写入、请求结束时清除。
 * 业务层一律从这里取操作人，避免接受前端传入的 ownerId / adminId。
 */
public final class AuthContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    /** 取当前登录账号，未登录直接抛出 401 */
    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
