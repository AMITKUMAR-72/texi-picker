package com.example.dispatch.Config;

import com.example.dispatch.Handler.DispatchWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final DispatchWebSocketHandler webSocketHandler;

    public WebSocketConfig(DispatchWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(webSocketHandler, "/ws/**")
                .setAllowedOrigins("*");
    }
}
