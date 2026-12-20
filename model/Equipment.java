package model;

public abstract class Equipment {
    private int id;
    private String assetTag;
    private String name;
    private int categoryId;
    private String categoryName;
    private String brand;
    private String conditionNote;
    private EquipmentStatus status = EquipmentStatus.AVAILABLE;

    public abstract int getMaxLoanDays();

    public String describe() { return assetTag + " - " + name + " (" + getMaxLoanDays() + "-day loan)"; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getConditionNote() { return conditionNote; }
    public void setConditionNote(String conditionNote) { this.conditionNote = conditionNote; }
    public EquipmentStatus getStatus() { return status; }
    public void setStatus(EquipmentStatus status) { this.status = status; }

    @Override public String toString() { return assetTag + " - " + name; }
}
