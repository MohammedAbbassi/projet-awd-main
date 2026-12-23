package com.esprit.awd.marketing.service;

import com.esprit.awd.marketing.dto.SocialAccountRequest;
import com.esprit.awd.marketing.dto.SocialAccountResponse;
import com.esprit.awd.marketing.entity.SocialAccount;
import com.esprit.awd.marketing.entity.SocialPlatform;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.integration.StoreServiceClient;
import com.esprit.awd.marketing.mapper.MarketingMapper;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.repository.SocialAccountRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SocialAccountService {

    private final SocialAccountRepository socialAccountRepository;
    private final ScheduledPublicationRepository publicationRepository;
    private final SecurityUtils securityUtils;
    private final MarketingMapper mapper;
    private final StoreServiceClient storeServiceClient;

    public SocialAccountService(SocialAccountRepository socialAccountRepository,
                                ScheduledPublicationRepository publicationRepository,
                                SecurityUtils securityUtils,
                                MarketingMapper mapper,
                                StoreServiceClient storeServiceClient) {
        this.socialAccountRepository = socialAccountRepository;
        this.publicationRepository = publicationRepository;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
        this.storeServiceClient = storeServiceClient;
    }

    @Transactional
    public SocialAccountResponse connectAccount(SocialAccountRequest request) {
        storeServiceClient.validateStoreExistsIfEnabled(request.getStoreId());
        String ownerEmail = securityUtils.getCurrentUserEmail();
        String trimmedName = request.getAccountName().trim();

        if (socialAccountRepository.existsByOwnerEmailIgnoreCaseAndPlatformAndAccountNameIgnoreCase(
                ownerEmail, request.getPlatform(), trimmedName)) {
            throw new BusinessConflictException("Ce compte social est deja enregistre pour cette plateforme");
        }

        SocialAccount account = new SocialAccount();
        account.setStoreId(request.getStoreId());
        account.setOwnerEmail(ownerEmail);
        account.setPlatform(request.getPlatform());
        account.setAccountName(trimmedName);
        account.setAccountHandle(request.getAccountHandle() != null ? request.getAccountHandle().trim() : null);
        account.connectAccount();

        return mapper.toSocialAccountResponse(socialAccountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public List<SocialAccountResponse> getMySocialAccounts(SocialPlatform platform, Boolean connected) {
        List<SocialAccount> accounts;
        if (securityUtils.isAdmin()) {
            accounts = socialAccountRepository.findAll();
        } else if (platform != null) {
            accounts = socialAccountRepository.findByOwnerEmailIgnoreCaseAndPlatform(
                    securityUtils.getCurrentUserEmail(), platform);
        } else if (connected != null) {
            accounts = socialAccountRepository.findByOwnerEmailIgnoreCaseAndConnected(
                    securityUtils.getCurrentUserEmail(), connected);
        } else {
            accounts = socialAccountRepository.findByOwnerEmailIgnoreCase(securityUtils.getCurrentUserEmail());
        }

        return accounts.stream()
                .filter(a -> platform == null || a.getPlatform() == platform)
                .filter(a -> connected == null || connected.equals(a.getConnected()))
                .map(mapper::toSocialAccountResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SocialAccountResponse getSocialAccountById(Long id) {
        return mapper.toSocialAccountResponse(getOwnedSocialAccountEntity(id));
    }

    @Transactional
    public SocialAccountResponse updateAccount(Long id, SocialAccountRequest request) {
        storeServiceClient.validateStoreExistsIfEnabled(request.getStoreId());
        SocialAccount account = getOwnedSocialAccountEntity(id);
        String nextName = request.getAccountName().trim();

        boolean identityChanged = account.getPlatform() != request.getPlatform()
                || !account.getAccountName().equalsIgnoreCase(nextName);
        if (identityChanged && socialAccountRepository.existsByOwnerEmailIgnoreCaseAndPlatformAndAccountNameIgnoreCase(
                account.getOwnerEmail(), request.getPlatform(), nextName)) {
            throw new BusinessConflictException("Un compte social avec ce nom existe deja sur cette plateforme");
        }

        if (request.getStoreId() != null) {
            account.setStoreId(request.getStoreId());
        }
        account.setPlatform(request.getPlatform());
        account.setAccountName(nextName);
        account.setAccountHandle(request.getAccountHandle() != null ? request.getAccountHandle().trim() : null);

        return mapper.toSocialAccountResponse(socialAccountRepository.save(account));
    }

    @Transactional
    public SocialAccountResponse reconnectAccount(Long id) {
        SocialAccount account = getOwnedSocialAccountEntity(id);
        account.connectAccount();
        return mapper.toSocialAccountResponse(socialAccountRepository.save(account));
    }

    @Transactional
    public SocialAccountResponse disconnectAccount(Long id) {
        SocialAccount account = getOwnedSocialAccountEntity(id);
        account.disconnectAccount();
        return mapper.toSocialAccountResponse(socialAccountRepository.save(account));
    }

    @Transactional
    public void deleteSocialAccount(Long id) {
        SocialAccount account = getOwnedSocialAccountEntity(id);
        if (publicationRepository.countBySocialAccountId(id) > 0) {
            throw new BusinessConflictException(
                    "Impossible de supprimer un compte social associe a des publications. Veuillez le deconnecter."
            );
        }
        socialAccountRepository.delete(account);
    }

    public SocialAccount getOwnedSocialAccountEntity(Long id) {
        SocialAccount account = socialAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compte social introuvable : id=" + id));
        securityUtils.assertOwnership(account.getOwnerEmail());
        return account;
    }

    @Transactional
    public SocialAccount findOrAutoConnectForPlatform(String ownerEmail, SocialPlatform platform, String preferredAccountName) {
        return socialAccountRepository.findFirstByOwnerEmailIgnoreCaseAndPlatformAndConnectedTrue(ownerEmail, platform)
                .orElseGet(() -> {
                    SocialAccount account = new SocialAccount();
                    account.setOwnerEmail(ownerEmail);
                    account.setPlatform(platform);
                    account.setAccountName(preferredAccountName != null && !preferredAccountName.isBlank()
                            ? preferredAccountName.trim()
                            : platform.name().toLowerCase() + "-default");
                    account.connectAccount();
                    return socialAccountRepository.save(account);
                });
    }
}
