package io.github.n7onx.asterpass.models;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerDataPremiumTest {
    private static final long DAY = 86_400_000L;
    private final PlayerData data = new PlayerData(UUID.randomUUID());
    private final long now = System.currentTimeMillis();

    @Test
    void lastsForItsDaysAndRenewingAddsToThem() {
        data.grantPremium(30, now);
        assertTrue(data.hasPremium());
        assertFalse(data.isPremiumExpired(now + 30 * DAY - 1));
        assertTrue(data.isPremiumExpired(now + 30 * DAY));
        data.grantPremium(30, now + 10 * DAY);
        assertEquals(now + 60 * DAY, data.premiumUntil);
        data.grantPremium(30, now + 100 * DAY);
        assertEquals(now + 130 * DAY, data.premiumUntil);
    }

    @Test
    void zeroDaysHaveNoEndDateAndThePermissionStandsOnItsOwn() {
        data.grantPremium(0, now);
        assertFalse(data.isPremiumExpired(Long.MAX_VALUE));
        data.removePremium();
        assertFalse(data.hasPremium());
        data.premiumByPermission = true;
        assertTrue(data.hasPremium());
        assertFalse(data.copy().premiumGranted);
    }
}
