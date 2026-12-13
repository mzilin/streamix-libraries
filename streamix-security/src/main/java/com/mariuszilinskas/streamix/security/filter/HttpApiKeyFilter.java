package com.mariuszilinskas.streamix.security.filter;

import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

import static com.mariuszilinskas.streamix.web.constant.Headers.API_KEY_HEADER;
import static com.mariuszilinskas.streamix.web.constant.Headers.SERVICE_NAME_HEADER;

@NullMarked
@RequiredArgsConstructor
public class HttpApiKeyFilter extends OncePerRequestFilter {

    private final InboundApiKeyService inboundApiKeyService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String callerServiceName = request.getHeader(SERVICE_NAME_HEADER);
        String providedKey = request.getHeader(API_KEY_HEADER);

        if (!inboundApiKeyService.isValidApiKey(callerServiceName, providedKey)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        filterChain.doFilter(request, response);
    }

}
