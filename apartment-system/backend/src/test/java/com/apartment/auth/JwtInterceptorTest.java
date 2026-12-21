package com.apartment.auth;

import com.apartment.common.BizConst;
import com.apartment.common.BusinessException;
import com.apartment.common.ResultCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 令牌拦截器的接口前缀权限测试：验证三大平台入口的角色边界。
 */
class JwtInterceptorTest {

    private static final String SECRET = "apartment-management-system-jwt-secret-key-2026";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 720);
    private final JwtInterceptor interceptor = new JwtInterceptor(jwtUtil);

    /** 占位处理器：拦截器只关心是否为 HandlerMethod，不关心具体业务方法。 */
    public static class SampleHandler {
        public void handle() {
        }
    }

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    private HandlerMethod handlerMethod() throws NoSuchMethodException {
        return new HandlerMethod(new SampleHandler(), SampleHandler.class.getMethod("handle"));
    }

    private MockHttpServletRequest request(String uri, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        if (token != null) {
            request.addHeader("Authorization", "Bearer " + token);
        }
        return request;
    }

    private String token(String role) {
        return jwtUtil.createToken(1L, "tester", role);
    }

    private ResultCode deniedRole(String uri, String role) throws NoSuchMethodException {
        BusinessException e = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request(uri, token(role)), new MockHttpServletResponse(), handlerMethod()));
        return e.getResultCode();
    }

    @Test
    void adminPrefixAllowsOnlyAdmin() throws Exception {
        assertTrue(interceptor.preHandle(request("/api/admin/accounts", token(BizConst.Role.ADMIN)),
                new MockHttpServletResponse(), handlerMethod()));
        assertEquals(ResultCode.FORBIDDEN, deniedRole("/api/admin/accounts", BizConst.Role.OPERATOR));
        assertEquals(ResultCode.FORBIDDEN, deniedRole("/api/admin/accounts", BizConst.Role.OWNER));
    }

    @Test
    void operatorPrefixAllowsAdminAndOperator() throws Exception {
        assertTrue(interceptor.preHandle(request("/api/operator/applications", token(BizConst.Role.ADMIN)),
                new MockHttpServletResponse(), handlerMethod()));
        assertTrue(interceptor.preHandle(request("/api/operator/applications", token(BizConst.Role.OPERATOR)),
                new MockHttpServletResponse(), handlerMethod()));
        assertEquals(ResultCode.FORBIDDEN, deniedRole("/api/operator/applications", BizConst.Role.OWNER));
    }

    @Test
    void ownerPrefixAllowsOnlyOwner() throws Exception {
        assertTrue(interceptor.preHandle(request("/api/owner/profile", token(BizConst.Role.OWNER)),
                new MockHttpServletResponse(), handlerMethod()));
        assertEquals(ResultCode.FORBIDDEN, deniedRole("/api/owner/profile", BizConst.Role.ADMIN));
        assertEquals(ResultCode.FORBIDDEN, deniedRole("/api/owner/profile", BizConst.Role.OPERATOR));
    }

    @Test
    void missingTokenIsUnauthorized() throws Exception {
        BusinessException e = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request("/api/owner/profile", null),
                        new MockHttpServletResponse(), handlerMethod()));
        assertEquals(ResultCode.UNAUTHORIZED, e.getResultCode());
    }
}
