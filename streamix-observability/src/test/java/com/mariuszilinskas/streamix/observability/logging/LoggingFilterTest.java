package com.mariuszilinskas.streamix.observability.logging;

import com.mariuszilinskas.streamix.observability.context.LogContext;
import com.mariuszilinskas.streamix.observability.context.LogContextManager;
import com.mariuszilinskas.streamix.web.constant.Headers;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class LoggingFilterTest {

    private final LoggingFilter filter = new LoggingFilter("my-service", "test");

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void populatesAllMdcKeysOnRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        String correlationId = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";
        request.addHeader(Headers.CORRELATION_ID_HEADER, correlationId);
        request.addHeader(Headers.USER_ID_HEADER, "user-42");

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertThat(response.getHeader(Headers.CORRELATION_ID_HEADER)).isEqualTo(correlationId);
    }

    @Test
    void generatesMissingCorrelationId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        String echoed = response.getHeader(Headers.CORRELATION_ID_HEADER);
        assertThat(echoed).isNotNull();
        assertThat(LogContextManager.isValidCorrelationId(echoed)).isTrue();
    }

    @Test
    void generatesCorrelationIdForInvalidUuid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(Headers.CORRELATION_ID_HEADER, "not-a-uuid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        String echoed = response.getHeader(Headers.CORRELATION_ID_HEADER);
        assertThat(echoed).isNotEqualTo("not-a-uuid");
        assertThat(LogContextManager.isValidCorrelationId(echoed)).isTrue();
    }

    @Test
    void clearsMdcAfterRequest() throws Exception {
        MDC.put("existing-key", "existing-value");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(MDC.get(LogContext.MDC_CORRELATION_ID)).isNull();
        assertThat(MDC.get(LogContext.MDC_USER_ID)).isNull();
        assertThat(MDC.get(LogContext.MDC_SERVICE)).isNull();
        assertThat(MDC.get(LogContext.MDC_ENVIRONMENT)).isNull();
        assertThat(MDC.get("existing-key")).isEqualTo("existing-value");
    }
}
