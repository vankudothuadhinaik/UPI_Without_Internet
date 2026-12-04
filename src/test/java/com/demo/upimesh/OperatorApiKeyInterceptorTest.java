package com.demo.upimesh;

import com.demo.upimesh.config.OperatorApiKeyInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class OperatorApiKeyInterceptorTest {
    @Test
    void rejectsRequestsWhenOperatorKeyIsNotConfigured() throws Exception {
        var response = new MockHttpServletResponse();
        boolean accepted = new OperatorApiKeyInterceptor("").preHandle(
                new MockHttpServletRequest(), response, new Object());

        assertFalse(accepted);
        assertEquals(503, response.getStatus());
    }

    @Test
    void rejectsMissingOrIncorrectKeys() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        request.addHeader("X-Demo-Operator-Key", "wrong-key");

        boolean accepted = new OperatorApiKeyInterceptor("expected-key-at-least-32-characters")
                .preHandle(request, response, new Object());

        assertFalse(accepted);
        assertEquals(401, response.getStatus());
    }

    @Test
    void acceptsConfiguredOperatorKey() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        request.addHeader("X-Demo-Operator-Key", "expected-key-at-least-32-characters");

        boolean accepted = new OperatorApiKeyInterceptor("expected-key-at-least-32-characters")
                .preHandle(request, response, new Object());

        assertTrue(accepted);
        assertEquals(200, response.getStatus());
    }
}
