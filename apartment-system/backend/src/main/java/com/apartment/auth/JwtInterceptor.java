package com.apartment.auth;

import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 令牌校验拦截器：
 * 1. 解析 Authorization: Bearer xxx，写入 AuthContext；
 * 2. /api/admin/** 只允许管理员访问（前端隐藏按钮不算权限控制）；
 * 3. 请求结束后清空上下文，避免线程复用串号。
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String header = request.getHeader(HEADER);
        if (header == null || !header.startsWith(PREFIX)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        LoginUser user = jwtUtil.parseToken(header.substring(PREFIX.length()).trim());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        AuthContext.set(user);

        String uri = request.getRequestURI();
        if (uri.startsWith("/api/admin") && !BizConst.Role.ADMIN.equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AuthContext.clear();
    }
}
