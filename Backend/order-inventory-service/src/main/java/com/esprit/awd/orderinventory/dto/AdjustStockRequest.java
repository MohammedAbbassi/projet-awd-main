package com.esprit.awd.orderinventory.dto;

import jakarta.validation.constraints.NotNull;

public class AdjustStockRequest {

    @NotNull(message = "Le delta de quantite est obligatoire")
    private Integer delta;

    private String reason;
    private String referenceId;

    public Integer getDelta() {
        return delta;
    }

    public void setDelta(Integer delta) {
        this.delta = delta;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }
}
