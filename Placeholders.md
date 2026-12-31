# AsterPass PlaceholderAPI Placeholders

## Installation
Make sure you have PlaceholderAPI installed on your server. The AsterPass plugin will automatically detect and register placeholders when PlaceholderAPI is present.

## Available Placeholders

### Player Statistics
- `%asterpass_level%` - Current battle pass level
- `%asterpass_xp%` - Current XP amount
- `%asterpass_xp_needed%` - XP needed for next level
- `%asterpass_xp_progress%` - Shows XP progress (current/needed)
- `%asterpass_xp_percentage%` - XP progress as percentage
- `%asterpass_total_levels%` - Total levels earned all-time

### Premium Status
- `%asterpass_premium%` - Shows "Yes" or "No"
- `%asterpass_premium_time%` - Time left on Premium
- `%asterpass_premium_status%` - Shows "Active" or "Inactive"

### Currency
- `%asterpass_coins%` - Current battle coins
- `%asterpass_battlecoins%` - Same as above

### Rewards
- `%asterpass_available_rewards%` - Number of unclaimed rewards available

### Time Remaining
- `%asterpass_season_time%` - Time until season ends
- `%asterpass_season_remaining%` - Same as above
- `%asterpass_missions_time%` - Time until missions reset
- `%asterpass_missions_reset%` - Same as above
- `%asterpass_daily_reward_time%` - Time until daily reward available
- `%asterpass_daily_reward_available%` - Shows "Yes" or "No"
- `%asterpass_coins_distribution_time%` - Time until next coins distribution

### Leaderboard
- `%asterpass_rank%` - Player's rank on leaderboard
- `%asterpass_leaderboard_rank%` - Same as above

### Seasons
- `%asterpass_current_season%` - Current season number (season rotation)
- `%asterpass_total_seasons%` - Total number of seasons in the rotation

### XP Events
- `%asterpass_xp_event_active%` - Shows "Yes" or "No"
- `%asterpass_xp_event_multiplier%` - Current XP event multiplier (e.g., "2x")
- `%asterpass_xp_event_time%` - Time remaining for the active XP event
- `%asterpass_xp_event_remaining%` - Same as above

### Missions
- `%asterpass_completed_missions%` - Number of completed daily missions
- `%asterpass_total_missions%` - Total number of daily missions
- `%asterpass_missions_progress%` - Shows mission progress (completed/total)
- `%asterpass_weekly_progress%` - Finished quests of all open weeks (completed/total)
- `%asterpass_week%` - Number of the newest open week
- `%asterpass_total_weeks%` - Number of weeks in weekly.yml

### Individual Mission Placeholders
For each mission slot (1-7):
- `%asterpass_mission_progress_X%` - Progress of mission X (e.g., "5/10")
- `%asterpass_mission_name_X%` - Name of mission X
- `%asterpass_mission_status_X%` - Status of mission X ("Completed" or "In Progress")

Replace X with the mission number (1-7)

### Top Players
For top 10 players on leaderboard:
- `%asterpass_top_X_name%` - Name of player at position X
- `%asterpass_top_X_level%` - Level of player at position X
- `%asterpass_top_X_xp%` - XP of player at position X
- `%asterpass_top_X_coins%` - Coins of player at position X
- `%asterpass_top_X_totallevels%` - Total levels of player at position X

Replace X with the position (1-10)

## Examples

### Scoreboard Example
```
&6Battle Pass
&7Level: &e%asterpass_level%
&7XP: &e%asterpass_xp_progress%
&7Premium: &e%asterpass_premium_status%
&7Coins: &e%asterpass_coins%
```

### Hologram Example
```
&6&lTOP PLAYERS
&e#1 &f%asterpass_top_1_name% &7- Lvl &e%asterpass_top_1_level%
&e#2 &f%asterpass_top_2_name% &7- Lvl &e%asterpass_top_2_level%
&e#3 &f%asterpass_top_3_name% &7- Lvl &e%asterpass_top_3_level%
```

### Tab List Example
```
&7[&eLvl %asterpass_level%&7] &f%player_name%
```

## Notes

- Personal placeholders return `Loading...` while player data is being loaded. Global season/mission/event timers, season counts, total missions, mission names and top players also work without a viewing player.
- Rank and top-player placeholders share a cached leaderboard refreshed on demand every five seconds. They never wait for SQL in the request. Before the first result they return `Loading...`; during a refresh or database error they retain the last successful result.
- `%asterpass_coins_distribution_time%` returns `Unknown` until the coin delivery system has started.
- `%asterpass_rank%` returns `Unranked` when the player is not in the leaderboard (or is excluded from it).
- `%asterpass_top_X_name%` returns `Empty` when that leaderboard position has no player.
- A ranked player whose profile has no known name is displayed as `Unknown`.
- The mission placeholders (`mission_progress_X`, `mission_name_X`, `mission_status_X`) depend on the `daily-missions-count` setting in missions.yml (default 7).
