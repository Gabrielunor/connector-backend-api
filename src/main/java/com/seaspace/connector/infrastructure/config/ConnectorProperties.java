package com.seaspace.connector.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "connector")
@Getter
@Setter
public class ConnectorProperties {

    private Defaults defaults = new Defaults();
    private Execution execution = new Execution();

    @Getter
    @Setter
    public static class Defaults {
        private String registrationUser = "system";
        private String registrationDescription = "Connector registration";
        private String updateDescription = "Connector updated";
        private String deletionDescription = "Connector deleted";
    }

    @Getter
    @Setter
    public static class Execution {
        private String pathVariablePrefix = "pathVar";
        private String basePath = "/execute";
    }
}
