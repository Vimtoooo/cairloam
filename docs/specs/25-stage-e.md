# Stage E · Survival, exploration and progression

On 2026-12-16 the owner approved all ten features in E1, E2 and E3 order. This is an implementation plan. Content names, costs, timing, balance and technical choices below are proposals unless identified as owner decisions. The owner chose unanimous sleep for connected players, both keep-inventory and recoverable-drop gameplay, roaming threats and additional peaceful species. Gameplay work and merge approval remain separate.

**Player goal.** Establish a camp, prepare for a longer journey, find an abandoned site and return with something that changes the camp. A second player can help without losing independent equipment, discoveries or progress.

## Delivery and shared rules

1. Start F27 from the merged plan on main. Deliver one draft PR per feature in numerical order. Base each on its predecessor until merged. Include focused commits for the rule, its controls and art, persistence, tests and evidence. Each PR must run independently with matching builds. Keep future features disabled until their PR.
2. Keep the current desktop solo and two-seat modes. Preserve the [inventory actions](24-inventory-actions.md), 32-item stacks, 36 player slots, expandable boxes, separate equipment, real crafting inputs, manual results and live world behind menus. Use the same game rules in solo and on the host. Keep original pixel art, name-only stack labels, keyboard focus and text-field shortcut suppression.
3. Follow the [proposed state design](../adr/0010-stage-e-state.md). Land each data extension with its first consumer. Extend the recipe catalog and Uses index to cover station requirements, timing, fuel, equipment and unlocks. Keep existing recipe identities and device favorites. Show unsupported actions as unavailable with a reason. Add a duplicate-pattern check and a data-only recipe fixture.
4. Each block needs an icon, placed appearance, placement and collision rules, sound, mining time, drop, save round trip and shared rendering. Every menu must handle full storage, cancellation, focus loss, station removal and out-of-reach closure. Avoid losing items when an action fails.
5. Run the [first-time session](03-ridge-survival.md#first-time-session) with a fresh player when available. Give only “Bring ridgeglass home.” Afterward ask them to try the new controls. Keep observations anonymous. Record missing evidence separately from automated results.

## E1 · Survival foundations

### F27 · Beds and sleeping

Craft a bed at the bench with three leaves above three planks. Place both halves on dry, solid ground along the facing direction. Reject blocked space before spending the item. Right-click either half to bind a personal respawn point. At night, from 19:00 to 06:00, the same action also starts resting. Show the ready count and an option to get up.

- **F27-AC1.** Set a bed, reopen and lose the last heart. Respawn on a safe neighboring cell with the existing pack recovery. If the bed is gone or all exits are blocked, use the original meadow fallback. A replacement bed at the same coordinates does not inherit the binding. Breaking either half drops exactly one bed.
- **F27-AC2.** Solo sleep jumps to 06:00. In shared play require all connected seats to rest in distinct beds. Damage, leaving bed, losing a bed or a membership change cancels the pending vote. A clock jump changes daylight and scheduled weather once. It grants no hunger drain, processing, growth or offline simulation for skipped ticks.
- **F27-AC3.** Stand on either half, crouch, jump, land and walk onto the adjacent floor. Feet stay on the half-block surface until stepping off. Reopen a solo save or reconnect a guest saved inside a bed. Restore the player onto the bed if there is clearance. Keep the bed and binding intact.

### F28 · Furnaces and smelting

Build a furnace from eight stone around an empty center. Open separate input, fuel and result slots. One alder log supplies two batches, one plank supplies one. Start with copper to copper bar, cobalt to cobalt bar and sand to glass. Keep the campfire glass recipe. Each batch takes 600 active ticks. Show fuel remaining, progress and the result to collect.

- **F28-AC1.** Reserve one input and one fuel charge when starting with output space. Persist this job independently of the three slots. Close the UI, sleep and reopen halfway. Finish once after the remaining active ticks. A full or incompatible output blocks starting. An active job or stored contents prevent removal. Confirm before discarding residual heat on removal.
- **F28-AC2.** Let both players collect the same result. Only one receives it. Replacing the furnace rejects the old interaction. Test split, drag and return behavior with incompatible fuel and a full pointer.

### F29 · Tool progression

Extend the existing pick and chisel controls with a tool selector. At the bench upgrade a copper pick with two cobalt bars above a plank. Give the cobalt pick 192 uses and faster mining on stone and ore. Craft a wood axe from two copper bars over a plank and a digging spade from a bar over a plank. Give each 64 uses. Double harvest speed for wood with the axe and soil or sand with the spade. Keep ordinary hand gathering and the original flint and copper path.

- **F29-AC1.** Time the same block with matched and unmatched tools. Charge one use for a successful specialized harvest. Cancelled, rejected or repeated actions spend none. A worn tool loses its bonus. Preserve pick sharpening and repair axe or spade with one copper bar at the bench.
- **F29-AC2.** Reload each tier and a partially worn tool. Verify its icon, remaining uses and selection per player. Reject downgrade and duplicate unlocks without consuming ingredients.

### F30 · Armor and equipment

Add a compact equipment panel with head, torso and feet positions. Craft a copper cap, vest and boots at the bench for three, five and four bars respectively. Keep owned gear in a per-player equipment list with equip and remove actions. Each piece holds eight protection charges and can be restored with one copper bar at the bench when depleted.

- **F30-AC1.** Each equipped, charged piece adds one point toward a four-point guard on eligible creature contact. At four, prevent one heart of damage, subtract four points and spend one charge on the first available piece in torso, head, feet order. Show guard progress. Preserve the existing grace period. Hunger bypasses protection. No gear preserves the three-heart baseline.
- **F30-AC2.** Save mid-guard, reconnect and check independent wear and appearance. Unequipping clears partial guard. A stale equip request never creates a spare piece or changes reserve capacity.

**E1 demo.** Two players bind different beds, skip one night, finish processing ore, equip different gear and recover at their own camp after a restart.

## E2 · World expansion

### F31 · New biomes

Introduce Reedfen, a shallow wetland with reeds and clay, and Windscar, a high plateau with slate and hardy shrubs. Use seeded elevation, moisture and smooth boundaries. Distinguish them with original terrain colors, plant silhouettes, footstep sounds and private map markings. Protect the existing meadow and starter route through ridgeglass. Keep access to all progression materials.

- **F31-AC1.** Generate the same seed in forward, reverse and shuffled chunk order. Compare terrain, materials, water and plant positions across borders. Check reachable examples of both regions on the fixed regression seeds. Keep historical terrain hashes stable.
- **F31-AC2.** Enter both regions from opposite directions in two clients. Compare collision, weather and shared edits after rejoining. Neither player reveals the other’s survey.

### F32 · Generated structures

Place abandoned reed camps, ridge observatories and underground cisterns using deterministic candidate sites. Check the whole footprint, including neighboring chunks, before placing. Reject unsafe entrances, overlaps, blocked starter routes and sites outside the world. Add a discoverable cache with standard supplies and one decorative tile. Keep all required progress possible without rare loot.

- **F32-AC1.** Stream a cross-border ruin from either side. See one complete site with a usable entrance. Change a wall, remove the cache and leave. Reloading preserves the changes and never regenerates loot.
- **F32-AC2.** Race for the last item in a cache. Verify one award through retries and restart. Discovery records only the visiting seat. A voluntarily shared waypoint still reveals only that pin.

### F33 · Expanded creatures

Add three peaceful species in every mode. Reed ducks gather at shallow margins, terrace goats graze on slopes and glow moths appear at dusk near water. Let players approach and observe them for journal credit. Ducks paddle away from sprinting players, goats seek stable ledges and glow moths cluster near lamps. Keep the current hare, hunting and food recipes.

Add a territorial stoneback near valuable ruin caches. A visible warning and a low rumble precede a short rush. A marked side route and a lit approach allow avoidance. Additional roaming dusk prowlers patrol outside the starter corridor when roaming threats are enabled. Stonebacks stop pursuit at the edge of their territory. From 19:00 until 06:00 check every 600 active ticks for an unlit dry site 16 to 32 blocks from a player outside protected areas. Prowlers retreat at dawn including after sleep. Protect the meadow and safe respawn cells. Preserve independent light, sound and reduced-flash cues.

#### World difficulty and custom rules

**Owner direction, 2026-12-16.** The original choice between fixed Standard and Challenging worlds is superseded. Selecting a difficulty should configure the world automatically. Players can also adjust Keep Inventory, local threats and other rules independently. The owner subsequently chose Keep Inventory off and higher local danger on Standard. Preserve peaceful wildlife and unanimous sleep. Deliver this with F33 in focused commits for the settings model, UI and simulation. The following extra presets, values and editing flow are proposed.

| World rule | Peaceful | Easy | Standard (default) | Challenging |
|---|---|---|---|---|
| Keep Inventory | On | On | Off | Off |
| Local threats | Off | Reduced | High | High |
| Roaming threats | Off | Off | Off | On |
| Hunger | Off | Slow | Normal | Normal |
| Storm damage | Off | Off | On | On |
| Wildfires | Off | Off | On | On |

**Player flow.** Offer Difficulty on both solo and hosted world creation screens. Choosing one preset is enough. Show a one-line summary of danger and death consequences, plus Customize for the six rows above. Each setting includes a plain-language effect. Show the base difficulty with a Custom badge only while values differ. For example, select Challenging and enable Keep Inventory to keep prowlers without dropping items. Changing one row leaves every other row intact. Reset to preset restores that preset. Switching presets replaces the entire draft after confirming any lost customizations. Cancel or Esc discards unapplied changes.

**Editing an existing world.** Show the effective values in world details, on join and in Pause > World Settings. The solo owner or active host can select another preset or edit any row in the pause menu. Guests see a read-only view. Keep [device settings](19-player-settings.md) separate. Apply shows the old and new values and requires confirmation when enabling drops. Commit on the next simulation boundary after validation and successful checkpoint, even during solo pause. Show a brief change summary to connected players. Failed saves leave the old rules active and the draft available for retry.

**Simulation effects**

- Local threats control the existing grazer contact, rust beetle, dusk moth and new stoneback. Off suppresses hostile spawns and contact damage, including from a still-visible grazer. Reduced keeps the normal local encounters with double the contact grace period. Normal uses the existing 90 ticks. High uses 75 ticks. Roaming threats independently control dusk prowlers. Disabling either group stops its attacks immediately and retires its hostile actors without loot. Re-enabling resumes at the next eligible spawn check. Peaceful species remain present at every difficulty.
- Hunger Off freezes depletion and prevents starvation damage. Slow doubles both depletion and starvation intervals. Normal preserves the current timers. Preserve food and fractional progress through changes. Never apply accumulated damage on switching rules.
- Storm damage governs strike damage only. Wildfires governs ignition and spread. Turning it off extinguishes active fires without further block loss. Weather visuals, rain, shelter, audio preferences and protection of player-built blocks remain independent.
- Keep Inventory is evaluated once at death. On uses the existing pack and crafting recovery path. Off uses the recovery cache below. Changes never create, delete or transfer earlier caches, restore lost health or change equipment. A recovery marker stays available until its cache is empty.

**Proposed recovery details.** With Keep Inventory off, retain unlocked equipment, its wear, journal and slot protections. Move every carried stack, including protected positions, the pointer and staged inputs, to a private recovery cache in the same transaction as respawn. Slot protection continues to exclude automatic organization. Do not duplicate or close the grid into the pack first. Use the closest reachable dry cell to the death location, falling back to the original meadow if none is safe. Show the owner a temporary map marker and distance. Each cache persists through further deaths and restarts until emptied. Recover only what fits and retain the rest. Keep other players' inventories and world containers unchanged.

- **F33-AC1.** Observe all three peaceful species in daylight or their active period with no damage. Evade a warned stoneback, try the safer route and verify the difference between Standard and Challenging on the same seed. Verify each creature advances once with two clients.
- **F33-AC2.** Die with locked items, a held stack and ingredients in the grid. Compare totals before and after respawn and recovery in each mode. Test a blocked bed, full pack, second death, unauthorized pickup and reverse-order reconnect. Recovery cannot award anything twice.
- **F33-AC3.** Create one world per preset without opening Customize. Compare all six settings with the table and observe the corresponding creature, storm, fire, hunger and death behavior. Old saves open with Standard rules and their original generator. Do not generate absent content to satisfy a setting.
- **F33-AC4.** Start with Challenging, turn on Keep Inventory and disable local threats. Confirm prowlers remain and a death retains the pack. Reload, change a second world and verify isolation. Test reset, cancelled preset replacement and a failed save. Reopen an earlier recovery cache after enabling Keep Inventory.
- **F33-AC5.** During shared play reject a guest edit and a stale host revision. Switch active threats off during an encounter and verify both seats see the change before another attack. Reconnect B first and compare effective values. Changing local audio or accessibility preferences never changes world rules.

**E2 demo.** Follow a privately surveyed route into a new region, discover a ruin, avoid the encounter and bring back a tile. Repeat in Challenging and recover a dropped pack.

## E3 · Long-term progression

### F34 · Advanced farming

Keep the existing grain cycle. Add marsh beans from Reedfen and hill roots from Windscar. Gather starter seeds from wild patches and plant on clear soil. Show seedling, growing and ripe artwork. Use 5,400 active ticks for beans and 7,200 for roots. Wet soil within four horizontal blocks of reachable, same-level water grows the new crops at 1.5 times normal speed. Recalculate on water changes, including drainage. Dry plots continue growing.

- **F34-AC1.** Plant dry and irrigated rows across a chunk edge. Dam the channel midway, reload and compare progress. No harvest occurs from sleeping through the night. Older grain still ripens at its original rate.
- **F34-AC2.** Harvest one seed and two produce exactly once. Refuse a full destination without clearing the plant. Cook one bean and one root into a four-food meal at a campfire. Check discovery from both ingredients.

### F35 · Decorative building

Add a plank chair, a low table, fired clay tiles, a wall shelf and a labeled cabinet. Craft the chair and table from planks, brackets for the shelf from copper, and fire clay in the furnace. Combine a box, shelf and tile for the cabinet. Give the cabinet the existing expandable chest behavior. Allow a short plain-text label and show it as the storage heading. Chairs, tables and shelves are decorative in this pass.

- **F35-AC1.** Place and rotate pieces near doors, stairs and chunk boundaries. Verify collision fits the visible shape. Reject blocked placement and prevent removal of a supporting wall while a shelf is attached. Recover each piece once.
- **F35-AC2.** Rename a cabinet, deposit matching materials, change pages and reconnect. Verify shared labels and contents, locked-slot exclusions, concurrent access and the nonempty removal guard.

- **F35-AC3.** Open a cabinet and press R. Type `Expedition supplies` and press Enter. Search for its contents and rejoin to see the full label. The editor counts spaces, accepts 32 printable ASCII characters and ignores further input. Esc cancels. The host rejects oversized or multiline submissions without overwriting the previous name. Empty input clears the label. In the HUD, shorten only the displayed name if necessary to leave room for coordinates.

**Playtest verification on 2026-12-21.** [StageECheck](../../tests/StageECheck.java) reproduced sinking before the fix. [PackDesktopCheck](../../tests/PackDesktopCheck.java) reproduced truncation with the reported name. The offline package, rendered replay, home and shared suites passed during the fix. The final packaged inventory rerun passed. The reminder capture kept all coordinates visible beside a 32-character name. [HomeDesktopCheck](../../tests/HomeDesktopCheck.java) exercises the longer name through shared search. Matching protocol 16 desktops prevent an older peer rejecting a longer name during a session. Saves with names above 18 characters require the updated reader.

### F36 · Achievements and progression

Extend the existing trip milestone with a personal journal. Open it from the map or pause menu. Track three optional paths. Homestead covers bed binding, first smelt, harvest and furnishing. Wayfinder covers entering both regions, finding a site and returning home. Naturalist covers observing the three peaceful species. Present icons, short descriptions, progress and the next available hint. Keep unseen locations private.

- **F36-AC1.** Record only confirmed events for the responsible seat. Visiting a site together can credit each visitor. Complete a path to unlock a cosmetic map-pin symbol once. Dismiss or mute notifications. Progress never blocks recipes or core exploration.
- **F36-AC2.** Repeat actions, disconnect before acknowledgement and reopen. Verify a single award, persisted progress and private journals. Backfill only provable facts from prior saves. A private pin or a teammate's equipment never grants exploration credit.

**E3 demo.** Bring home seeds, irrigate a garden, cook a meal, furnish the workshop and reopen the journal after restarting.

## Implementation evidence on 2026-12-19

The owner corrected Standard on 2026-12-17. Keep Inventory is off and local threats are High. Standard has no roaming threats by default. The timing and ranges below are tuning choices. The implementation uses the existing 60 Hz authority clock.

- F27 through F30 use two-cell beds, three furnace slots, T to cycle owned tools and the Armor panel to change equipped pieces. A charge takes 600 active ticks. Empty a furnace and select Vent before removing it if a charge remains. A rolling guard spends armor in vest, cap and boots order. The [focused executable](../../tests/StageECheck.java) checks unanimous dawn, personal binding, removal, wear, contact, capacity and competing claims on a furnace product.
- F31 and F32 retain old terrain for existing saves. Generator 13 adds Reedfen and Windscar. Generator 14 adds three site layouts. [Landscape checks](../../tests/LandscapeCheck.java) still require every natural surface. A generated opening must have a floor within five blocks, allowing for the cistern descent and terrain slope. The focused executable reopens a partially emptied cache.
- F33 checks eligible roaming sites every 600 active ticks, from 19:00 inclusive until 06:00 exclusive. Prowlers retire at dawn, including sleep. Their spawn attempts avoid the starter corridor, nearby beds and lighting. Local High gives 75 ticks between creature hits, compared with 90 on Normal. F retrieves nearby private death caches, including protected stacks, pointer and staged ingredients. Changing Keep Inventory affects subsequent deaths. [Desktop checks](../../tests/HomeDesktopCheck.java) exercise custom creation, preset cancellation, the confirmation flow and saved settings. [Expedition checks](../../tests/ExpeditionCheck.java) recover lamps after death and use them to ward patrols.
- F34 uses remaining half-ticks for garden crops. Soil connected to same-level water within four horizontal steps consumes three units per tick and dry soil consumes two. The focused executable tests drainage across a chunk boundary, rejects premature and full-pack harvests and checks the returned seed and produce. Garden stew combines beans and roots at the campfire.
- F35 uses facing at placement and a support check for shelves. Fire marsh clay into glazed tiles. Press R in a cabinet, type up to 32 printable ASCII characters and press Enter to label it. Esc cancels. Storage uses the existing chest pages. The focused check reopens a labeled cabinet and rejects mining it while full.
- F36 opens from Pause. Confirmed actions, nearby wildlife and discoveries grant personal credit. The furnace award goes to the collector. Completing paths adds marks to the owner's map pins. Journal alerts can be muted in Interface settings. The focused check verifies independent progress, repeated awards and reopening a completed path.

The shared camp fixture interrupts publication, reconnects seat B first and checks the committed cabinet label, active furnace job, host rule change and private journal and cache state on both clients.

The published drafts evolve together. Test with matching final desktop builds and disposable worlds. The test suite covers components and selected combined scenarios. A full two-seat Stage E trip, large populated camps, long-running network traffic, accessibility and first-time player observations remain open. See the [implementation notes](../adr/0010-stage-e-state.md#draft-implementation) for differences from the proposal.

## Verification and handoff

For each feature, add a focused Java check and run it before desktop integration. Exercise real input and re-open a disposable save in a fresh process. Repeat shared mutations with two seats, a duplicate intent, a lost reply and B reconnecting first. Verify exactly one debit and award, including a full destination. Keep prior generator fixtures and corrupted or interrupted checkpoint tests. Never use installed worlds.

From the repository root, use JDK 25 directly on PATH. Use the existing package cache for the offline build.

```text
mvn -o -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/check_replay.py --rendered
python prototypes/libgdx/check_shared.py --rendered
python prototypes/libgdx/check_home.py
python prototypes/libgdx/check_playtest.py
python scripts/check_docs.py
```

At each group boundary run the complete suite. Compare the [expedition benchmark](../benchmarks/expedition-stability.md) on the same hardware before and after generation and simulation changes. Add a populated camp and a cross-region route. Record frame intervals, peak memory, save size and snapshot traffic. Investigate sustained regressions and any tick that advances twice before opening the next group.

**Final demo.** Two players set up camp. One tends a furnace and irrigates crops while the other surveys a new region and marks a ruin. They visit together, retrieve one cache, return and furnish the camp. Interrupt a save, reconnect in reverse order and compare the structure, storage, gear, crops and individual journal entries. Record results, unresolved playtest risks and PR links in the [handoff](../state.md). Request merge approval for the reviewed stack. Deployment stays with the owner.
