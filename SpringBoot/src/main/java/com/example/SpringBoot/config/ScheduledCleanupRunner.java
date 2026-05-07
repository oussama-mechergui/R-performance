package com.example.SpringBoot.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
@EnableScheduling
public class ScheduledCleanupRunner {

    private static final Logger logger = LoggerFactory.getLogger(ScheduledCleanupRunner.class);

    @Autowired
    private MongoTemplate mongoTemplate;

    // Exécuter toutes les heures
    @Scheduled(fixedDelay = 3600000) // 1 heure
    public void scheduledCleanup() {
        logger.info("Running scheduled cleanup of role collections...");
        cleanupRoleCollections();
    }

    public void cleanupRoleCollections() {
        try {
            List<String> collections = Arrays.asList("athletes", "coachs", "staff_medical", "admins");
            List<String> fieldsToRemove = Arrays.asList(
                    "email", "nomComplet", "motDePass", "verifie", "active",
                    "role", "imageUrl", "imagePublicId", "documentUrl",
                    "documentPublicId", "documentVerified", "documentName",
                    "documentUploadDate", "_class"
            );

            for (String collectionName : collections) {
                try {
                    for (String field : fieldsToRemove) {
                        try {
                            Query query = new Query();
                            Update update = new Update().unset(field);
                            mongoTemplate.updateMulti(query, update, collectionName);
                        } catch (Exception e) {
                            // Ignore field that doesn't exist
                        }
                    }
                    logger.debug("✅ Scheduled cleanup completed for {}", collectionName);
                } catch (Exception e) {
                    logger.warn("Error during scheduled cleanup for {}: {}", collectionName, e.getMessage());
                }
            }
        } catch (Exception e) {
            logger.error("Error in scheduled cleanup: {}", e.getMessage());
        }
    }
}