package com.seaspace.connector.engine.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.core.MongoTemplate;

@Configuration
@EnableMongoAuditing
@RequiredArgsConstructor
@Slf4j
public class MongoConfig implements CommandLineRunner {
    
    private final MongoTemplate mongoTemplate;
    
    @Override
    public void run(String... args) {
        try {
            // Drop conflicting indexes if they exist
            if (mongoTemplate.collectionExists("connectors")) {
                try {
                    mongoTemplate.getCollection("connectors").dropIndex("connectorId");
                    log.info("Dropped conflicting connectorId index");
                } catch (Exception e) {
                    log.debug("Index connectorId doesn't exist or already dropped: {}", e.getMessage());
                }
                
                try {
                    mongoTemplate.getCollection("connectors").dropIndex("connectorId_active_idx");
                    log.info("Dropped old connectorId_active_idx index");
                } catch (Exception e) {
                    log.debug("Index connectorId_active_idx doesn't exist: {}", e.getMessage());
                }
            }
            log.info("MongoDB index cleanup completed");
        } catch (Exception e) {
            log.warn("Failed to cleanup MongoDB indexes: {}", e.getMessage());
        }
    }
}