package com.smartpark.security;

import com.smartpark.model.Profile;
import com.smartpark.model.UserRole;
import com.smartpark.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthFilterTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID ADMIN_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Test
    void missingTokenReturns401() throws Exception {
        AuthFilter filter = createFilter();
        MockResponse res = new MockResponse();
        boolean[] chainCalled = {false};

        filter.doFilter(mockRequest("/api/auth/me", null), res.proxy(), (r, s) -> chainCalled[0] = true);

        assertEquals(401, res.status);
        assertEquals(false, chainCalled[0]);
    }

    @Test
    void invalidTokenReturns401() throws Exception {
        AuthFilter filter = createFilter();
        MockResponse res = new MockResponse();
        boolean[] chainCalled = {false};

        filter.doFilter(mockRequest("/api/auth/me", "Bearer invalid-token"), res.proxy(), (r, s) -> chainCalled[0] = true);

        assertEquals(401, res.status);
        assertEquals(false, chainCalled[0]);
    }

    @Test
    void validCustomerTokenPassesAuthMe() throws Exception {
        AuthFilter filter = createFilter();
        MockResponse res = new MockResponse();
        boolean[] chainCalled = {false};

        filter.doFilter(mockRequest("/api/auth/me", "Bearer customer-token"), res.proxy(), (r, s) -> chainCalled[0] = true);

        assertTrue(chainCalled[0]);
    }

    @Test
    void customerBlockedFromOwnerAndAdminRoutes() throws Exception {
        AuthFilter filter = createFilter();

        MockResponse ownerRes = new MockResponse();
        filter.doFilter(mockRequest("/api/owner/facilities", "Bearer customer-token"), ownerRes.proxy(), (r, s) -> {});
        assertEquals(403, ownerRes.status);

        MockResponse adminRes = new MockResponse();
        filter.doFilter(mockRequest("/api/admin/users", "Bearer customer-token"), adminRes.proxy(), (r, s) -> {});
        assertEquals(403, adminRes.status);
    }

    @Test
    void ownerAllowedOnOwnerRouteButBlockedOnAdminRoute() throws Exception {
        AuthFilter filter = createFilter();

        boolean[] ownerChain = {false};
        MockResponse ownerRes = new MockResponse();
        filter.doFilter(mockRequest("/api/owner/facilities", "Bearer owner-token"), ownerRes.proxy(), (r, s) -> ownerChain[0] = true);
        assertTrue(ownerChain[0]);

        MockResponse adminRes = new MockResponse();
        filter.doFilter(mockRequest("/api/admin/users", "Bearer owner-token"), adminRes.proxy(), (r, s) -> {});
        assertEquals(403, adminRes.status);
    }

    @Test
    void adminAllowedOnAdminRoute() throws Exception {
        AuthFilter filter = createFilter();
        boolean[] adminChain = {false};
        MockResponse res = new MockResponse();

        filter.doFilter(mockRequest("/api/admin/users", "Bearer admin-token"), res.proxy(), (r, s) -> adminChain[0] = true);

        assertTrue(adminChain[0]);
    }

    @Test
    void publicEndpointsBypassAuthFilter() throws Exception {
        AuthFilter filter = createFilter();
        for (String path : new String[]{"/api/health", "/api/health/database", "/api/auth/config", "/api/facilities", "/api/floors/11111111-1111-1111-1111-111111111111/layout"}) {
            boolean[] chainCalled = {false};
            MockResponse res = new MockResponse();
            filter.doFilter(mockRequest("GET", path, null), res.proxy(), (r, s) -> chainCalled[0] = true);
            assertTrue(chainCalled[0], "Expected public access for GET " + path);
        }

        MockResponse postRes = new MockResponse();
        filter.doFilter(mockRequest("POST", "/api/facilities", null), postRes.proxy(), (r, s) -> {});
        assertEquals(401, postRes.status);
    }

    private AuthFilter createFilter() {
        TokenValidator validator = token -> switch (token) {
            case "customer-token" -> Optional.of(CUSTOMER_ID);
            case "owner-token" -> Optional.of(OWNER_ID);
            case "admin-token" -> Optional.of(ADMIN_ID);
            default -> Optional.empty();
        };

        AuthService authService = new AuthService(null) {
            @Override
            public Optional<Profile> getProfileById(UUID userId) {
                if (CUSTOMER_ID.equals(userId)) {
                    return Optional.of(new Profile(CUSTOMER_ID, UserRole.CUSTOMER, "Customer", null, null, OffsetDateTime.now(), OffsetDateTime.now()));
                }
                if (OWNER_ID.equals(userId)) {
                    return Optional.of(new Profile(OWNER_ID, UserRole.OWNER, "Owner", null, null, OffsetDateTime.now(), OffsetDateTime.now()));
                }
                if (ADMIN_ID.equals(userId)) {
                    return Optional.of(new Profile(ADMIN_ID, UserRole.ADMIN, "Admin", null, null, OffsetDateTime.now(), OffsetDateTime.now()));
                }
                return Optional.empty();
            }
        };

        return new AuthFilter(validator, authService);
    }

    private static HttpServletRequest mockRequest(String path, String authHeader) {
        return mockRequest("GET", path, authHeader);
    }

    private static HttpServletRequest mockRequest(String methodName, String path, String authHeader) {
        Map<String, Object> attrs = new HashMap<>();
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMethod" -> methodName;
                    case "getRequestURI" -> "/smartpark" + path;
                    case "getContextPath" -> "/smartpark";
                    case "getHeader" -> "Authorization".equals(args[0]) ? authHeader : null;
                    case "setAttribute" -> { attrs.put((String) args[0], args[1]); yield null; }
                    case "getAttribute" -> attrs.get(args[0]);
                    default -> null;
                }
        );
    }

    private static final class MockResponse {
        int status = 200;
        final StringWriter body = new StringWriter();

        HttpServletResponse proxy() {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setStatus" -> { status = (int) args[0]; yield null; }
                        case "getWriter" -> new PrintWriter(body);
                        default -> null;
                    }
            );
        }
    }
}
