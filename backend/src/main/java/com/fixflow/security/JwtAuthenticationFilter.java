package com.fixflow.security;

import com.fixflow.tenant.TenantContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider tokenProvider;
    private final LoginUserLoader userLoader;
    private final StringRedisTemplate redisTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        try {
            if (header != null && header.startsWith("Bearer ")) {
                String token = header.substring(7).trim();
                try {
                    Claims claims = tokenProvider.parse(token);
                    String jti = claims.getId();
                    if (jti == null || !Boolean.TRUE.equals(redisTemplate.hasKey("auth:blacklist:" + jti))) {
                        Long userId = Long.valueOf(claims.getSubject());
                        Long tenantId = claims.get("tenantId", Number.class).longValue();
                        TenantContext.set(tenantId);
                        LoginUser user = userLoader.load(userId, tenantId);
                        if (user != null && user.getUserId() != null) {
                            Long expectedTenant = claims.get("tenantId", Number.class).longValue();
                            if (expectedTenant.equals(user.getTenantId())) {
                                List<GrantedAuthority> authorities = new ArrayList<>();
                                if (user.getRoles() != null) {
                                    for (String role : user.getRoles()) {
                                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                                    }
                                }
                                if (user.getPerms() != null) {
                                    for (String perm : user.getPerms()) {
                                        authorities.add(new SimpleGrantedAuthority(perm));
                                    }
                                }
                                if (user.isPlatform()) {
                                    authorities.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
                                }
                                UsernamePasswordAuthenticationToken auth =
                                        new UsernamePasswordAuthenticationToken(user, null, authorities);
                                SecurityContextHolder.getContext().setAuthentication(auth);
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // Token 无效或过期：保持未认证状态，由 EntryPoint 返回 401
                }
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }
}
