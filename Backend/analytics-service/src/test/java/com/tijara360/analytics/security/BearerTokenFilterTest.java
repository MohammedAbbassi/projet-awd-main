package com.tijara360.analytics.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BearerTokenFilterTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    private String issueToken(String email, List<String> roles) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(email)
                .claim("roles", roles)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();
    }

    @Test
    void acceptsValidIdentityAdminJwt() throws Exception {
        BearerTokenFilter filter = new BearerTokenFilter("tijara360-dev-token", SECRET);
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/reports");
        req.addHeader("Authorization", "Bearer " + issueToken("admin@esprit.tn", List.of("ROLE_ADMIN")));
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, new MockFilterChain());

        assertEquals(200, res.getStatus());
        assertEquals("admin@esprit.tn", req.getAttribute("jwtSubject"));
    }

    @Test
    void acceptsDevFallbackToken() throws Exception {
        BearerTokenFilter filter = new BearerTokenFilter("tijara360-dev-token", SECRET);
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/analytics/dashboard");
        req.addHeader("Authorization", "Bearer tijara360-dev-token");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, new MockFilterChain());

        assertEquals(200, res.getStatus());
    }

    @Test
    void rejectsInvalidToken() throws Exception {
        BearerTokenFilter filter = new BearerTokenFilter("tijara360-dev-token", SECRET);
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/reports");
        req.addHeader("Authorization", "Bearer not-a-valid-token");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, new MockFilterChain());

        assertEquals(401, res.getStatus());
    }
}
