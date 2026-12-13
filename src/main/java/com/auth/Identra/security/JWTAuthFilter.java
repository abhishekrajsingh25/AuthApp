
package com.auth.Identra.security;

import com.auth.Identra.entity.Users;
import com.auth.Identra.service.SessionService;
import com.auth.Identra.service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JWTAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserService userService;
    private final SessionService sessionService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7).trim();

        if (token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Parse and validate the JWT only once.
            Claims claims = jwtService.parseToken(token).getPayload();

            // A refresh token must never authenticate an API request.
            if (!"ACCESS".equals(
                    claims.get("tokenType", String.class))) {
                filterChain.doFilter(request, response);
                return;
            }

            // Avoid replacing an existing authentication.
            if (SecurityContextHolder.getContext().getAuthentication() == null) {

                UUID userId = UUID.fromString(claims.getSubject());

                String sessionIdClaim =
                        claims.get("sessionId", String.class);

                if (sessionIdClaim == null || sessionIdClaim.isBlank()) {
                    throw new IllegalArgumentException("Missing session ID");
                }

                UUID sessionId = UUID.fromString(sessionIdClaim);

                Users user = userService.getUserByIdWithAuthDetails(userId);

                boolean activeSession =
                        sessionService.isSessionActive(sessionId, userId);

                if (user != null && user.isEnabled()
                        && user.isAccountNonLocked()
                        && activeSession) {

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    user,
                                    null,
                                    user.getAuthorities()
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContext context =
                            SecurityContextHolder.createEmptyContext();

                    context.setAuthentication(authentication);
                    SecurityContextHolder.setContext(context);

                    // Make the authenticated session available to the controller
                    request.setAttribute("sessionId", sessionId);
                }
            }

        } catch (JwtException | IllegalArgumentException ex) {
            // Invalid, expired, malformed, or incorrectly signed token.
            SecurityContextHolder.clearContext();
            // Continue as unauthenticated. Protected endpoints will be
            // rejected by the configured AuthenticationEntryPoint.
        }

        filterChain.doFilter(request, response);
    }
}
