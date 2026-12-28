package org.yassine.gatewayservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayCorsConfigurationTest {

    private static final String FRONTEND_ORIGIN = "http://localhost:5173";

    @Test
    void allowsFrontendPreflightForSupportedRequestHeadersAndMethods() throws Exception {
        CorsFilter filter = new GatewayCorsConfiguration().gatewayCorsFilter(FRONTEND_ORIGIN);
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/requests/1");
        request.addHeader("Origin", FRONTEND_ORIGIN);
        request.addHeader("Access-Control-Request-Method", "PATCH");
        request.addHeader("Access-Control-Request-Headers", "authorization,content-type");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(FRONTEND_ORIGIN, response.getHeader("Access-Control-Allow-Origin"));
        assertTrue(response.getHeader("Access-Control-Allow-Methods").contains("PATCH"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").toLowerCase().contains("authorization"));
        assertTrue(response.getHeader("Access-Control-Allow-Headers").toLowerCase().contains("content-type"));
        assertNull(response.getHeader("Access-Control-Allow-Credentials"));
    }

    @Test
    void exposesInvoiceFilenameHeaderToTheFrontend() throws Exception {
        CorsFilter filter = new GatewayCorsConfiguration().gatewayCorsFilter(FRONTEND_ORIGIN);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/invoices/7/pdf");
        request.addHeader("Origin", FRONTEND_ORIGIN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(FRONTEND_ORIGIN, response.getHeader("Access-Control-Allow-Origin"));
        assertEquals("Content-Disposition", response.getHeader("Access-Control-Expose-Headers"));
        assertEquals(request, chain.getRequest());
    }

    @Test
    void rejectsOtherOrigins() throws Exception {
        CorsFilter filter = new GatewayCorsConfiguration().gatewayCorsFilter(FRONTEND_ORIGIN);
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/requests/1");
        request.addHeader("Origin", "https://untrusted.example");
        request.addHeader("Access-Control-Request-Method", "PATCH");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(403, response.getStatus());
        assertFalse(response.containsHeader("Access-Control-Allow-Origin"));
        assertFalse(response.containsHeader("Access-Control-Allow-Credentials"));
    }
}
