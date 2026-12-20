package model;

import java.time.LocalDate;

public class BorrowTransaction {
    private int id;
    private int equipmentId;
    private int borrowerId;
    private int processedBy;
    private LocalDate borrowDate;
    private LocalDate dueDate;
    private String purpose;
    private String status;
    private String equipmentLabel;
    private String borrowerLabel;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getEquipmentId() { return equipmentId; }
    public void setEquipmentId(int equipmentId) { this.equipmentId = equipmentId; }
    public int getBorrowerId() { return borrowerId; }
    public void setBorrowerId(int borrowerId) { this.borrowerId = borrowerId; }
    public int getProcessedBy() { return processedBy; }
    public void setProcessedBy(int processedBy) { this.processedBy = processedBy; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public void setBorrowDate(LocalDate borrowDate) { this.borrowDate = borrowDate; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getEquipmentLabel() { return equipmentLabel; }
    public void setEquipmentLabel(String equipmentLabel) { this.equipmentLabel = equipmentLabel; }
    public String getBorrowerLabel() { return borrowerLabel; }
    public void setBorrowerLabel(String borrowerLabel) { this.borrowerLabel = borrowerLabel; }

    @Override public String toString() {
        return "#" + id + " " + equipmentLabel + " -> " + borrowerLabel + " (due " + dueDate + ")";
    }
}
