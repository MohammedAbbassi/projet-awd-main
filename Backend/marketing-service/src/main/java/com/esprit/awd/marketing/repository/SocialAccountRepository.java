package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.SocialAccount;
import com.esprit.awd.marketing.entity.SocialPlatform;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SocialAccountRepository extends JpaRepository<SocialAccount, Long> {

    List<SocialAccount> findByOwnerEmailIgnoreCase(String ownerEmail);

    List<SocialAccount> findByOwnerEmailIgnoreCaseAndPlatform(String ownerEmail, SocialPlatform platform);

    List<SocialAccount> findByOwnerEmailIgnoreCaseAndConnected(String ownerEmail, Boolean connected);

    Optional<SocialAccount> findFirstByOwnerEmailIgnoreCaseAndPlatformAndConnectedTrue(String ownerEmail, SocialPlatform platform);

    boolean existsByOwnerEmailIgnoreCaseAndPlatformAndAccountNameIgnoreCase(String ownerEmail, SocialPlatform platform, String accountName);
}
