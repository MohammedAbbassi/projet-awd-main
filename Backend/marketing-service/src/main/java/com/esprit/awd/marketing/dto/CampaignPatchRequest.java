package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.CampaignStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class CampaignPatchRequest {

    @Positive(message = "storeId doit etre strictement positif")
    private Long storeId;

    @Size(max = 200, message = "Le nom ne doit pas depasser 200 caracteres")
    private String name;

    private String channel;

    @Size(max = 1000, message = "L'objectif ne doit pas depasser 1000 caracteres")
    private String objective;

    @Size(max = 1000, message = "L'objectif (goal) ne doit pas depasser 1000 caracteres")
    private String goal;

    @DecimalMin(value = "0.0", inclusive = true, message = "Le budget doit etre positif ou nul")
    private BigDecimal budget;

    private LocalDate startDate;
    private LocalDate endDate;
    private CampaignStatus status;

    public CampaignPatchRequest() {}

    public String resolveObjective() {
        if (objective != null) {
            return objective;
        }
        return goal;
    }

    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public String getGoal() { return goal; }
    public void setGoal(String goal) { this.goal = goal; }
    public BigDecimal getBudget() { return budget; }
    public void setBudget(BigDecimal budget) { this.budget = budget; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
}
