package com.seaspace.connector.domain.port.outbound;

import com.seaspace.connector.domain.model.Operation;
import java.util.Map;
import reactor.core.publisher.Mono;

public interface OperationExecutionPort {
    Mono<String> execute(Operation operation, String baseUrl, String token, Map<String, Object> context);
}
