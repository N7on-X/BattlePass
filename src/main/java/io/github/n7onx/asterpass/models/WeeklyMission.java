package io.github.n7onx.asterpass.models;

import java.util.List;
import java.util.Map;

/** A quest of one season week. Its progress is kept until the season ends, under its own name in weekly.yml. */
public final class WeeklyMission extends Mission {
    public final int week;
    private final String key;

    public WeeklyMission(int week, String id, String name, String type, String target, List<String> additionalTargets,
                         int required, int xpReward) {
        super(name, type, target, additionalTargets, required, xpReward);
        this.week = week;
        this.key = "week-" + week + "." + id;
    }

    @Override
    public String progressKey() {
        return key;
    }

    @Override
    public Map<String, Integer> progressMap(PlayerData data) {
        return data.weeklyProgress;
    }
}
