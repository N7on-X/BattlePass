# AsterPass

A battle pass plugin for Paper and Spigot: daily quests, seasons with Free and Premium rewards, Battle Coins, a shop and in-game editors.

**[Download](https://github.com/N7on-X/AsterPass/releases/latest)** · [Report a bug](https://github.com/N7on-X/AsterPass/issues)

AsterPass is a fork of [BattlePass](https://github.com/lino9999/BattlePass) by Lino (MIT).

## Features

* **🏆 Seasonal Progression System**
    * Fully customizable tier system (default 54 levels) with optional per-level XP multiplier (`experience.xp-multiplier`) and cap (`experience.max-xp-per-level`).
    * **Dual Reward Tracks**: Free Pass (for everyone) and Premium Pass (VIP/Paid).
    * Automatic season reset options (Monthly or Duration-based).
    * **Season Rotation**: automatically cycle through multiple reward sets stored in the `seasons/` folder, each season with its own Free and Premium rewards.

* **🛠️ In-Game GUI Editor (No YAML needed!)**
    * **Mission Editor**: Create, edit, or delete daily missions directly inside the game.
    * **Rewards Editor**: Drag-and-drop items from your inventory to set rewards for any level.
    * **Season Editing**: Edit the rewards of any season in the rotation, even while another season is active.

* **💾 Database Storage**
    * **SQLite** (Default): Plug and play for single servers.
    * **MySQL**: Store player progress, XP, coins and reward claims in a MySQL database. Live synchronization between servers is not provided.

* **📜 Dynamic Missions**
    * **7 Daily Missions** generated randomly every day (count configurable).
    * **Mission Types**: Mining, Crafting, Fishing, Farming, Killing Mobs, Playtime, Walking Distance, Dealing/Taking Damage, Trading with Villagers, Enchanting, and more.
    * **Additional Targets**: one mission can accept multiple materials, mobs, or professions (e.g. "mine iron" also counts deepslate iron ore).
    * **World Blacklist**: Disable mission progress in selected worlds (`missions.disabled-worlds`).
    * **Configurable actionbar**: Set how long mission progress messages stay visible.

* **💰 Battle Coins & Shop**
    * Players earn **Battle Coins** by ranking in the daily leaderboard.
    * Spend coins in the customizable **Shop GUI** for exclusive items, XP boosts, or commands.
    * Top 10 payouts, delivery interval, and rewards are fully configurable.

* **Custom Items & XP Events**
    * **Premium Voucher**, **Battle Coin Token**, **Experience Elixir** and **XP Event Beacon** items, obtainable via `/apass giveitem` or as rewards.
    * **Server-wide XP events** (`/apass event 2x 1h`) with a live bossbar countdown for all players.

* **Daily Rewards**
    * Players claim a free XP bonus once per day from the Battle Pass menu.

* **Fully Translatable**
    * Every message, menu text, and GUI line is configurable in `messages.yml`, including the season display.

* **Developer API**
    * `BattlePassXPGainEvent`: listen to, modify, or cancel Battle Pass XP gains to integrate your own multipliers or systems.

* **GUI Customization**
    * Change every menu material in `config.yml`, with support for **custom model data** for resource packs.

* **🔌 Powerful Integrations**
    * **PlaceholderAPI**: Full support for scoreboards, tabs, and chat.
    * **MythicMobs**: Create missions to kill specific custom bosses or mobs.

---

## 📥 Installation

Runs on Paper and Spigot 1.21.11 and newer. Minecraft 26.1 and newer need Java 25. Folia is not supported.

1. Download the jar from the [latest release](https://github.com/N7on-X/AsterPass/releases/latest) and put it in `plugins/`.
2. (Optional) Install **PlaceholderAPI** and **MythicMobs**.
3. Restart the server, then open the menu with `/apass`.

### Updates

Every change merged into `master` is published as a release. Servers check for a new one at startup and every 30 minutes, download it, and install it at their next restart. Your settings are kept. To update by hand instead, set `auto-update.enabled: false` in `config.yml`.

### Coming from BattlePass

1. Stop the server and back up `plugins/BattlePass/` (and the MySQL database, if you use one).
2. Remove the BattlePass jar and add the AsterPass jar.
3. Rename the folder `plugins/BattlePass` to `plugins/AsterPass`, then start the server.
4. Player progress, rewards and items already handed out carry over. To see `/apass` in the help messages, delete `messages.yml` before starting (skip this if you edited it).

Permissions are now `asterpass.use` and `asterpass.admin`, and placeholders start with `%asterpass_`.

Golden apple and block missions accept names entered through the editor more reliably. Use `BREAK_BLOCK` for breaking blocks and `PLACE_BLOCK` for placement; `MINE_BLOCK` remains limited to ores. New blocks are available only on server versions that include them.

When reporting a problem, include the Minecraft version, Paper/Spigot build, AsterPass version, relevant mission settings and any error log. Remove passwords and other private information before sharing configuration.

### Build from source

Use Java 21 and Maven, then run `mvn clean package`. The build runs the regression tests and produces the jar in `target/`. The release version is defined in `pom.xml`; Maven also writes it into the packaged `plugin.yml`.

Existing databases are migrated automatically at startup. If MySQL reports an `ALTER` permission error, grant the plugin's database account permission to update its tables before restarting.

---

## 🎮 Commands & Permissions

`/asterpass`, `/battlepass`, `/bp` and `/pass` work too, unless another plugin uses them.

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/apass` | `asterpass.use` | Opens the main Battle Pass menu. |
| `/apass help` | `asterpass.use` | Shows the help menu. |
| `/apass giveitem <type> <player> <amount>` | `asterpass.admin` | Give special items (premium, coins, levelboost, xpevent). |
| `/apass addpremium <player>` | `asterpass.admin` | Force unlock Premium Pass for a player. |
| `/apass removepremium <player>` | `asterpass.admin` | Remove the Premium Pass from a player. |
| `/apass addxp <player> <amount>` | `asterpass.admin` | Give XP to a player. |
| `/apass removexp <player> <amount>` | `asterpass.admin` | Remove XP from a player. |
| `/apass addcoins <player> <amount>` | `asterpass.admin` | Give Battle Coins to a player. |
| `/apass removecoins <player> <amount>` | `asterpass.admin` | Remove Battle Coins from a player. |
| `/apass reset season` | `asterpass.admin` | Force reset the entire season progress. |
| `/apass reset missions` | `asterpass.admin` | Force generate new daily missions. |
| `/apass resetplayer <name>` | `asterpass.admin` | Reset battle pass progress for a player. |
| `/apass excludefromtop <player>` | `asterpass.admin` | Hide a player from the leaderboard. |
| `/apass includetop <player>` | `asterpass.admin` | Show a player in the leaderboard again. |
| `/apass event <multiplier> <duration>` | `asterpass.admin` | Start a server-wide XP event (e.g. `/apass event 2x 1h`). |
| `/apass stopevent` | `asterpass.admin` | Stop the active XP event. |
| `/apass edit rewards season <number>` | `asterpass.admin` | Edit the rewards of a specific season (season rotation). |
| `/apass reload` | `asterpass.admin` | Reloads all configuration files. |

---

## 🧩 Placeholders (PAPI)

Add these to your scoreboard or tablist!

* `%asterpass_level%` - Player's current tier.
* `%asterpass_xp_progress%` - Formatted XP (e.g., 50/200).
* `%asterpass_premium_status%` - Returns "Active" or "Inactive".
* `%asterpass_season_time%` - Time remaining in the current season.
* `%asterpass_coins%` - Current Battle Coins balance.
* `%asterpass_daily_reward_available%` - Check if daily reward is ready ("Yes"/"No").
* `%asterpass_current_season%` - Current season number (season rotation).
* `%asterpass_xp_event_multiplier%` - Active XP event multiplier (e.g., "2x").

See [Placeholders.md](Placeholders.md) for the full list.

---

## License

[MIT](LICENSE). Original work by Lino (lino9999).
