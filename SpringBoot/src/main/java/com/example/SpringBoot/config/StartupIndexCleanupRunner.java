package com.example.SpringBoot.config;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;

@Component
public class StartupIndexCleanupRunner {

    private static final Logger logger = LoggerFactory.getLogger(StartupIndexCleanupRunner.class);

    @Autowired
    private MongoTemplate mongoTemplate;

    // Utiliser @PostConstruct pour garantir l'exécution après l'initialisation complète
    @PostConstruct
    public void cleanupAfterStartup() {
        logger.info("========================================");
        logger.info("STARTING AUTOMATIC CLEANUP AFTER STARTUP");
        logger.info("========================================");

        try {
            // Attendre un peu pour s'assurer que tout est initialisé
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        cleanupRoleCollections();

        logger.info("========================================");
        logger.info("AUTOMATIC CLEANUP COMPLETED");
        logger.info("========================================");
    }

    // Également exécuter quand l'application est prête
    @EventListener(ApplicationReadyEvent.class)
    public void cleanupOnReady() {
        logger.info("Application ready, performing final cleanup...");
        cleanupRoleCollections();
    }

    public void cleanupRoleCollections() {
        try {
            List<String> collections = Arrays.asList("athletes", "coachs", "staff_medical", "admins");
            MongoDatabase database = mongoTemplate.getDb();

            for (String collectionName : collections) {
                try {
                    MongoCollection<Document> collection = database.getCollection(collectionName);

                    logger.info("Processing collection: {}", collectionName);

                    // Supprimer TOUS les champs indésirables
                    List<String> fieldsToRemove = Arrays.asList(
                            "email", "nomComplet", "motDePass", "verifie", "active",
                            "role", "imageUrl", "imagePublicId", "documentUrl",
                            "documentPublicId", "documentVerified", "documentName",
                            "documentUploadDate", "_class"
                    );

                    for (String field : fieldsToRemove) {
                        try {
                            Query query = new Query();
                            Update update = new Update().unset(field);
                            mongoTemplate.updateMulti(query, update, collectionName);
                            logger.debug("Removed field '{}' from {}", field, collectionName);
                        } catch (Exception e) {
                            // Field might not exist, ignore
                        }
                    }

                    // Supprimer tous les index email
                    for (Document index : collection.listIndexes()) {
                        Document key = index.get("key", Document.class);
                        String indexName = index.getString("name");

                        if (key != null && key.containsKey("email")) {
                            try {
                                collection.dropIndex(indexName);
                                logger.info("✅ Dropped email index: {}.{}", collectionName, indexName);
                            } catch (Exception e) {
                                logger.debug("Could not drop index {}.{}", collectionName, indexName);
                            }
                        }
                    }

                    logger.info("✅ Cleaned collection: {}", collectionName);

                } catch (Exception e) {
                    logger.warn("Error processing collection {}: {}", collectionName, e.getMessage());
                }
            }

        } catch (Exception e) {
            logger.error("Fatal error during startup cleanup: {}", e.getMessage());
        }
    }
}