package com.seaspace.connector.domain.port.outbound;

import com.seaspace.connector.domain.model.AuthResult;
import com.seaspace.connector.domain.model.ConnectorConfig;
import java.util.Map;
import reactor.core.publisher.Mono;

public interface AuthenticationPort {
    Mono<AuthResult> authenticate(ConnectorConfig config, Map<String, Object> context);
}
