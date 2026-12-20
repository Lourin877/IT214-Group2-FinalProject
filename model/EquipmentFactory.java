package model;

public final class EquipmentFactory {
    private EquipmentFactory() { }

    public static Equipment create(String categoryName) {
        String c = categoryName == null ? "" : categoryName.toLowerCase();
        if (c.contains("laptop")) return new Laptop();
        if (c.contains("projector")) return new Projector();
        if (c.contains("lab")) return new LabDevice();
        return new GeneralEquipment();
    }
}
