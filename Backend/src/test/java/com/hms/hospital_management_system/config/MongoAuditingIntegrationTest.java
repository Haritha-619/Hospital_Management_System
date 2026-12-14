package com.hms.hospital_management_system.config;

import com.hms.hospital_management_system.common.BaseDocument;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.mongodb.uri=mongodb://localhost:27017/hospitaldb_test"
})
class MongoAuditingIntegrationTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    void shouldAutomaticallyAuditDocument()
            throws InterruptedException {

        assertEquals(
                "hospitaldb_test",
                mongoTemplate.getDb().getName()
        );

        String collection = "audit_test_" + UUID.randomUUID();

        try {
            // Step 1: Create a test document
            TestDocument document = new TestDocument();
            document.name = "Initial Record";

            // Step 2: Save the document
            mongoTemplate.save(document, collection);

            assertNotNull(document.getId());

            // Step 3: Retrieve the saved document
            TestDocument saved = mongoTemplate.findById(
                    document.getId(),
                    TestDocument.class,
                    collection
            );

            assertNotNull(saved);
            assertNotNull(saved.getCreatedAt());
            assertNotNull(saved.getUpdatedAt());

            Instant originalCreatedAt = saved.getCreatedAt();
            Instant originalUpdatedAt = saved.getUpdatedAt();

            // Allow timestamps to differ
            Thread.sleep(50);

            // Step 4: Modify the document
            saved.name = "Updated Record";

            mongoTemplate.save(saved, collection);

            // Step 5: Retrieve the updated document
            TestDocument updated = mongoTemplate.findById(
                    saved.getId(),
                    TestDocument.class,
                    collection
            );

            assertNotNull(updated);

            assertEquals("Updated Record", updated.name);

            assertEquals(
                    originalCreatedAt,
                    updated.getCreatedAt()
            );

            assertTrue(
                    updated.getUpdatedAt()
                            .isAfter(originalUpdatedAt)
            );

        } finally {
            // Remove only the temporary test collection
            mongoTemplate.dropCollection(collection);
        }
    }

    @Document
    static class TestDocument extends BaseDocument {

        private String name;
    }
}