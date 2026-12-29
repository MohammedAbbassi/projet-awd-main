package com.esprit.awd.marketing;

import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.integration.ConfiguredSocialIntegrationClient;
import com.esprit.awd.marketing.integration.SocialMediaIntegrationClient;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class SocialIntegrationBoundaryTest {

    @Test
    void shouldRefuseFakeExternalPublishWhenCredentialsAndSimulationAreDisabled() {
        ConfiguredSocialIntegrationClient client = new ConfiguredSocialIntegrationClient();
        ReflectionTestUtils.setField(client, "localSimulationEnabled", false);
        ReflectionTestUtils.setField(client, "instagramConfigured", false);

        SocialAccount account = new SocialAccount();
        account.setPlatform(SocialPlatform.INSTAGRAM);
        account.setAccountName("Tijara360");

        ScheduledPublication publication = new ScheduledPublication();
        publication.setSocialAccount(account);

        SocialMediaIntegrationClient.DispatchResult result = client.publish(publication);
        assertFalse(result.success());
        assertNull(result.externalPostId());
        assertTrue(result.message().contains("INSTAGRAM"));

        publication.markFailed(result.message());
        assertEquals(PublicationStatus.FAILED, publication.getStatus());
        assertEquals(1, publication.getAttemptCount());
        assertNotNull(publication.getLastAttemptAt());
        assertNotNull(publication.getFailureReason());
    }

    @Test
    void shouldNotFabricateExternalPostIdWhenPlatformFlagIsEnabledWithoutRealClient() {
        ConfiguredSocialIntegrationClient client = new ConfiguredSocialIntegrationClient();
        ReflectionTestUtils.setField(client, "localSimulationEnabled", false);
        ReflectionTestUtils.setField(client, "instagramConfigured", true);

        SocialAccount account = new SocialAccount();
        account.setPlatform(SocialPlatform.INSTAGRAM);
        account.setAccountName("Tijara360");

        ScheduledPublication publication = new ScheduledPublication();
        publication.setSocialAccount(account);

        SocialMediaIntegrationClient.DispatchResult result = client.publish(publication);
        assertFalse(result.success());
        assertFalse(result.simulated());
        assertNull(result.externalPostId());
        assertTrue(result.message().contains("INSTAGRAM"));
    }

    @Test
    void shouldExplicitlyMarkSimulatedResultWhenLocalSimulationEnabled() {
        ConfiguredSocialIntegrationClient client = new ConfiguredSocialIntegrationClient();
        ReflectionTestUtils.setField(client, "localSimulationEnabled", true);
        ReflectionTestUtils.setField(client, "instagramConfigured", false);

        SocialAccount account = new SocialAccount();
        account.setPlatform(SocialPlatform.INSTAGRAM);
        account.setAccountName("Tijara360");

        ScheduledPublication publication = new ScheduledPublication();
        publication.setSocialAccount(account);

        SocialMediaIntegrationClient.DispatchResult result = client.publish(publication);
        assertTrue(result.success());
        assertTrue(result.simulated());
        assertNotNull(result.externalPostId());
        assertTrue(result.externalPostId().startsWith("sim-instagram-"));
    }
}
