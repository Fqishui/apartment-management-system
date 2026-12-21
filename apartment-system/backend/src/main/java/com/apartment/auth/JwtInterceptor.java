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
 * 2. 按接口前缀校验角色（前端隐藏按钮不算权限控制）：
 *    /api/admin/**    仅 ADMIN；
 *    /api/operator/** ADMIN 与 OPERATOR（管理员可全局督办物业业务）；
 *    /api/owner/**    仅 OWNER；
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
        String role = user.getRole();
        if (uri.startsWith("/api/admin") && !BizConst.Role.ADMIN.equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (uri.startsWith("/api/operator")
                && !BizConst.Role.ADMIN.equals(role) && !BizConst.Role.OPERATOR.equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (uri.startsWith("/api/owner") && !BizConst.Role.OWNER.equals(role)) {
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
