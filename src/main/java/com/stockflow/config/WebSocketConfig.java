package com.stockflow.config;

import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Configures authenticated STOMP messaging and destination-level authorization.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final JwtDecoder jwtDecoder;

    public WebSocketConfig(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new JwtStompInterceptor(jwtDecoder));
    }

    static final class JwtStompInterceptor implements ChannelInterceptor {
        private final JwtDecoder decoder;

        JwtStompInterceptor(JwtDecoder decoder) {
            this.decoder = decoder;
        }

        @Override
        public Message<?> preSend(Message<?> message, MessageChannel channel) {
            StompHeaderAccessor accessor = org.springframework.messaging.support.MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
            if (accessor == null) return message;
            if (accessor.getCommand() == StompCommand.CONNECT) {
                String value = accessor.getFirstNativeHeader("Authorization");
                if (value == null || !value.startsWith("Bearer "))
                    throw new IllegalArgumentException("Bearer token required");
                Jwt jwt = decoder.decode(value.substring(7));
                List<String> roleClaims = jwt.getClaimAsStringList("roles");
                List<SimpleGrantedAuthority> authorities = (roleClaims == null ? List.<String>of() : roleClaims).stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
                accessor.setUser(new UsernamePasswordAuthenticationToken(jwt.getSubject(), jwt, authorities));
            }
            if (accessor.getCommand() == StompCommand.SUBSCRIBE) authorizeSubscription(accessor);
            if (accessor.getCommand() == StompCommand.SEND) authorizeSend(accessor);
            return message;
        }

        private void authorizeSubscription(StompHeaderAccessor accessor) {
            Authentication user = requireAuthenticated(accessor);
            String destination = accessor.getDestination();
            if (destination == null) throw new IllegalArgumentException("Destination required");
            if (destination.equals("/topic/low-stock") && !hasAny(user, "ROLE_ADMIN", "ROLE_MANAGER"))
                throw new IllegalArgumentException("Not authorized for low-stock events");
            if (!destination.startsWith("/topic/") && !destination.equals("/user/queue/notifications"))
                throw new IllegalArgumentException("Subscription destination is not allowed");
        }

        private void authorizeSend(StompHeaderAccessor accessor) {
            requireAuthenticated(accessor);
            String destination = accessor.getDestination();
            if (destination == null || !destination.startsWith("/app/")) {
                throw new IllegalArgumentException("Client messages may only target application destinations");
            }
        }

        private Authentication requireAuthenticated(StompHeaderAccessor accessor) {
            Authentication user = (Authentication) accessor.getUser();
            if (user == null || !user.isAuthenticated()) {
                throw new IllegalArgumentException("Authentication required");
            }
            return user;
        }

        private boolean hasAny(Authentication user, String... roles) {
            for (String role : roles) if (user.getAuthorities().contains(new SimpleGrantedAuthority(role))) return true;
            return false;
        }
    }
}
