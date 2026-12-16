package net.omaima.creditservice.enums;

public enum CreditRequestStatus {
    PENDING("En attente"),
    ACCEPTED("Acceptée"),
    REFUSED("Refusée");

    private final String label;

    CreditRequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
