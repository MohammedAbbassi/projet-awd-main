package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.SocialPlatform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class SocialAccountRequest {

    @Positive(message = "storeId doit etre strictement positif")
    private Long storeId;

    @NotNull(message = "La plateforme sociale est obligatoire")
    private SocialPlatform platform;

    @NotBlank(message = "Le nom du compte est obligatoire")
    @Size(max = 120, message = "Le nom du compte ne doit pas depasser 120 caracteres")
    private String accountName;

    @Size(max = 120, message = "Le handle ne doit pas depasser 120 caracteres")
    private String accountHandle;

    public SocialAccountRequest() {}

    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public SocialPlatform getPlatform() { return platform; }
    public void setPlatform(SocialPlatform platform) { this.platform = platform; }
    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }
    public String getAccountHandle() { return accountHandle; }
    public void setAccountHandle(String accountHandle) { this.accountHandle = accountHandle; }
}
