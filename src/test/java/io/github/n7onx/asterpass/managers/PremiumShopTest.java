package io.github.n7onx.asterpass.managers;

import io.github.n7onx.asterpass.AsterPass;
import io.github.n7onx.asterpass.models.PlayerData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.*;

class PremiumShopTest {
    private final Money money = mock(Money.class);
    private final Player player = mock(Player.class);
    private final PlayerDataManager players = mock(PlayerDataManager.class);
    private final MissionManager missions = mock(MissionManager.class);
    private final PlayerData data = new PlayerData(UUID.randomUUID());
    private PremiumShop shop;

    @BeforeEach
    void setUp() {
        AsterPass plugin = mock(AsterPass.class);
        YamlConfiguration config = new YamlConfiguration();
        config.set("premium.buy-with-money.price", 100);
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(plugin.getMessageManager()).thenReturn(mock(MessageManager.class));
        when(plugin.getPlayerDataManager()).thenReturn(players);
        when(plugin.getMissionManager()).thenReturn(missions);
        when(plugin.getPremiumAccess()).thenReturn(new PremiumAccess(plugin));
        when(player.getUniqueId()).thenReturn(data.uuid);
        when(players.getPlayerData(data.uuid)).thenReturn(data);
        when(money.isAvailable()).thenReturn(true);
        when(money.withdraw(any(), anyDouble())).thenReturn(true);
        shop = new PremiumShop(plugin, money);
    }

    @Test
    void chargesOnceAndSaves() {
        assertTrue(shop.buy(player, 100));
        assertTrue(data.hasPremium());
        assertFalse(shop.buy(player, 100));
        verify(money, times(1)).withdraw(player, 100);
        verify(players).savePlayer(data.uuid);
        long days = Math.round((data.premiumUntil - System.currentTimeMillis()) / 86_400_000.0);
        assertEquals(30, days);
    }

    @Test
    void takesNothingWhenThePriceChangedOrTheSeasonIsResetting() {
        assertFalse(shop.buy(player, 50));
        when(missions.isProgressPaused()).thenReturn(true);
        assertFalse(shop.buy(player, 100));
        verify(money, never()).withdraw(any(), anyDouble());
        assertFalse(data.hasPremium());
    }

    @Test
    void givesNothingWithoutEnoughMoney() {
        when(money.withdraw(any(), anyDouble())).thenReturn(false);
        assertFalse(shop.buy(player, 100));
        assertFalse(data.hasPremium());
        verify(players, never()).markForSave(any());
    }
}
