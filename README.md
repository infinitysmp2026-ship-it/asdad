# PIXY BOT PvP MOD (PP Bot) - v1.8.0 (Stage 10)

Fabric mod for Minecraft Java 1.21.11. Server-side: bots are real `ServerPlayer`s (same technique as
Carpet's /player), so they have the real player model, skin, name tag, armor rendering, vanilla combat
and vanilla death messages. No client mod needed.

## Build the JAR
Requirements: **JDK 21**, **Gradle 9.2+** (or use the included GitHub Action), internet access for the first build.
Dependencies (downloaded automatically): Minecraft 1.21.11 (Mojang mappings), Fabric Loader, Fabric API, Fabric Loom.

A. GitHub (easiest): push this folder to a repo -> Actions tab -> "build" -> download artifact `pixy-bot-mod`.
B. Local: `gradle build`   (no Gradle wrapper is included; install Gradle 9.2+ or run `gradle wrapper` once).

Output: `build/libs/pixy-bot-mod-1.3.0.jar`  (ignore the `-sources.jar`).
Install: put the JAR **and Fabric API** into `mods/`, run with a Fabric 1.21.11 profile, Java 21.

IMPORTANT: `gradle.properties` holds loader / Fabric API / Loom versions. If your build already worked with
different values from https://fabricmc.net/develop (1.21.11), keep yours.

## Commands (OP / permission level 2)
Spawning
- `/pixybot spawn`                          next free identity (name + skin) at your exact position and pose
- `/pixybot spawn <name> [skinUsername]`    custom name (skin: that identity's, or a free one)
- `/pixybot random [skinUsername]`         same as spawn (identity names; optional skin override)
- `/pixybot remove <name>`  `/pixybot removeall`  `/pixybot list`
- `/pixybot info <name>`   prints bot + your position/yaw/head/body/pitch to compare
Combat / items
- `/pixybot hunter on|off|status`  (on/off act on bots that exist now; new bots wait for the next horn)
- `/pixybot horn on|off`            any goat horn arms the waiting bots
- `/pixybot shield on|off`  `/pixybot crits on|off`  `/pixybot loot on|off`
- `/pixybot identities`            lists the 50 identities; `/pixybot identities check` tests their skins
- `/pixybot idle|pearls|windcharges|bridging on|off`
- `/pixybot pickup on|off`  `/pixybot pickup radius <1-32>`
- `/pixybot autoequip on|off`  `/pixybot autoweapon on|off`
- `/pixybot config reload`
Settings file: `config/pixybot.json`

## Stage 10: teams, civilization war, kits, smart hunting, God Horn (add-on)

**NOT compiled in a real Minecraft/Fabric build and NOT tested in-game by the author.** Only the pure logic was run (Stage10Test, 93 checks).

### Teams and war
`/pixybot team create <name>` | `delete <name>` | `list` | `spawn <team> <count>` | `add <team> <bot>` | `king <team> <player>` | `kit <team> <kit|none>` | `info <team>` | `war <teamA> <teamB>` | `stopwar`
Bots of a team never target teammates or their king. At war the teams' bots/kings are enemies (bots of teams at war can hurt each other). A player who hits a team bot becomes its priority threat; free teammates within `assistRadius` help. Saved in `config/pixybot-teams.txt`.

### Kits (saved in `config/pixybot-kits.txt`)
`/pixybot kit create <name>` | `list` | `info <name>` | `delete <name>` | `give <kit> <team>` | `assign <bot> <kit>`
`/pixybot kit edit <kit> armor <leather|chainmail|iron|golden|diamond|netherite>` | `piece <helmet|chestplate|leggings|boots> <material|none>` | `tool <sword|axe> <material|none>` | `enchant <helmet|...|armor|weapons|sword|all|item> <enchantment> <level>` | `clearenchants <target>` | `trim <target> <pattern> <material>` | `cleartrim <target>` | `item <item> <count>`
Example: `/pixybot kit create Red` then `kit edit Red armor netherite`, `kit edit Red enchant armor protection 1`, `kit edit Red trim armor sentry gold`, `kit edit Red tool sword netherite`, `kit edit Red item shield 1`, `kit edit Red item golden_apple 16`, `kit edit Red item totem_of_undying 2`, then `team kit RedTeam Red`.
Giving a kit never clears the inventory (it replaces worn armor - the old piece goes to the inventory - and fills empty slots). Counts above one stack are split; if the inventory is too small the bot reports "did not fit".

### Targeting
`/pixybot targeting range <blocks>` (default 200) | `targeting people kill [on|off]` (no argument shows the state) | `targeting status` | `targeting clear [bot|all]`
`/pixybot add targeting <player> <bot|all>` - FIRST the real player to attack, SECOND the bot that attacks (e.g. `/pixybot add targeting Dev Arise`).
Priority: retaliation > manual add-targeting > team war > global people. People targeting ON spreads bots over all eligible players, drops targets beyond the range / logged out, rebalances only when badly lopsided. OFF = the Stage 9 nearest-player rule.

### God Horn
A goat horn renamed (anvil) to the configured name (default `God Horn`, `/pixybot godhorn name <text>`; `godhorn anygoat on` = every goat horn). A bot carrying it that is hit by a non-teammate starts the global activation: all team pairs go to war, all bots are armed. `/pixybot godhorn activate` uses the same code. A bot without the God Horn does not trigger it (the older Stage 6 auto-horn for ordinary horns is unchanged).

### Config keys added
`huntRange`, `peopleKill`, `godHornName`, `godHornAnyGoatHorn`, `assistRadius`.

### Limitations
- Nothing here was run inside Minecraft. Most compile-risk: `KitManager` (enchantment / armor-trim registry calls) and the command trees.
- VexBot-based PvP is still NOT implemented (source never provided).
- Manual add-targeting assignments are kept in memory only (lost on restart); teams, kits and settings are saved.
- Real-player vs real-player combat is plain Minecraft PvP; the mod only decides what bots do.
- Items/enchants not in the built-in allow-lists (see KitSpec) are refused with a message.
- The "do bots really use golden apples / pearls / wind charges" behaviour is the existing Stage 5 logic, not re-tested here.

## Stage 9: more names, team tactics, smarter pickup, trolling (add-on)

**NOT compiled in a real Minecraft/Fabric build and NOT tested in-game by the author.** Only the pure logic was run (see tests).

- **50 new identities** (100 total). Existing 50 are untouched. Added once to `config/pixybot-identities.json`; names you delete stay deleted. Skins of the new names are borrowed from existing identities (edit in the json; `/pixybot identities check`).
- **Unique names**: automatic spawns never reuse a name that is in use; a name is free again when its bot is removed; when all 100 are in use a unique `Bot<n>`-style name is made.
- **Team tactics**: all bots are one team (never attack each other). Several bots on one player spread around them: up to `maxEngagers` fight, others flank/wait on a ring and rotate in every `tacticalRotateTicks`; hurt bots support from behind. One shared planner runs twice a second (not per bot).
- **Pickup**: dropped items are chosen by value/distance (totem > golden apple > weapon/armor upgrade > ...); during a fight only items worth >= `combatPickupMinValue`. Items can join an existing stack when the inventory is full. **No block mining.**
- **Trolling**: `/pixybot trolling <bot>` / `all` - the bot(s) tease YOU: approach, 1-2 light hits, back off, strafe/hop, repeat. Never hits you at or below `trollMinHealth` (default 10 = 5 hearts). `/pixybot trolling stop [bot|all]`. A horn or a new look/go/follow order ends it.
- **AI state**: `/pixybot ai [bot]` shows IDLE / ORDER / ACTING / TROLLING / ITEM_PICKUP / COMBAT / TACTICAL_POSITIONING / RETREATING.
- Config keys: `tacticalSpreading`, `maxEngagers`, `tacticalRotateTicks`, `combatPickupMinValue`, `trollMinHealth`.

### Not done / limitations
- **VexBot-based PvP: NOT implemented.** The VexBot source was not provided and was not invented. Needed: its combat/attack, movement, target-tracking, weapon-handling and timing classes (ideally the whole repo) plus its MC/Fabric version and mappings. PixyBot keeps its existing combat (cooldown timing, crits, shield, swing + attack).
- Give & Throw: not implemented (as requested). Block mining: not implemented (as requested).
- Bots only heal with golden apples, so ordinary food is not picked up.
- `SpawnRing.java` / `GoProgress.java` are unused leftovers; untouched.

## Stage 8: formations (OP)
All bots that are not hunting go to their own slot with the existing `go` movement; the nearest bot gets the nearest slot.
Shapes are placed in front of you, facing the way you look (the circle is drawn around you). Spacing is optional (1-10).
- `/pixybot formation circle [spacing]`   one ring, equal angles
- `/pixybot formation square [spacing]`   hollow square outline, corners filled (4, 8, 12... bots fill it exactly)
- `/pixybot formation triangle [spacing]` filled equilateral triangle, apex farthest from you
- `/pixybot formation grid <rows> <cols> [spacing]`  e.g. `grid 4 4`, `grid 4 6` (24), `grid 6 6`; extra bots get no slot
- `/pixybot formation cube [spacing]`     bots cannot float, so the cube is an isometric cube drawn flat (full at 7, 16, 25, 34, 43, 52... bots)
- `/pixybot formation stop`               ends the trips; running another formation replaces the current one
Config: `formationSpacing` 2.5, `formationGap` 3.0. Bots stop within `goArriveRadius` (1.5) of their slot, so for a tighter
shape lower `goArriveRadius` (0.8) in config/pixybot.json - it also applies to `/pixybot go`.

## Stage 7: crowd control (new commands, OP)
`@all` = every bot; otherwise a bot name (see `/pixybot list`). Hunting (horn) always overrides an order.
- `/pixybot spawn <count>`  e.g. `spawn 10`, `spawn 50`, any number up to `maxBotsPerSpawn` (200). Spawned in small batches
  (`spawnPerTick`), spread on rings around you, every bot a unique name (free identity first, then two identity names
  joined, e.g. KaizenVex), one summary line "Spawned X/N bots".
- `/pixybot look @all <player>` | `look <bot> <player>` | `look stop [@all|<bot>]`: bots turn smoothly (staggered start) and keep
  looking at the player. Each bot gets a personality: ~40% just stand (tiny head drift, rare glance), ~40% shift weight
  and glance, ~20% also hop now and then (never twice within 8 s, mostly every 8-35 s).
- `/pixybot go @all <x> <y> <z>` | `go <bot> <x> <y> <z>` | `go stop ...`: uses the existing navigator; `~` works. A crowd is
  spread on rings around the point (nearest bots take the inner spots). Stops on arrival; gives up (logged) after 20 s
  without progress or 15 s without a route. Afterwards the idle routine works around the new spot.
- `/pixybot follow @all <player>` | `follow <bot> <player>` | `follow stop [@all|<bot>]`: keeps 3-5 blocks (personal
  spacing), walks, sprints only to catch up from far away, no hopping.
- `/pixybot stop [@all|<bot>]` cancels any order; `/pixybot orders` shows how many bots look / go / follow.
- Config: `spawnPerTick` 3, `maxBotsPerSpawn` 200, `spawnSpacing` 1.6, `followDistance` 3.0, `goArriveRadius` 1.5.

## Stage 6 add-ons
- **Acting**: a passive bot keeps doing whatever it was doing when a real player comes within `actingRange` (8 blocks).
  After ~2 s, if that player is looking at it (steadily, ~20 degree cone, line of sight), it turns smoothly to face the
  player and plays random body language: head drift, looking around, nodding, head shake, arm-swing gestures,
  crouch/stand taps, a hop, a small sidestep and back. Moves are random, never repeat back to back, and are separated
  by eye contact. When the player moves beyond range + 3 blocks the bot turns back to its old heading and the idle
  routine continues from where it paused (its state is never reset). Several players: the nearest one who looks at the
  bot wins and the bot stays with that one. A horn / hunt cancels acting instantly.
- **Automatic horn**: a bot that CARRIES a goat horn and is damaged by a real player (melee or projectile) blows it:
  the existing horn runs (`HunterMode.onHorn`), every waiting bot arms, and they all prefer the attacker as target for
  60 s. Bots without a horn do nothing. Hits within 2 s count once; if everyone is already hunting nothing re-fires.
  Works with Hunter Mode off (bots passive). Respects the existing `horn off` and `hunterEnabled` switches.
  Give a bot a horn with `/give <botname> goat_horn` or drop one near it (bots now pick up one horn).
- Config keys: `actingRange`, `autoHornOnAttack`. Acting is part of the normal passive behaviour (no on/off command).

## How it works
- Spawn: fake ServerPlayer + fake network connection. Position and the four rotation values (entity yaw,
  head yaw, body yaw, pitch) are copied separately from the player and re-applied after the join logic and
  for the first 5 ticks. Each bot gets a random UUID, so bots never clash and never reload old saved data.
- Hunter Mode: a real player using ANY goat horn (UseItemCallback, server side) arms every bot that exists at that
  moment. Each bot keeps its own state; bots spawned after a horn stay passive until the NEXT horn.
  Bots target the nearest survival real player, path with vanilla ground navigation, melee with attack
  cooldown, eat golden apples when hurt, retarget when the target dies. Bots never target or damage bots.
- Item pickup: bots walk to thrown items they want (radius configurable) and use vanilla item pickup
  (no duplication, enchantments/names/data preserved); armor/shield auto-equip, best weapon is selected.

## Known limits
- Not tested in a live game by the author (no Minecraft server in the build sandbox). Compile errors from
  1.21.11 API differences are possible; send them to get them fixed.
- Other players' clients derive a bot's BODY direction from its head/entity yaw (vanilla network protocol has
  no separate body-yaw field at spawn). The server stores all values separately; `/pixybot info` shows them.
- Bots are not saved across server restarts (they are removed on shutdown).
- With pickup disabled, bots stop walking to items, but vanilla can still pick up an item that lands on them.
- No kit GUI, idle look-at-player AI or persistence yet (not part of Stage 1/2).

## Self-test (no Minecraft needed)
`javac -d out src/main/java/com/pixy/bot/{Armable,HornLogic,IdentityEntry,DefaultIdentities,IdentityPicker,Persona,ProjectileAim,ExplorePlanner,PearlPolicy,BridgePlanner,ActingGate,ActingScript,ActingController,AutoHornLogic,SpawnLayout,NameForge,FollowPolicy,GoTracker,LookAnimator,FormationLayout,FormationAssign,Stage9Identities,IdentityMerge,UniqueNames,TacticalPlanner,PickupPolicy,TrollScript,AiState,TeamModel,TargetDistributor,TargetChooser,KitSpec,InventoryPlanner}.java tools/*.java && java -cp out Stage5Test && java -cp out Stage4Test && java -cp out HornLogicTest && java -cp out Stage6Test && java -cp out Stage7Test && java -cp out Stage8Test && java -cp out Stage9Test && java -cp out Stage10Test`

## Limits
- Nothing that needs Minecraft (combat, walking, pits, items, skins on screen, idle movement) could be run by the
  author. The compile/syntax check and the plain-Java logic tests above are all that was verified.
- Skins: Minecraft clients only accept skins hosted by Mojang, so original skin images cannot be bundled. The 50
  skins come from 50 real accounts' public skins, fetched live; the account names are a best guess - run
  `/pixybot identities check` and edit config/pixybot-identities.json for any that fail.
- Not implemented: TNT strategies, bows/crossbows/other projectiles, breaking blocks, potions, elytra. Bridging only uses blocks the bot already carries or picks up.
  Spear support is basic (treated as a normal melee weapon).
- Bots are not saved across restarts. Pit exits only by walking, wind charge or pearl (no digging/bridging).
