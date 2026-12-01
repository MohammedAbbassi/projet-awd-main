package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.CampaignStatus;
import jakarta.validation.constraints.NotNull;

public class CampaignStatusUpdateRequest {

    @NotNull(message = "Le statut de la campagne est obligatoire")
    private CampaignStatus status;

    public CampaignStatusUpdateRequest() {}

    public CampaignStatusUpdateRequest(CampaignStatus status) {
        this.status = status;
    }

    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
}
