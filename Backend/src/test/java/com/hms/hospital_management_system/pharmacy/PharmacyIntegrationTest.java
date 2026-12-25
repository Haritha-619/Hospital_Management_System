package com.hms.hospital_management_system.pharmacy;

import com.hms.hospital_management_system.medicalrecord.MedicalRecord;
import com.hms.hospital_management_system.user.User;

import org.bson.Document;
import org.bson.types.ObjectId;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.data.mongodb.core.MongoTemplate;

import org.springframework.http.HttpStatus;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PharmacyIntegrationTest {

    // Separate database for automated testing.

    private static final String DATABASE_NAME =
            "hospitaldb_pharmacy_test_"
                    + UUID.randomUUID()
                    .toString()
                    .replace("-", "");

    private static final String JWT_SECRET =
            generateTestSecret();

    @DynamicPropertySource
    static void configureTestProperties(
            DynamicPropertyRegistry registry
    ) {

        registry.add(
                "spring.mongodb.uri",
                () -> "mongodb://127.0.0.1:27017/"
                        + DATABASE_NAME
        );

        registry.add(
                "hms.jwt.secret",
                () -> JWT_SECRET
        );
    }

    @Autowired
    private PharmacyService pharmacyService;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    void shouldManageInventoryAndPreventInvalidDispensing() {

        // Verify that the test uses an isolated database.

        assertEquals(
                DATABASE_NAME,
                mongoTemplate.getDb().getName()
        );

        // Create fictional user fixtures.

        createUser(
                "pharmacy_test_admin",
                "ADMIN"
        );

        createUser(
                "pharmacy_test_staff",
                "PHARMACIST"
        );

        // Create fictional prescription data.

        ObjectId recordId = new ObjectId();

        Document prescription = new Document()
                .append("medicineName", "DEMO-MEDICINE")
                .append("dosage", "DEMO ONLY")
                .append("frequency", "DEMO ONLY")
                .append("duration", "DEMO ONLY")
                .append(
                        "instructions",
                        "Automated test fixture only"
                );

        Document medicalRecord = new Document()
                .append("_id", recordId)
                .append(
                        "appointmentId",
                        new ObjectId().toHexString()
                )
                .append(
                        "patientId",
                        new ObjectId().toHexString()
                )
                .append(
                        "doctorId",
                        new ObjectId().toHexString()
                )
                .append("diagnosis", "Test fixture")
                .append(
                        "prescriptions",
                        List.of(prescription)
                );

        mongoTemplate.getCollection(
                mongoTemplate.getCollectionName(
                        MedicalRecord.class
                )
        ).insertOne(medicalRecord);

        String medicalRecordId =
                recordId.toHexString();

        // TEST 1 - Create a medicine.

        PharmacyService.MedicineResponse medicine =
                pharmacyService.createMedicine(

                        new PharmacyService.MedicineRequest(
                                "TEST-MED-001",
                                "DEMO-MEDICINE",
                                20
                        ),

                        "pharmacy_test_admin"
                );

        assertNotNull(medicine.id());

        assertEquals(
                0,
                medicine.stockQuantity()
        );

        String medicineId = medicine.id();

        // TEST 2 - Add stock.

        PharmacyService.MedicineResponse restocked =
                pharmacyService.restockMedicine(

                        medicineId,

                        new PharmacyService.StockRequest(
                                100
                        ),

                        "pharmacy_test_staff"
                );

        assertEquals(
                100,
                restocked.stockQuantity()
        );

        // TEST 3 - Retrieve prescription.

        PharmacyService.PrescriptionResponse result =
                pharmacyService.getPrescription(

                        medicalRecordId,

                        "pharmacy_test_staff"
                );

        assertEquals(
                1,
                result.prescriptions().size()
        );

        assertEquals(
                "DEMO-MEDICINE",
                result.prescriptions()
                        .getFirst()
                        .medicineName()
        );

        // TEST 4 - Reject insufficient stock.

        ResponseStatusException insufficientStock =
                assertThrows(

                        ResponseStatusException.class,

                        () -> pharmacyService.dispenseMedicine(

                                medicineId,

                                new PharmacyService.DispenseRequest(
                                        medicalRecordId,
                                        0,
                                        101
                                ),

                                "pharmacy_test_staff"
                        )
                );

        assertEquals(
                HttpStatus.CONFLICT,
                insufficientStock.getStatusCode()
        );

        assertEquals(
                100,

                pharmacyService.getMedicine(
                        medicineId,
                        "pharmacy_test_staff"
                ).stockQuantity()
        );

        // TEST 5 - Successfully dispense medicine.

        PharmacyService.MedicineResponse dispensed =
                pharmacyService.dispenseMedicine(

                        medicineId,

                        new PharmacyService.DispenseRequest(
                                medicalRecordId,
                                0,
                                10
                        ),

                        "pharmacy_test_staff"
                );

        assertEquals(
                90,
                dispensed.stockQuantity()
        );

        // TEST 6 - Prevent duplicate dispensing.

        ResponseStatusException duplicateDispensing =
                assertThrows(

                        ResponseStatusException.class,

                        () -> pharmacyService.dispenseMedicine(

                                medicineId,

                                new PharmacyService.DispenseRequest(
                                        medicalRecordId,
                                        0,
                                        10
                                ),

                                "pharmacy_test_staff"
                        )
                );

        assertEquals(
                HttpStatus.CONFLICT,
                duplicateDispensing.getStatusCode()
        );

        assertEquals(
                90,

                pharmacyService.getMedicine(
                        medicineId,
                        "pharmacy_test_staff"
                ).stockQuantity()
        );

        // TEST 7 - Verify inventory history.

        List<Medicine.StockMovement> history =
                pharmacyService.getHistory(

                        medicineId,

                        "pharmacy_test_staff"
                );

        assertEquals(
                2,
                history.size()
        );

        assertEquals(
                Medicine.MovementType.RESTOCK,
                history.get(0).type()
        );

        assertEquals(
                Medicine.MovementType.DISPENSE,
                history.get(1).type()
        );

        assertEquals(
                90,
                history.get(1).balanceAfter()
        );

        // TEST 8 - Verify unauthorized dispensing.

        ResponseStatusException accessDenied =
                assertThrows(

                        ResponseStatusException.class,

                        () -> pharmacyService.dispenseMedicine(

                                medicineId,

                                new PharmacyService.DispenseRequest(
                                        medicalRecordId,
                                        0,
                                        5
                                ),

                                "pharmacy_test_admin"
                        )
                );

        assertEquals(
                HttpStatus.FORBIDDEN,
                accessDenied.getStatusCode()
        );

        System.out.println(
                "All pharmacy workflow assertions passed."
        );
    }

    private void createUser(
            String username,
            String role
    ) {

        Document user = new Document()
                .append("_id", new ObjectId())
                .append("username", username)
                .append("role", role)
                .append("enabled", true)
                .append(
                        "passwordHash",
                        "TEST_ONLY_NO_LOGIN"
                );

        mongoTemplate.getCollection(
                mongoTemplate.getCollectionName(
                        User.class
                )
        ).insertOne(user);
    }

    private static String generateTestSecret() {

        byte[] key = new byte[32];

        new SecureRandom().nextBytes(key);

        return Base64.getEncoder()
                .encodeToString(key);
    }

    @AfterAll
    void cleanUpTestDatabase() {

        // Only delete the randomly named test database.

        if (DATABASE_NAME.equals(
                mongoTemplate.getDb().getName()
        )) {

            mongoTemplate.getDb().drop();
        }
    }
}