# Azzurone's Quests

A server-first Fabric quest system for Minecraft Java 26.3. Quest generation, tracking, persistence and rewards are server-authoritative. The mod includes a custom client-rendered quest journal with a bundled bitmap display font; every player who opens the journal must install the same mod version on their client, and the server must also run it.

## Build requirements

- Minecraft 26.3
- Java 25 JDK
- Gradle 9.6+
- Fabric Loader 0.20.1+
- Fabric API 0.166.0+26.3

Build with `gradle clean build`. The distributable is written to `build/libs/azzurones-quests-1.0.0.jar`. The included GitHub Actions workflow builds with Java 25 and Gradle 9.9.2 on pushes, pull requests and manual dispatch, then uploads the JAR as a workflow artifact.

## Install

1. Back up the world.
2. Install Fabric Loader 0.20.1+ and Fabric API 0.166.0+26.3 on the dedicated server.
3. Put the JAR in the server's `mods` folder.
4. Start the server once to create `config/azzurones-quests.json`.
5. Edit the JSON if desired, then run `/quests admin reload` (permission level 2) or restart.
6. Players run `/quests` to open the vanilla chest-style GUI.

The GUI uses vanilla's generic chest menu, so clients do not need this mod installed. This is a server-side menu, not a custom client-rendered screen.

## Player commands

| Command | Purpose |
|---|---|
| `/quests` or `/quests help` | Open the GUI / show help |
| `/quests available` | List generated offers |
| `/quests active` | List accepted quests |
| `/quests completed` | List completed quests |
| `/quests daily` | View the original daily challenge |
| `/quests daily accept` | Accept the daily challenge |
| `/quests daily reroll` | Reroll an unaccepted daily challenge for five diamonds |
| `/quests info <id>` | Details, progress, deadline and reward |
| `/quests accept <id>` | Accept an offer |
| `/quests reject <id>` | Reject an offer |
| `/quests reroll` | Replace one offer, subject to daily limit and cooldown |
| `/quests abandon <id>` | Abandon an active quest |
| `/quests submit <id>` | Submit a building quest after its minimum time |
| `/quests claim <id>` | Claim an unclaimed completed reward |

Quest IDs are shown as the first eight characters in lists; short IDs are accepted.

## Admin commands (permission level 2)

- `/quests admin generate <player>` — regenerate that online player's offers.
- `/quests admin clear <player>` — clear that online player's quest state.
- `/quests admin complete <player> <id>` — approve a submitted building quest.
- `/quests admin reject <player> <id>` — reject and clear a submitted building quest.
- `/quests admin reward <player> <id>` — claim an already completed quest for an online player.
- `/quests admin config` — show the config path.
- `/quests admin reload` — reload configuration and rebuild the quest pool.

## Random generation and repetition control

The quest pool contains collection, mob-hunting, mining, crafting, travel and building objectives. Difficulty and category weights are configurable. Quantities are randomized, and each player has an individual recent-definition history. The generator avoids definitions already offered or active for that player, then relaxes the history filter only if it runs out of eligible definitions. Unaccepted offers rotate at the configured interval; active and completed quests are retained.

## Original datapack mechanics preserved

- A separate daily slot randomly selects oak-log collection, wheat collection or zombie hunting.
- The daily timer is 1,728,000 online player ticks (24 hours at 20 TPS) and pauses while the player is offline, matching the original datapack.
- Daily targets increase by 1% per successful daily completion, rounded up.
- Daily reroll costs five diamonds and is available before the daily challenge is accepted.
- Original daily reward bundles are retained: oak logs gives 8 emeralds + 8 oak logs; wheat gives 12 bones + 8 bread; zombie kills give 12 redstone + 6 emeralds. Rewards are delivered automatically.
- All five building templates and their minimum times are retained: Starter Hut (30 minutes), Farmhouse (2 hours), Medieval House (6 hours), Mansion (12 hours), Castle/Town Hall (24 hours).
- Building timers only unlock submission. They never prove a structure exists. A moderator must approve or reject the submitted project.
- Original building reward bundles are retained, with configurable XP added.

## No economy integration

There is no Vault dependency, external economy plugin, currency balance, bank, shop or virtual money system. Standard random quests reward XP. Emeralds in the preserved original daily/building reward bundles are ordinary vanilla item stacks, not an economy balance. Regular quest rerolls are free by default (`rerollDiamondCost: 0`); the original daily reroll remains five diamonds and can be configured separately.

## Tracking and persistence

Collection, crafting, mining and player-attributed mob kills use vanilla player statistics. Travel counts normal movement and ignores large position jumps to avoid teleport progress. Player state is stored in `world/data/azzurones_quests/players.json` with atomic temporary-file replacement. It includes offers, active/completed quests, daily quest state, progress baselines, timestamps, reward-claim flags, reroll state and recent-definition history.

Reward claims are marked and saved before item delivery to prevent duplicate rewards after a crash. This is at-most-once delivery: a crash in the narrow interval after the claim is saved but before the reward is given could lose that reward.

## Configuration

`config/azzurones-quests.json` controls offer/active limits, generation interval, reroll limits/cooldown/cost, enabled categories, weighted category and difficulty selection, minimum times, per-building-template minimum times, deadlines, XP rewards, daily reroll cost and anti-repeat history size.

## Known limitations and verification status

- The custom journal currently shows up to seven quest entries at once; additional list pagination/scrolling is not implemented yet. The journal uses a bundled bitmap font for its title, while most body text uses Minecraft's normal UI font.
- Travel may undercount very fast vehicles because large per-tick position changes are ignored.
- GitHub Actions successfully compiled the latest source with Java 25 and produced a Fabric 26.3 JAR. This confirms compilation, not in-game correctness. The custom journal still needs client/server testing on Minecraft 26.3 before use on a live world.

## Testing checklist

Use a disposable test world and at least two player accounts before deploying to a live server:

1. Start a fresh Fabric 26.3 dedicated server with Java 25, Fabric Loader and Fabric API.
2. Confirm the mod creates its config and player-data file without errors.
3. Join with a client that has the same mod JAR installed, run `/quests`, switch tabs and select quests; verify the journal remains open and progress refreshes.
4. Generate offers for both players and confirm that their quest IDs/definitions can differ.
5. Accept, reject, abandon and reroll offers; verify that active quests are not overwritten and reroll limits/cooldowns are enforced.
6. Test collection, crafting, mining, player-attributed kills and travel progress.
7. Accept each daily objective, complete it, verify its exact item bundle, then confirm the next daily target scales by 1%.
8. Test all five building timers, submission, admin approval, reward claiming and admin rejection.
9. Restart the server during active quests and confirm progress baselines, deadlines, daily ticks and claim flags persist.
10. Test invalid IDs, offline admin targets, non-operator admin commands and multiple players using menus simultaneously.

The included CI workflow performs a Java 25 Gradle build. These in-game checks still need to be performed on a real 26.3 Fabric server; they have not been run in this environment.
