package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class ReturnRecord {
    private int id;
    private int transactionId;
    private LocalDate returnDate;
    private LocalDate dueDate;
    private ReturnCondition condition;
    private String remarks;
    private int receivedBy;
    private String receivedByName;
    private String equipmentLabel;
    private String borrowerLabel;

    public long getDaysLate() {
        if (returnDate == null || dueDate == null) return 0;
        return Math.max(0, ChronoUnit.DAYS.between(dueDate, returnDate));
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getTransactionId() { return transactionId; }
    public void setTransactionId(int transactionId) { this.transactionId = transactionId; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public ReturnCondition getCondition() { return condition; }
    public void setCondition(ReturnCondition condition) { this.condition = condition; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public int getReceivedBy() { return receivedBy; }
    public void setReceivedBy(int receivedBy) { this.receivedBy = receivedBy; }
    public String getReceivedByName() { return receivedByName; }
    public void setReceivedByName(String receivedByName) { this.receivedByName = receivedByName; }
    public String getEquipmentLabel() { return equipmentLabel; }
    public void setEquipmentLabel(String equipmentLabel) { this.equipmentLabel = equipmentLabel; }
    public String getBorrowerLabel() { return borrowerLabel; }
    public void setBorrowerLabel(String borrowerLabel) { this.borrowerLabel = borrowerLabel; }
}
