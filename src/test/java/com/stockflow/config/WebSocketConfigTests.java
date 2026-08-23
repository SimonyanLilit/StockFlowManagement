package com.stockflow.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.List;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class WebSocketConfigTests {

  private final WebSocketConfig.JwtStompInterceptor interceptor =
      new WebSocketConfig.JwtStompInterceptor(mock(JwtDecoder.class));

  @Test
  void rejectsClientSendDirectlyToBrokerTopic() {
    Message<byte[]> message = sendMessage("/topic/inventory");

    assertThatThrownBy(() -> interceptor.preSend(message, mock(org.springframework.messaging.MessageChannel.class)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("application destinations");
  }

  @Test
  void allowsAuthenticatedClientSendToApplicationDestination() {
    Message<byte[]> message = sendMessage("/app/inventory");

    interceptor.preSend(message, mock(org.springframework.messaging.MessageChannel.class));
  }

  private Message<byte[]> sendMessage(String destination) {
    StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
    accessor.setDestination(destination);
    accessor.setUser(new UsernamePasswordAuthenticationToken("user", "token", List.of()));
    accessor.setLeaveMutable(true);
    return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
  }
}
