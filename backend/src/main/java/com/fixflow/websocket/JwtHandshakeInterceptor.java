package com.fixflow.websocket;

import com.fixflow.security.JwtTokenProvider;
import com.fixflow.security.LoginUser;
import com.fixflow.security.LoginUserLoader;
import com.fixflow.tenant.TenantContext;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtHandshakeInterceptor implements HandshakeInterceptor {
    private final JwtTokenProvider tokenProvider;
    private final LoginUserLoader userLoader;
    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams().getFirst("token");
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Claims claims = tokenProvider.parse(token);
            String jti = claims.getId();
            if (jti != null && Boolean.TRUE.equals(redisTemplate.hasKey("auth:blacklist:" + jti))) {
                return false;
            }
            Long userId = Long.valueOf(claims.getSubject());
            Long tenantId = claims.get("tenantId", Number.class).longValue();
            LoginUser user = TenantContext.callWith(tenantId, () -> userLoader.load(userId, tenantId));
            if (user == null) {
                return false;
            }
            attributes.put(NotifyWebSocketHandler.ATTR_USER_ID, userId);
            attributes.put(NotifyWebSocketHandler.ATTR_TENANT_ID, tenantId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
