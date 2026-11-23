package com.mariuszilinskas.streamix.security.filter;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static com.mariuszilinskas.streamix.web.constant.Headers.API_KEY_HEADER;

@NullMarked
@RequiredArgsConstructor
public class ApiKeyFilter extends OncePerRequestFilter {

    private final SecurityProperties securityProperties;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String providedKey = request.getHeader(API_KEY_HEADER);

        if (providedKey == null || !isValidApiKey(providedKey)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isValidApiKey(String providedKey) {
        if (providedKey.isBlank()) {
            return false;
        }

        byte[] providedBytes = providedKey.getBytes(StandardCharsets.UTF_8);
        boolean valid = false;

        for (String expectedKey : securityProperties.inboundKeys().values()) {
            if (expectedKey.isBlank()) {
                continue;
            }

            byte[] expectedBytes = expectedKey.getBytes(StandardCharsets.UTF_8);
            valid |= MessageDigest.isEqual(expectedBytes, providedBytes);
        }

        return valid;
    }

}
