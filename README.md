# AsterPass

A battle pass plugin for Paper: daily and weekly quests, 28-day seasons with 50 Free and Premium tiers, Battle Coins, a shop and in-game editors. It comes with a ready-made setup for survival and lifesteal servers.

**[Download](https://github.com/N7on-X/AsterPass/releases/latest)** · [Report a bug](https://github.com/N7on-X/AsterPass/issues)

AsterPass is a fork of [BattlePass](https://github.com/lino9999/BattlePass) by Lino (MIT).

## Features

* **🏆 Seasonal Progression System**
    * 50 ready-made tiers, as many as you like (`experience.max-level`), with optional per-level XP multiplier (`experience.xp-multiplier`) and cap (`experience.max-xp-per-level`).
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
    * **5 random daily quests**, picked anew every day (count configurable).
    * **4 weeks of quests** (`weekly.yml`): a new week opens every 7 days, and old weeks stay open until the season ends. Each week has 7 quests for everyone and 4 for Premium players (`premium: true`).
    * Killing the same player again counts only after 10 minutes, so quests cannot be farmed on a second account (`missions.same-player-kill-cooldown`).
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
    * Every chat message is configurable in `messages.yml`, every menu text in `menus.yml`.

* **Developer API**
    * `BattlePassXPGainEvent`: listen to, modify, or cancel Battle Pass XP gains to integrate your own multipliers or systems.

* **GUI Customization**
    * Change slots, icons, texts and colours of every menu in `menus.yml`, add your own buttons, and use **custom model data** for resource packs.

* **🔌 Powerful Integrations**
    * **PlaceholderAPI**: Full support for scoreboards, tabs, and chat.
    * **Vault**: sell Premium for in-game money and pay money rewards.
    * **MythicMobs**: Create missions to kill specific custom bosses or mobs.

---

## 📥 Installation

Runs on Paper and Spigot 1.21.11 and newer. Minecraft 26.1 and newer need Java 25. Folia is not supported.

1. Download the jar from the [latest release](https://github.com/N7on-X/AsterPass/releases/latest) and put it in `plugins/`.
2. (Optional) Install **Vault** with an economy plugin, **PlaceholderAPI** and **MythicMobs**.
3. Restart the server, then open the menu with `/apass`.
4. Set up crate keys and tags as described below.

### Crate keys, tags and money

The ready-made rewards say `@key rare 2` or `@tag legend`. Tell AsterPass once, in `config.yml`, which command your crate and tag plugins use:

```yaml
reward-shortcuts:
  key:
    command: "crate key give <player> <1> <2>"   # <1> = crate name, <2> = amount
  tag:
    command: "lp user <player> permission set deluxetags.tag.<1> true"
```

The crates are called `common`, `rare` and `legendary`; the tags `survivor`, `grinder`, `warlord`, `legend` and `champion`. Until a command is set, tiers that use it cannot be claimed. They stay claimable, and the log says what is missing at every start. Money rewards need Vault.

### Selling Premium

* **In-game money**: players buy it in the Premium menu. Set the price under `premium.buy-with-money` in `config.yml`, or switch it off there.
* **Store**: let your store run `apass addpremium <player>` in the console. It works while the player is offline, as long as they have joined before. Put your store's address in `premium.store-link` to show a button for it.

* **LuckPerms**: give a rank `asterpass.premium` and its players have Premium for as long as they have the permission: `/lp group vip permission set asterpass.premium true`. A group with the permission `*` has it too.

Premium lasts 30 days from the moment a player gets it, also into the next season. Change this under `premium.duration-days` in `config.yml`; `0` ends it with the season.

### Updates

Every change merged into `master` is published as a release. Servers check for a new one at startup and every 30 minutes, download it, and install it at their next restart. Your settings are kept. To update by hand instead, set `auto-update.enabled: false` in `config.yml`.

### Coming from BattlePass

1. Stop the server and back up `plugins/BattlePass/` (and the MySQL database, if you use one).
2. Remove the BattlePass jar and add the AsterPass jar.
3. Rename the folder `plugins/BattlePass` to `plugins/AsterPass`, then start the server.
4. Player progress, rewards and items already handed out carry over. To see `/apass` in the help messages, delete `messages.yml` before starting (skip this if you edited it).
5. Your old settings stay as they are, and the weekly quests start switched off, because they are balanced for the new config. For the ready-made setup, move `config.yml`, `missions.yml`, `BattlePassFREE.yml`, `BattlePassPREMIUM.yml`, `shop.yml`, `messages.yml` and `weekly.yml` out of the folder before starting. If you use MySQL, copy your `database` section into the new `config.yml`. Menu settings from the old `config.yml` and `messages.yml` are now in `menus.yml`.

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
| `/apass rewards`, `quests`, `shop`, `top`, `premium` | `asterpass.use` | Opens one of the menus. |
| `/apass help` | `asterpass.use` | Shows the help menu. |
| `/apass giveitem <type> <player> <amount>` | `asterpass.admin` | Give special items (premium, coins, levelboost, xpevent). |
| `/apass addpremium <player>` | `asterpass.admin` | Give a player Premium, also while they are offline. |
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
* `%asterpass_premium_time%` - Time left on Premium.
* `%asterpass_season_time%` - Time remaining in the current season.
* `%asterpass_coins%` - Current Battle Coins balance.
* `%asterpass_daily_reward_available%` - Check if daily reward is ready ("Yes"/"No").
* `%asterpass_week%` - Number of the newest open quest week.
* `%asterpass_weekly_progress%` - Finished weekly quests (e.g., 5/14).
* `%asterpass_current_season%` - Current season number (season rotation).
* `%asterpass_xp_event_multiplier%` - Active XP event multiplier (e.g., "2x").

See [Placeholders.md](Placeholders.md) for the full list.

---

## License

[MIT](LICENSE). Original work by Lino (lino9999).
