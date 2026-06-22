package com.gateway.core.context;

import org.springframework.web.server.ServerWebExchange;

public final class UserContextHolder {

    private static final String USER_CONTEXT_ATTR = "gateway_user_context";

    private UserContextHolder() {
    }

    public static void setUserContext(ServerWebExchange exchange, UserContext userContext) {
        exchange.getAttributes().put(USER_CONTEXT_ATTR, userContext);
    }

    public static UserContext getUserContext(ServerWebExchange exchange) {
        return (UserContext) exchange.getAttributes().get(USER_CONTEXT_ATTR);
    }

    public static void clear(ServerWebExchange exchange) {
        exchange.getAttributes().remove(USER_CONTEXT_ATTR);
    }
}
