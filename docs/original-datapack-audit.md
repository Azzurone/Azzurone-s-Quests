# Original datapack audit

Source: `Azzurone's Quests.zip` (29 ZIP entries, 16,400 uncompressed bytes). Pack metadata declares data-pack format 121 and pack description `BrightForge Quests - timed building jobs prototype`.

## Files inspected

The archive contains `pack.mcmeta`, `README.md`, two Minecraft function tags (`load.json`, `tick.json`) and 21 `.mcfunction` files under `data/brightforge_quests/function/`.

Functions: `load`, `tick`, `menu`, `accept_daily`, `start_daily`, `check_daily`, `complete_daily`, `daily_refresh`, `reroll`, `accept_easy`, `accept_normal`, `accept_hard`, `accept_expert`, `accept_legendary`, `timer_finished`, `submit`, `approve_build`, `reject_build`, `reset_job`.

## Existing behaviour

- A clickable chat menu exposes one daily challenge and five building tiers.
- Daily challenge selection is random among oak-log pickup, wheat pickup and zombie-kill objectives.
- Daily base targets are 32 oak logs, 24 wheat or 8 zombies. A player's target increases by 1% per completed daily challenge, rounded upward.
- Daily rewards are immediate: oak logs gives 8 emeralds + 8 oak logs; wheat gives 12 bones + 8 bread; zombies give 12 redstone + 6 emeralds.
- Daily refresh is scheduled after 1,728,000 player ticks (24 hours at 20 TPS); because the tick function iterates online players, this timer pauses while a player is offline.
- Daily reroll costs 5 diamonds. The datapack does not impose a daily reroll cap or cooldown.
- Building tiers and minimum times: Starter Hut (30 minutes), Farmhouse (2 hours), Medieval House (6 hours), Mansion (12 hours), Castle/Town Hall (24 hours).
- Building timers unlock submission; they do not verify or complete a structure. Moderator approval grants tier rewards; rejection clears the job.
- Only one quest can be active at a time.

## Scoreboard state

The load function creates trigger objectives `bfq_menu`, `bfq_accept`, `bfq_submit`, `bfq_reroll`; state objectives `bfq_active`, `bfq_timer`, `bfq_type`, `bfq_build`, `bfq_goal`, `bfq_progress`, `bfq_base`, `bfq_day`, `bfq_claimed`, `bfq_level`, `bfq_scale`, `bfq_const`; and statistics `bfq_oak`, `bfq_wheat`, `bfq_zombie`. There is no storage NBT, advancement, predicate, loot-table or tag-based quest logic in this archive beyond the two function tags.

## Known original limitations

- Only three daily objective types and five fixed building templates.
- Single active quest; no completed history or per-quest IDs.
- Daily timers are online-tick based, not wall-clock based.
- The menu and moderator workflow rely on trigger scoreboards and functions.
- The README explicitly calls this a development build and says it was not tested live.

## Port status in this Fabric project

Ported or expanded in source: server commands, per-player JSON persistence, random weighted quest offers, recent-definition anti-repeat history, collection/hunting/mining/crafting/travel quest definitions, difficulty-weighted targets, active quest limits, reroll diamond cost plus additional cooldown/limit, deadlines, minimum times, building submission and moderator approval, reward claiming with a persisted claim flag.

Not yet reproduced exactly: the original dedicated 24-hour daily-quest cycle, its per-player 1%-per-daily-completion scaling, and its three distinct daily reward bundles. The new random quest pool includes related oak/wheat/zombie objectives, but they are ordinary generated quests rather than a separate daily slot. The original five building templates remain, with the first three mapped to Easy/Medium/Hard and Mansion/Castle mapped to Legendary.
