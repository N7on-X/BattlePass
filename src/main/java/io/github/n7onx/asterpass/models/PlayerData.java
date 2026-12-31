package io.github.n7onx.asterpass.models;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerData {
    public final UUID uuid;
    public int xp = 0;
    public int level = 1;
    public int lastNotification = 0;
    public int totalLevels = 0;
    /** Whether Premium was bought or given. Read it through {@link #hasPremium()}, which knows when it ends. */
    public boolean premiumGranted = false;
    /** When granted Premium ends, in epoch milliseconds, or 0 when it ends with the season. */
    public long premiumUntil = 0;
    /** Set while the player is online with the Premium permission; not saved. */
    public volatile boolean premiumByPermission = false;
    public long lastDailyReward = 0;
    public int battleCoins = 0;
    public boolean excludeFromTop = false;
    public final Map<String, Integer> missionProgress = new ConcurrentHashMap<>();
    /** Weekly quest progress, kept until the season ends. */
    public final Map<String, Integer> weeklyProgress = new ConcurrentHashMap<>();
    public final Set<Integer> claimedFreeRewards = ConcurrentHashMap.newKeySet();
    public final Set<Integer> claimedPremiumRewards = ConcurrentHashMap.newKeySet();
    private long progressRevision;

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    /** Runtime reset/session boundary for synchronous XP hooks; deliberately not persisted or copied. */
    public long getProgressRevision() { return progressRevision; }

    public void invalidateProgress() { progressRevision++; }

    public boolean hasPremium() {
        return premiumByPermission || premiumGranted && !isPremiumExpired(System.currentTimeMillis());
    }

    public boolean isPremiumExpired(long now) {
        return premiumGranted && premiumUntil > 0 && now >= premiumUntil;
    }

    /** Adds the days to Premium that is still running. 0 days last until the season ends. */
    public void grantPremium(int days, long now) {
        long start = premiumGranted && premiumUntil > now ? premiumUntil : now;
        premiumUntil = days <= 0 ? 0 : start + days * 86_400_000L;
        premiumGranted = true;
    }

    public void removePremium() {
        premiumGranted = false;
        premiumUntil = 0;
    }

    /** Credits only the amount representable by the persisted integer balance. */
    public int addBattleCoins(int amount) {
        int current = Math.max(0, battleCoins);
        int credited = Math.min(Math.max(0, amount), Integer.MAX_VALUE - current);
        battleCoins = current + credited;
        return credited;
    }

    public PlayerData copy() {
        PlayerData snapshot = new PlayerData(this.uuid);
        snapshot.xp = this.xp;
        snapshot.level = this.level;
        snapshot.lastNotification = this.lastNotification;
        snapshot.totalLevels = this.totalLevels;
        snapshot.premiumGranted = this.premiumGranted;
        snapshot.premiumUntil = this.premiumUntil;
        snapshot.lastDailyReward = this.lastDailyReward;
        snapshot.battleCoins = this.battleCoins;
        snapshot.excludeFromTop = this.excludeFromTop;

        snapshot.missionProgress.putAll(this.missionProgress);
        snapshot.weeklyProgress.putAll(this.weeklyProgress);
        snapshot.claimedFreeRewards.addAll(this.claimedFreeRewards);
        snapshot.claimedPremiumRewards.addAll(this.claimedPremiumRewards);

        return snapshot;
    }
}
