package com.mariuszilinskas.streamix.security.filter;

import com.mariuszilinskas.streamix.web.constant.Headers;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@NullMarked
public class RoleAuthenticationFilter extends OncePerRequestFilter {

    private static final Map<String, String> ALLOWED_ROLES = Map.of(
            "USER", "ROLE_USER",
            "ADMIN", "ROLE_ADMIN"
    );

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String userId = request.getHeader(Headers.USER_ID_HEADER);
        String role = request.getHeader(Headers.USER_ROLE_HEADER);

        if (userId == null && role == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (userId == null || userId.isBlank() || role == null || role.isBlank()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String authority = ALLOWED_ROLES.get(role);

        if (authority == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        var authentication = new UsernamePasswordAuthenticationToken(
                userId,
                null,
                List.of(new SimpleGrantedAuthority(authority))
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }
}

