package model;

public enum ReturnCondition {
    GOOD, FAIR, DAMAGED, LOST;

    public EquipmentStatus toEquipmentStatus() {
        switch (this) {
            case DAMAGED: return EquipmentStatus.DAMAGED;
            case LOST:    return EquipmentStatus.LOST;
            default:      return EquipmentStatus.AVAILABLE;
        }
    }
}
