package com.aarah.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
/**
 * JwtAuthenticationFilter
 *
 * <p>
 * This filter runs once for every incoming HTTP request and is responsible
 * for validating the JWT token sent by the client.
 *
 * <p>
 * Responsibilities:
 * <ul>
 *     <li>Read Authorization header</li>
 *     <li>Extract JWT token</li>
 *     <li>Validate token</li>
 *     <li>Authenticate user in Spring Security context</li>
 * </ul>
 *
 * <p>When a Bearer token is present, {@code status} is ACTIVE, and the token is valid for the
 * loaded user, the security context is set on every request so method security and URL rules
 * always see JWT-backed authentication.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    /**
     * Constructor injection of dependencies.
     *
     * @param jwtService     JWT utility service
     * @param userDetailsService repository to fetch user from DB
     */
    public JwtAuthenticationFilter(JwtService jwtService, CustomUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return HttpMethod.OPTIONS.matches(request.getMethod());
    }

    /**
     * Core filter logic that executes once per request.
     *
     * @param request     incoming HTTP request
     * @param response    outgoing HTTP response
     * @param filterChain filter chain
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        System.out.println("[JWT Filter] Request URI: " + request.getRequestURI() + " | Auth Header: " + (authHeader != null ? "Present" : "None"));
        
        final String jwtToken;
        final String userEmail;
        final String tokenStatus;

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        jwtToken = authHeader.substring(7);

        try {
            userEmail = jwtService.extractEmail(jwtToken);
            tokenStatus = jwtService.extractClaim(jwtToken, claims -> {
                Object value = claims.get("status");
                return value == null ? null : String.valueOf(value);
            });
        } catch (Exception ex) {
            filterChain.doFilter(request, response);
            return;
        }

        if (tokenStatus != null && !"ACTIVE".equalsIgnoreCase(tokenStatus)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (userEmail != null) {
            UserDetails userDetails;
            try {
                userDetails = userDetailsService.loadUserByUsername(userEmail);
            } catch (Exception ex) {
                filterChain.doFilter(request, response);
                return;
            }

            if (userDetails.isEnabled() && jwtService.isTokenValid(jwtToken, userDetails.getUsername())) {
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                System.out.println("JWT VALID -> setting authentication for: " + userDetails.getUsername());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }
}