package com.hms.hospital_management_system.pharmacy;

import com.hms.hospital_management_system.common.BaseDocument;

import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Document(collection = "medicines")
public class Medicine extends BaseDocument {

    public enum MovementType {
        RESTOCK,
        DISPENSE
    }

    private String code;
    private String name;
    private String nameKey;

    private int unitPriceLkr;
    private int stockQuantity;

    private List<StockMovement> movements =
            new ArrayList<>();

    @Version
    private Long version;

    protected Medicine() {
    }

    public Medicine(
            String code,
            String name,
            String nameKey,
            int unitPriceLkr
    ) {

        this.code = code;
        this.name = name;
        this.nameKey = nameKey;
        this.unitPriceLkr = unitPriceLkr;
        this.stockQuantity = 0;
    }

    // ==========================================
    // STOCK REPLENISHMENT
    // ==========================================

    public void restock(
            int quantity,
            String username
    ) {

        stockQuantity = Math.addExact(
                stockQuantity,
                quantity
        );

        movements.add(
                new StockMovement(
                        MovementType.RESTOCK,
                        quantity,
                        stockQuantity,
                        username,
                        Instant.now(),
                        null,
                        null,
                        null,
                        null
                )
        );
    }

    // ==========================================
    // MEDICINE DISPENSING
    // ==========================================

    public void dispense(
            int quantity,
            String medicalRecordId,
            int prescriptionIndex,
            String patientId,
            String username
    ) {

        stockQuantity -= quantity;

        movements.add(
                new StockMovement(
                        MovementType.DISPENSE,
                        quantity,
                        stockQuantity,
                        username,
                        Instant.now(),
                        medicalRecordId,
                        prescriptionIndex,
                        patientId,
                        unitPriceLkr
                )
        );
    }

    // ==========================================
    // DUPLICATE DISPENSING CHECK
    // ==========================================

    public boolean hasDispensed(
            String medicalRecordId,
            int prescriptionIndex
    ) {

        return movements.stream().anyMatch(movement ->

                movement.type() == MovementType.DISPENSE

                        && Objects.equals(
                        movement.medicalRecordId(),
                        medicalRecordId
                )

                        && Objects.equals(
                        movement.prescriptionIndex(),
                        prescriptionIndex
                )
        );
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getNameKey() {
        return nameKey;
    }

    public int getUnitPriceLkr() {
        return unitPriceLkr;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public List<StockMovement> getMovements() {
        return List.copyOf(movements);
    }

    // ==========================================
    // STOCK TRANSACTION MODEL
    // ==========================================

    public record StockMovement(

            MovementType type,

            int quantity,

            int balanceAfter,

            String performedBy,

            Instant performedAt,

            String medicalRecordId,

            Integer prescriptionIndex,

            String patientId,

            Integer unitPriceLkr

    ) {
    }
}