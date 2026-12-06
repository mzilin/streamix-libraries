package com.mariuszilinskas.streamix.observability.logging;

import com.mariuszilinskas.streamix.observability.context.LogContext;
import com.mariuszilinskas.streamix.observability.context.LogContextManager;
import com.mariuszilinskas.streamix.web.constant.Headers;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

public final class LoggingFilter extends OncePerRequestFilter {

    private final String serviceName;
    private final String environment;

    public LoggingFilter(String serviceName, String environment) {
        this.serviceName = serviceName;
        this.environment = environment;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String correlationId = LogContextManager.resolveCorrelationId(
                request.getHeader(Headers.CORRELATION_ID_HEADER)
        );
        String userId = request.getHeader(Headers.USER_ID_HEADER);

        Map<String, String> previousContext = MDC.getCopyOfContextMap();

        try {
            LogContextManager.put(LogContext.MDC_CORRELATION_ID, correlationId);
            LogContextManager.put(LogContext.MDC_USER_ID, userId);
            LogContextManager.put(LogContext.MDC_SERVICE, serviceName);
            LogContextManager.put(LogContext.MDC_ENVIRONMENT, environment);
            response.setHeader(Headers.CORRELATION_ID_HEADER, correlationId);
            filterChain.doFilter(request, response);
        } finally {
            restoreContext(previousContext);
        }
    }

    private static void restoreContext(@Nullable Map<String, String> previousContext) {
        MDC.clear();
        if (previousContext != null) {
            MDC.setContextMap(previousContext);
        }
    }
}
