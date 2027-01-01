# Cairloam development roadmap

## Wooden tool recipes

**WT1 · Next crafting fix requested on 2027-01-01.** The owner wants wooden tools and weapons craftable before finding metal. The [current recipes](../prototypes/libgdx/TripWorld.java) charge two copper bars and a stick for the Wood axe and one copper bar and a stick for the Spade. The existing Cobalt sword is a separate weapon. A wooden sword needs its own recipe and result.

- **WT1-AC1 · Wood only.** With sticks and planks but no metal, craft each wooden tool, including the axe, spade, pickaxe and sword. Every wooden recipe uses a stick handle and planks of any wood species. Allow mixed plank sources. Check that the recipe book, shopping list and crafting grid agree.
- **WT1-AC2 · Wooden sword.** Start with exactly one stick and two wooden planks. Craft one wooden sword and consume exactly those three items. Repeat with planks from different species. With one plank missing or no stick, reject the craft and preserve the inventory.
- **WT1-AC3 · Material identity.** Use sticks for tool handles. A copper-bar tool recipe must produce a copper tool of the corresponding type, such as a copper pickaxe or copper sword. Verify the name, equipped tier and performance after saving and rejoining. Copper bars cannot substitute for planks to make a wooden item.
- **WT1-AC4 · Solo and shared crafting.** Run the sword check through recipe selection and manual crafting in both modes. A repeated shared request must not duplicate the result or charge twice. Verify existing metal tools keep their identity when loading earlier saves.

Only the wooden sword quantities are specified so far. Check the other recipes against existing patterns and the [mining progression](#mining-efficiency-follow-up) before setting their costs.

## Agriculture & Husbandry

**2027-01-01.** The owner opened this phase after [PR #170](https://github.com/Vimtoooo/cairloam/pull/170). AH1–AH3 merged in [PR #171](https://github.com/Vimtoooo/cairloam/pull/171). [Mixed farming](specs/50-agriculture.md#mixed-farming) delivered AH4–AH8 in [PR #172](https://github.com/Vimtoooo/cairloam/pull/172). The [two-player farm route](specs/50-agriculture.md#playtest-route-on-seed-41027) still needs a balance and discovery playtest.

| Story | Player outcome |
|---|---|
| AH1 · Grain fields | Connect water to grain, check ripeness and keep earned growth through interruptions. |
| AH2 · Herd care | Lead tame hares with roots, see the pairing countdown and share feeding across seats. |
| AH3 · Campfire cooking | Turn grain and a hill root into Garden stew while keeping the bean recipe. |
| AH4 · Seed stock | Grow maize and clover for feed and replant from the harvest. |
| AH5 · Soil care | Turn leaves into compost and speed up a growing crop. |
| AH6 · Livestock | Lead and feed hens and cows to collect eggs and milk. |
| AH7 · Breeding | Pair nearby adults and raise chicks and calves. |
| AH8 · Farm supper | Cook maize, an egg and milk together for Hearth pie. |

## Mining efficiency follow-up

**In review on 2027-01-01.** The owner approved the [mining overhaul](specs/51-mining-efficiency.md) after Agriculture & Husbandry. ME1 covers block hardness, efficient tools, quality, switching, upgrades, durability and player feedback. The timing table below records the original problem for comparison.

**ME1-AC1.** Time continuous primary input to the first drop on matching wood, soil and rock samples, solo and hosted. Bare hands should be slowest where allowed. Axes, spades and picks should accelerate their respective materials, with higher quality tools faster than lower tiers. Check unsuitable tools, wear, switching mid-break, visible cracks, protected deposits and a single drop per completed action.

**Timing baseline on main at `be1b530` (2027-01-01).** In a disposable generator 30 expedition on seed 41027, set a single target to each material, select an empty slot or full-condition tool, check `Dig.blocked` and advance `Dig.hold` by one simulated millisecond per call until progress reaches one. These are completion thresholds before drops, rendering and network latency.

| Material | Empty hand | Matching tool |
|---|---|---|
| Wood | 500 ms | Axe 250 ms |
| Pine and willow | 500 ms | Axe 500 ms on both |
| Soil | 300 ms | Spade 150 ms |
| Sand | 500 ms | Spade 250 ms |
| Stone | Blocked | Flint 800, copper 500, iron 400, cobalt 333, ruby 250 and starsteel 166 ms |

On the baseline, [StageE.specialized](../prototypes/libgdx/StageE.java) only gave the axe bonus to ordinary wood. The generator 30 checks include both natural and placed regional logs.

**ME1-AC2 · Tool changes.** Repeat on stone with holds at 0 and 199 ms. Equip a different pick at 200 ms and hold on the same cell. [F1-AC2](specs/20-mining-depth.md) requires fresh progress. On the baseline, flint to copper restarted, copper to iron jumped from 39.8% to 50%, and cobalt to starsteel jumped from 59.8% to completion. [Dig](../prototypes/libgdx/Dig.java) previously grouped several tiers together. The new checks exercise exact tool changes through solo and hosted input.

## Builder's Expansion and Dynamic World

**Merged and verified on 2026-12-31.** The owner approved [PR #168](https://github.com/Vimtoooo/cairloam/pull/168) followed by [PR #169](https://github.com/Vimtoooo/cairloam/pull/169). The [construction follow-up](specs/48-builders.md#follow-up-checks) adds supply feedback and covers door pairing and label controls. The [environment follow-up](specs/49-dynamic-world.md#follow-up-on-2026-12-31) covers sand copies, overlapping snowfall, regional footsteps and cave reflections. See [verification on main](state.md#verification-and-open-checks).

**Scope requested on 2026-12-30.** The owner requested a combined release with automated tests. [B1 through B7](specs/48-builders.md) cover building pieces, furniture, openings, lighting, the hammer, blueprints and custom labels. [D1 through D6](specs/49-dynamic-world.md) cover fire, gravity, snow, cooling, timber and environmental sound. Review the [proposed compatibility decision](adr/0026-builders.md) before writing to older saves.

## Playtest reports

**Field corrections merged in [PR #167](https://github.com/Vimtoooo/cairloam/pull/167) on 2026-12-30.** The owner requested [FC1 through FC4](specs/47-corrections.md) after the combined playtest pass. Check biome-specific mineral textures, natural lava flow, cave routes and water, and lasting knockback.

**Merged 2026-12-30 in [PR #166](https://github.com/Vimtoooo/cairloam/pull/166).** The owner expanded the 2026-12-29 documentation request to include PT1 through PT7 with LW4 through LW10. See the [original reports](specs/45-playtest-issues.md) and [implementation checks](specs/46-wilds.md#playtest-checks).

| Issue | Requested outcome |
|---|---|
| PT1 · Swimming | One surface jump on held Space and slow sinking without Space or Shift. |
| PT2 · Lava | Spread along open paths at about half the speed of water. |
| PT3 · Underground variety | Vary cave geometry, routes and underground structures. |
| PT4 · Ores | Reduce the frequency of exposed deposits while keeping progression possible. |
| PT5 · Roaming | Investigate repeated routes across all mobs and vary movement, pauses and turns. |
| PT6 · Ground movement | Give walking mobs visible jumps, gravity and continuous collision checks. |
| PT7 · Hit response | Show a smooth red fade, light knockback and a hop up to 0.4 block for players and mobs hit by another entity. |

## Living Wilderness

**Planned on 2026-12-29.** The owner requested this ten-story handoff after the Underground Expansion. Give players reasons to leave camp, recognize unfamiliar terrain and bring something useful home. On the same day the owner approved [LW1 #163](https://github.com/Vimtoooo/cairloam/pull/163) and the combined [LW2 and LW3 #164](https://github.com/Vimtoooo/cairloam/pull/164). See the [regional crafting and weather routes](specs/44-living-wilderness.md). On 2026-12-30 the owner requested LW4 through LW10 together. The [combined implementation](specs/46-wilds.md) merged in [PR #166](https://github.com/Vimtoooo/cairloam/pull/166).

| Story | Player outcome | First acceptance check |
|---|---|---|
| LW1 · Biomes · merged | Explore snowy mountains, dense pine forests, deserts, swamps and flowering meadows. | LW1-AC1. Locate all five across fixed seeds. Repeat each seed solo and hosted. Compare boundaries and dry starts, then reopen a generator 26 control and verify its terrain and edits. |
| LW2 · Regional resources · merged | Gather local wood varieties and plants for distinctive building materials and crafting ingredients. | LW2-AC1. Bring a regional resource home, craft with it and reload the result. Check that a starter tool remains obtainable in each starting biome. |
| LW3 · Dynamic weather · merged | Encounter snowfall, thunderstorms and fog that vary by biome. | LW3-AC1. Cross a biome boundary during a storm. Compare both clients at the same location and time. Verify shelter and protection for player builds. |
| LW4 · Wildlife | Recognize bears, wolves, deer, foxes, frogs and mountain eagles by habitat and behavior. | LW4-AC1. Record a distinct behavior for each species. Split players between habitats and reunite without doubling populations or moving pets. |
| LW5 · Abandoned structures | Search watchtowers, cabins, buried temples and overgrown settlements for treasure. | LW5-AC1. Reach one of each on recorded seeds. Race two players to the same chest, reload and verify each reward was collected once. |
| LW6 · Exploration map | Reveal terrain and biome names, set custom waypoints and switch to underground layers. | LW6-AC1. Mark a cave entrance and a chamber below it. Rejoin and switch layers. Check that private discoveries stay private and existing pins survive. |
| LW7 · Environmental survival | Prepare for cold and extreme heat with protective clothing, campfires and shelter. | LW7-AC1. Compare exposed and protected trips in both extremes. Show the danger before damage and verify recovery after returning to safety. |
| LW8 · Forest guardian | Face an original ancient guardian on the surface to recover a rare crafting resource. | LW8-AC1. Read and evade a warned attack. Interrupt the fight, return, win and craft with the reward. Verify a restart cannot duplicate it and respect disabled threats. |
| LW9 · Seasons | Watch vegetation, weather, crop growth and animal behavior change gradually through the year. | LW9-AC1. Save before a seasonal transition and compare resumed play with uninterrupted play. Check snowfall, crops, wildlife and player-built structures. |
| LW10 · Atmosphere | Notice falling leaves, fireflies, environmental particles and biome-specific ambient sounds. | LW10-AC1. Cross a habitat boundary at dusk. Check the visual and sound transition, then repeat muted with reduced motion and verify danger cues remain readable. |

**Suggested sequence.** Begin with [seeded terrain and wildlife](specs/36-variety.md) and the [cave routes](specs/43-underground-expansion.md#play-route). Establish LW1 before distributing resources, animals or structures. Extend [existing storms and fog](specs/22-world-expansion.md#f6-weather) for LW3. Build LW6 on existing map pins. Test LW7 and LW9 against the same weather clock. Reuse the [guardian recovery checks](specs/43-underground-expansion.md#verification) for LW8.

For each increment, record the seed, route and failure case. Compare solo and two-player behavior through save and rejoin. Use the [populated camp benchmark](benchmarks/stage-f-expedition.md) to track performance as wildlife and effects accumulate. Separate local results from physical network tests.

## Later expansions

The first phase merged with Dynamic World on 2026-12-31. All eight scoped Agriculture & Husbandry stories have merged. The owner requested mining efficiency next. Phases three through six remain proposals for owner approval.

1. **Builder's Expansion** adds stairs, slabs, fences, furniture, decorative blocks and advanced construction options.
2. **Agriculture & Husbandry** expands farming, livestock, breeding, cooking and irrigation.
3. **Engineering & Automation** connects elevators, mechanical power and automated processing to advanced freight routes.
4. **Ocean Expansion** opens seas and islands to exploration with diving equipment, underwater ruins and marine creatures.
5. **Kingdoms & Settlements** develops dynamic villages, professions, quests, reputation and growing local economies.
6. **Ancient Mysteries** adds rare dungeons, legendary equipment, further bosses and endgame progression.

## Underground Expansion

**Merged on 2026-12-29.** [PR #161](https://github.com/Vimtoooo/cairloam/pull/161) delivered U1 through U7 at `8b720ee`. The merged tree matched the reviewed `f7aeb80`. Keep the [play route and acceptance checks](specs/43-underground-expansion.md) as regression coverage for surface changes.

| Story | Playable outcome |
|---|---|
| U1 · Abandoned mines | Salvage a timbered drift, lift rails or fit a cart and recover supplies. |
| U2 · Crystal caverns | Find light underground and carry a frost crystal home. |
| U3 · Ruins | Read the three seals, avoid the dart trap and unlock treasure. |
| U4 · Volcanic biome | Recognize the Cinder Basin by basalt pillars, emberstone and lava. |
| U5 · Armor | Upgrade caps, vests and boots through iron, cobalt, ruby and starsteel. |
| U6 · Guardian | Dodge Kilnheart, counterattack and use Heartcoal to forge a Cinder blade. |
| U7 · Navigation | Leave chalk arrows on the floor or walls and recover them on the return trip. |

## Mob lighting and deeper caves

**Merged on 2026-12-29.** [PR #159](https://github.com/Vimtoooo/cairloam/pull/159) reached main at `53eb1d1`. [M-AC4](specs/40-living-mobs.md#lighting-during-animation) keeps each animal lit consistently through the breathing cycle. Check the same goat at four angles in direct light and verify that a second animal can remain in shade.

**Merged on 2026-12-29.** [PR #160](https://github.com/Vimtoooo/cairloam/pull/160) delivered [D1 through D5](specs/42-deep-caves.md) at `2bb2f74`. The owner chose Y = −64 for the foundation in new worlds. Existing terrain stays on its saved generator. The update covers connected tunnels of varying widths, a rock buffer above the foundation, two cave creatures, five ores, tools, weapons, ore textures, passable floor and wall torches, broader lighting, lava and six hearts.

## River habitats

**Merged on 2026-12-29.** [PR #158](https://github.com/Vimtoooo/cairloam/pull/158) delivered F85 through F89 at `edfec83`. See the [play route, regression checks and measurements](specs/41-river-habitats.md).

**Player goal.** Follow ducks along a river, spot fish in a quiet bend, then build a sheltered inlet near home and see wildlife use it. Come back after a restart and find the inlet still useful. The trip should work solo, with threats disabled and without a village nearby.

### What changed

[Wildlife](../prototypes/libgdx/Wildlife.java) uses [connected water](../prototypes/libgdx/Habitat.java) for ducks and wild otters. [Fishing](../prototypes/libgdx/Fishing.java) rewards a cast at a visible school. The [pasture](../prototypes/libgdx/Pasture.java) retains its village otter and trade. The work builds on [natural outlets](specs/39-natural-flow.md) and [animated models](specs/40-living-mobs.md).

### Delivery order and acceptance

| Story | Player experience and dependency | First acceptance check |
|---|---|---|
| F85 · Ducks respond to changing water | Use nearby connected water to steer around a blocked bank and avoid a waterfall lip. Recheck after flow settles. Reuse existing ducks and population limits. | **F85-AC1.** In a forked pond, close one arm and leave a wet exit. A duck reaches the open arm without crossing stone or swimming in air. Close both exits and it stays in the remaining pool. Reopen one and verify recovery from both seats. |
| F86 · Wild otters beyond the village | Reuse F85 movement for occasional otters at sheltered bends and lake margins. Keep the pasture otter, trade and cooldown separate. | **F86-AC1.** On seeds 41027 and 7, visit two suitable shores outside village range and a dry control. Within five active minutes per seed, find an otter at a suitable shore and none at the dry control. Replay the same route to check repeatability. Two players meeting at a bend see one population. Wild otters cannot redeem the village trade. |
| F87 · Visible schools of fen fish | Use F86 habitat checks to show fish and surface ripples where bites come sooner. Preserve ordinary deep-water fishing, the village bonus and the existing catch item. | **F87-AC1.** Cast from shore and a stopped skiff at a school and at ordinary deep water. Compare bite times. Drain the school before reeling and verify cancellation. A full pack, duplicate reel or reconnect cannot create an extra fish. Keep a visible cue with sound off. |
| F88 · Player-built refuges | Let players dig a sheltered inlet with a deep pocket, a shallow margin and a connection to occupied water. Reuse F87 eligibility after the water settles. | **F88-AC1.** Build an inlet and an isolated bucket pool. Only the connected inlet attracts a school. Block its entrance, reopen it and reload. Repeated edits must never multiply schools or rewards. Preserve player blocks and irrigation. |
| F89 · Field journal and return visits | Record a wild otter, a feeding school and an occupied player-built refuge. Offer a personal map pin for a place worth revisiting. Depends on F86 through F88. | **F89-AC1.** Observe a refuge, leave, reconnect and follow the saved pin back. Keep the observation if the water dries, but show current conditions on arrival. Sharing a pin gives the second player directions. Only seeing the refuge grants that player journal credit. |

### Review procedure

1. **Establish a baseline.** Record the same routes, settings, actor counts, frame times and shared snapshot sizes before and after F85. Include the [untouched outlet](specs/39-natural-flow.md), a sealed pond and a busy village at night. Investigate any reproducible stalls before raising population limits.
2. **Play the first slice.** Use a bounded search around affected ducks when water changes. Compare a direct route, a detour and a trapped duck. Keep movement on the host and use the existing pose renderer on both clients. Reject paths through dry cells and solids. A fully drained pond needs a safe outcome too. Test that an animal can rest on exposed ground until water returns.
3. **Check discovery and ownership.** For F86 and F87, let the host decide habitat, sightings and bite timing. Render a small school as a group to limit actor cost. Keep fish inventory changes in the existing reel action. Independent per-fish saves would add tracking cost without helping the proposed trip.
4. **Prove persistence.** For F88 and F89, rebuild habitat from water and terrain where possible. Decide how to identify a player-built inlet before awarding journal credit. Reopen an earlier disposable world, reconnect in reverse order and verify edits, catches, pins and village services. Document any required save or protocol change before implementation.

**Review point.** Check frame pacing on a second machine before raising population limits. Breeding, permanent fish identities and terrain generation changes remain outside this delivery. The next player test should ask whether a newcomer can find a productive bend and explain why the inlet works without being given coordinates.

## Natural outlets and living mobs merged

On 2026-12-28 [#155](https://github.com/Vimtoooo/cairloam/pull/155) brought [natural outlets](specs/39-natural-flow.md) to main at `40dd1eb`. [#156](https://github.com/Vimtoooo/cairloam/pull/156) followed with [animated mobs](specs/40-living-mobs.md) at `b1cd3f6`. The combined desktop and shared checks passed. The earlier proposals below retain their original acceptance criteria.

## F80 through F84 merged

The owner approved the five [river expedition features](specs/38-river-expeditions.md). Passenger travel, fishing, wrecks, freight and ferries landed in order through PR #154. See [shared state](adr/0019-river-expeditions.md) for compatibility and reconnect rules.

## F79 shallow-water skiff merged

[PR #149](https://github.com/Vimtoooo/cairloam/pull/149) merged at `ea38e74` and passed verification. Keep the [generator 23 route survey](specs/37-skiff.md) as the original baseline.

## World variety and sticks merged

On 2026-12-28 the owner requested more varied terrain and wildlife and a stick crafting step. [V-AC1 through V-AC3](specs/36-variety.md) cover starting locations, habitats and crafting. [PR #148](https://github.com/Vimtoooo/cairloam/pull/148) merged at `6f2410d` and passed verification.

## Water and rivers merged

[PR #147](https://github.com/Vimtoooo/cairloam/pull/147) merged at `38a8c97` on 2026-12-28. The [water overhaul](specs/35-water.md) precedes boating because current strength, channel depth and safe landings determine which routes are playable. The [water decision record](adr/0017-water.md) separates permanent sources from river supply.

1. **Collect and build.** Craft a bucket, pour at height, renew a source and check the eight-step slope. W-AC1–3 and W-AC8–9 cover upgrades and competing pickups.
2. **Shape a river.** Follow a seeded river to a lake. Divert it with a dam, check the hollow and restore a long canal. Use W-AC4–7.
3. **Read the current.** Compare animation and actual drift at a bend, a pool and a waterfall. See W-AC10 and the [rendered measurements](specs/35-water.md#rendering-and-performance).

## River expeditions proposal

**Merged through #154.** The 2026-12-27 proposal became the F79 skiff and F80 through F84. The following rows preserve the original scope and acceptance goals. See the [play guide and checks](specs/38-river-expeditions.md) for the implemented controls.

**The trip.** Launch a wooden skiff, follow the current to a stranded barge and bring a recovered bell back to shore. Hang it at a landing you built. When a friend arrives by boat, hear the bell from your workshop. A solo player can complete the trip without combat or a second seat.

[Waterways](specs/16-waterways.md) introduced eastward drift. [Terrain-driven rivers](specs/35-water.md) now follow bends and drops. [Frontier wildlife](specs/32-frontier.md) offers fish at an otter pool. [Quarry expeditions](specs/34-quarry.md) added carts and a village loading deck. The deck sits in a village lane and may be far from water. Let players pick the shoreline and connect it to the village themselves.

### A. Travel together

| Feature | Player experience | First acceptance check |
|---|---|---|
| F79 · Shallow-water skiff | Craft a skiff from planks at a bench. Use it on open water to launch, use the hull to board, steer with movement controls and crouch to step ashore. Recover an empty hull with crouch and use. | F79-AC1. Launch, drift downstream, paddle upstream and land on a clear bank. A blocked launch spends nothing. Exit and reload with exactly one skiff in the world or pack. |
| F80 · A second seat | Invite another player aboard. The first rider steers. A passenger can take the helm when the pilot leaves. | F80-AC1. Race two boarding attempts, disconnect the pilot midstream and reconnect in reverse order. Only one rider steers at a time. Neither player appears underwater or inside a bank. |

### B. Reasons to stop

| Feature | Player experience | First acceptance check |
|---|---|---|
| F81 · Rod fishing | Cast with use from shore or a stopped boat. Read a bobber dip and a sound cue, then use again to reel in a fen fish. Otter dives reveal good pools. Keep the seed trade. | F81-AC1. Reel early, on time and with a full pack. Award at most one fish per bite. A failed catch leaves no invisible line or duplicate reward after reconnect. |
| F82 · Stranded barges | Follow broken posts on a river bend to a grounded cargo boat. Search above and below water for a salvage chest holding a brass bell and supplies. | F82-AC1. On two seeds, reach the chest without blocking the channel or breaking protected terrain. Two simultaneous claims yield one bell. Reload with the chest still looted. Older worlds keep their terrain. |

### C. Build a working waterfront

| Feature | Player experience | First acceptance check |
|---|---|---|
| F83 · Freight landing | Fit a box in the passenger seat for one stack of stone, copper or cobalt. Moor beside a player-built pier and transfer the stack to an empty rail cart. | F83-AC1. An occupied seat rejects a box. A full cart leaves cargo aboard. Disconnect during transfer, reconnect and count the original quantity across boat, cart and storage. |
| F84 · Ferry routes and arrival bells | Pair two shoreline landings on the map. Show the destination and bearing while piloting. Hang a salvaged bell to signal arrivals and light a station lamp. Offer a craftable bell for older worlds. | F84-AC1. Sail the route manually in both directions. Trigger one signal per arrival, including after a reload while moored. Removing one landing clears the stale destination without damaging nearby builds. |

### First playable test

1. Use disposable worlds with seeds 41027 and 7. Check the lake near X 16, Z -32 and [generator 22 lower reaches](specs/35-water.md#generator-22-route-samples) separately. Use the former Z 29 river only in older worlds. Verify water depth, turns, bridge clearance and safe banks before choosing a route. Do not assume a connected lake and river.
2. In F79, place a skiff under a low roof, against a bank and on clear water. Verify that the two blocked attempts preserve the selected item. Before boarding, build a low wall around the landing so there is no safe spot to disembark. A failed exit keeps the rider aboard and explains why. Mine a gap from the boat or have a second player clear one and try again.
3. Break and rebuild a short section of bank. Save afloat, reopen and reach land. Recover the skiff once. Test a second pickup request against the same hull. In shared play, have both players try to board the single seat. The host must accept only one. F80 adds passenger travel.
4. Compare the same short journey on foot, swimming and paddling. Record travel time, collisions, stuck exits and whether a new player could launch and return without instructions. Fix steering and recovery before adding cargo.

**Dependencies.** F80 and F81 build on F79. F82 can be explored separately after the route survey. F83 depends on F80 seat ownership and the existing rail rules. F84 uses F82 bells and F83 landings. Keep fishing and salvage optional for basic travel. Use existing primary and use bindings, preserve selected-item and offhand priority, and keep player-built shores intact. Only introduce a new generator for new terrain placement. Check save and client compatibility before assigning version numbers.

**Other candidates.** For a building wave, add a second tree species with distinct planks, doors and stairs. Verify that mixed woods still make the same workbench. For a combat wave, give the shortbow a drawn shot, recoverable arrows and practice targets. Test wall occlusion, arrow recovery and disabled PvP. These remain independent alternatives.

## Delivery history

**Controls, combat and crafting** merged in order and passed [verification on main](specs/33-play-controls.md#verification-on-main). [F68 / #133](https://github.com/Vimtoooo/cairloam/pull/133), [F69 / #134](https://github.com/Vimtoooo/cairloam/pull/134), [F70 / #135](https://github.com/Vimtoooo/cairloam/pull/135), [F71 / #136](https://github.com/Vimtoooo/cairloam/pull/136), [F72 / #137](https://github.com/Vimtoooo/cairloam/pull/137). See the [implementation notes and checks](specs/33-play-controls.md#combined-verification).

**[Stage F](#stage-f) closed on 2026-12-21.** All ten features merged and the owner verified both playtest fixes. The [Stage G garden group](#stage-g-proposal) passed [review checks](specs/30-stage-g-gardens.md#pr-123-review-fixes-on-2026-12-21) and merged in [PR #123](https://github.com/Vimtoooo/cairloam/pull/123) on 2026-12-21.

**Earlier work.** [Stage E](#stage-e) merged. The [HUD and crafting follow-up](specs/26-survival-hud.md) merged. [Expedition planning](specs/28-expedition-planning.md) merged. PRs #71 through #74 merged [Stage C](specs/22-world-expansion.md) on 2026-12-15. F9 and F2 merged in PRs #57 through #59. PR #64 completed F1 integration after #60. PRs #65 through #70 completed [Stage B survival](specs/21-survival.md).

**Stabilization merged in PR #56.** The [handoff](state.md#stabilization-handoff) tracks audio, mining, swimming, survival, first-time testing and performance. Automated checks passed. Collect first-time player and listening evidence before tuning the next iteration. The [frame and memory comparison](benchmarks/expedition-stability.md) records limitations.

**Merged on 2026-12-13.** [Material sounds](specs/13-material-sounds.md), [ambience](specs/14-ambience.md), [continuous mining](specs/15-progressive-mining.md), [waterways](specs/16-waterways.md), [rain](specs/17-rain.md) and [food](specs/18-food.md) reached main in PRs #48 through #54. The merged tree at `d9a2fa6` matches the tested feature branch at `9e71a50`.

The first playable milestone is one complete trip. A player starts a seeded world, walks across a chunk boundary, mines a resource, crafts and places a block, then quits and finds the same block and inventory on return. Use this trip as the first integration demo and as a regression scenario through release.

**Pixel art.** PR #47 brought all [seven stages](specs/12-pixel-art.md) from PRs #40 through #46 and [smoother sprint-jump motion](specs/12-pixel-art.md#sprint-jump-motion) to main.

**Expedition features.** [Copper and cobalt, alder groves, woodcraft, highland terraces and night watch](specs/11-expeditions.md) merged into their feature bases in PRs #35 through #39. PR #40 brought the combined expedition changes to main.

**Settings.** [Independent preference recovery](specs/10-home-screen.md#settings-recovery) merged in PR #33. Players keep their valid display or mouse preference when the other value is invalid.

**World picker.** [Recovery from unreadable metadata](specs/10-home-screen.md#world-picker-recovery) merged in PR #32 for Singleplayer and Host a world.

**World creation.** [Seed guidance and recovery](specs/10-home-screen.md#world-seeds) merged in PR #31. Both creation menus explain the blank seed field. Pause to see the seed in either mode.

**Field pack usability.** The [ingredient preview](specs/09-field-pack.md#ingredient-preview) merged in PR #30. First-time usability still needs a player.

**Lighting performance.** [Day and night](specs/02-exploration.md#day-and-night) and [torchlight](specs/02-exploration.md#torchlight) merged in PRs #26 and #27. The [sustained edit checks](specs/02-exploration.md#sustained-lighting-edits) and shared terrain scan merged in PR #28. Human visibility and recipe balance remain open.

**Underground terrain.** Player characters and seeded landscapes merged in PRs #22 and #23. [Stone and foundation](specs/04-block-interactions.md#stone-and-foundation) merged in PR #24. Solo and shared checks found a solid floor and recoverable stone.

**Phase 2 follow-up.** The [ridgeglass discovery](specs/03-ridge-survival.md) and [workbench balance](specs/07-craft-and-harvest.md) sessions still await human observations.

**B1 · Build with the terrain.** Merged. Mine available materials, select a stack and place blocks under the world, tool and occupancy rules. See the [specification and checks](specs/04-block-interactions.md).

## Stage B survival

**Owner direction on 2026-12-14.** F3 uses a dedicated campfire for cooking gathered ingredients. The owner clarified that F4 should let players hunt passive animals, gather meat and eat it. This supersedes the earlier proposal for non-harmful gathering. Implementation approved in six feature PRs. PRs #65 through #70 merged on 2026-12-14. Gameplay balance and discovery still need player feedback. Tuning remains provisional.

### F3 food production

1. **F3-AC1 · Forage and eat.** Gather berries in open ground and mushrooms under trees. Use G to eat the selected food, keeping two-leaf greens as the fallback when no edible item is selected. Keep the existing six-point food cap and drain rate. Verify that a full player spends nothing and a full pack leaves the harvest available. Keep food out of ordinary block placement.
2. **F3-AC2 · Grow a crop.** Plant one wild seed on soil with space above. Show sprout, growing and ripe stages. Advance once per active world tick, including outside visible chunks. Save mid-growth and verify the remaining time after reopening. A ripe harvest yields grain and a replacement seed exactly once. A failed harvest preserves the plant.
3. **F3-AC3 · Cook at camp.** Craft and place a campfire from local wood and stone. Open it to preview a grain and mushroom meal. Consume ingredients only when the player takes the cooked result. Reject insufficient supplies, a missing station or an output that cannot fit. Start with immediate cooking and defer fuel and queues.

### F4 passive animals and hunting

4. **F4-AC1 · Roam.** Start with one original meadow species. It wanders on dry ground, avoids solid barriers and flees when threatened. Keep the [ridge grazer](specs/03-ridge-survival.md) and its patrol separate. Add fence-specific checks when F7 supplies fences.
5. **F4-AC2 · Hunt and gather.** A successful hunt yields raw meat. If two players claim the same animal, the host resolves one defeat and one reward. Preserve uncollected meat when the pack is full. Save animal identity, remaining population and recovery timers so reconnecting cannot duplicate rewards.
6. **F4-AC3 · Eat the catch.** Use the F3 food action for meat and the campfire to cook it. Propose a smaller benefit from raw meat and a larger benefit from cooked meat. Compare the time and food gained from hunting, farming and [greens](specs/18-food.md) before tuning.

### Stage B verification

Record first-time hunger observations on the existing route before comparing new sources. Test solo pause, an empty host, two active seats, reverse-order reconnects, replayed actions, interrupted saves and pre-Stage B worlds. Keep the host responsible for shared growth, animal state and awards. The six merges reproduced the tested meals tree.

## Survival and inventory follow-up

PR #106 merged after Stage E at `dc4376d`. [HUD1, HUD2, MOVE1 and CRAFT1–2](specs/26-survival-hud.md) cover the hidden-by-default F3 readout, heart and food meters, J journal, inventory transfers and Shift crafting. Keep this independent of the proposed features below.

**Held mining follow-up (merged in [#144](https://github.com/Vimtoooo/cairloam/pull/144)).** [F68-AC4](specs/33-play-controls.md#held-mining-follow-up) keeps a primary hold active across gaps in reach. Only continuous contact with the current block counts toward breaking it.

## Quarry expeditions

F73 through F78 merged in order and passed [verification on main](specs/34-quarry.md#verification-on-main). The recommended first trip starts at a village smith, follows a survey map to an abandoned quarry and ends with the player hauling ore home. Keep the first trip playable without hostile encounters.

| Proposal | Player experience | First check |
|---|---|---|
| F73 · Survey maps ([#138](https://github.com/Vimtoooo/cairloam/pull/138), merged) | Trade with a smith for a sketch showing a landmark and a promising shaft. Discover the exact entrance by exploring. | Follow the sketch on two seeds. Both routes reach an accessible entrance. A returning player keeps discovery credit. |
| F74 · Cave habitats ([#139](https://github.com/Vimtoooo/cairloam/pull/139), merged) | Find a flooded limestone gallery or a glowing crystal seam below a quarry. Read mineral streaks to decide where to dig. | Follow clues to a deposit and return without digging through an unbreakable barrier. Preserve excavations after reload. |
| F75 · Freight carts ([#140](https://github.com/Vimtoooo/cairloam/pull/140), merged) | Lay rails and push a small ore cart uphill to a loading platform. Use the existing hopper network to unload it. | A full cabinet stops unloading. Reconnect two players during transfer and count every item once. |
| F76 · Switches and gates ([#141](https://github.com/Vimtoooo/cairloam/pull/141), merged) | Connect a lever or pressure plate to a lamp, track junction or gate. Build a station that signals when a cart arrives. | Switch a junction before a cart arrives. Save and resume with the same route and cargo. |
| F77 · Smithing choices ([#142](https://github.com/Vimtoooo/cairloam/pull/142), merged) | Use recovered minerals for one visible tool improvement. Choose longer life or faster mining. | Compare two picks on identical stone. Repair and trade each one without losing its improvement. |
| F78 · Settlement projects ([#143](https://github.com/Vimtoooo/cairloam/pull/143), merged) | Supply the village with planks, stone and bars to rebuild a loading dock. Residents use the completed structure. | Two players contribute the final delivery. Build one dock without overwriting player construction. |

**Combined review.** The [quarry specification](specs/34-quarry.md) covers the six changes, a two-player playtest and the automated results. Start with the map and return with ore before assessing the value of freight and upgrades.

## Controls history

On 2026-12-22 the owner requested [F68–F71](specs/33-play-controls.md) for later implementation. Consolidate attack and use, introduce mob HP and persistent drops, make tools selectable hotbar items and migrate custom bindings safely. The owner approved F68 through F72 in five separate PRs. F72 reviews soil costs and makes the first bench from four planks.

## Stage H proposal

On 2026-12-22 the owner suggested more generated structures and at least ten new creatures, split evenly between peaceful and hostile species. The owner approved all four groups on 2026-12-22. See the [checks](specs/32-frontier.md). The owner authorized merging [H1](https://github.com/Vimtoooo/cairloam/pull/129), [H2](https://github.com/Vimtoooo/cairloam/pull/130), [H3](https://github.com/Vimtoooo/cairloam/pull/131) and [H4](https://github.com/Vimtoooo/cairloam/pull/132) in order after [the playtest changes](specs/32-frontier.md#playtest-follow-up-on-2026-12-22).

**First trip.** Follow a broken road to a working hamlet. Trade surplus grain for a clue to a flooded vault. Use a rope ladder and drain a chamber to recover a missing pump part. Return it to reopen the village dye workshop and unlock a cloth pattern for home. Revisit after a restart to see the repaired pump and stocked workshop.

| Group | Proposed features | First playable check |
|---|---|---|
| H1 · Settlements | F57 Modular villages with paths, farms, bridges and workshops shaped by terrain. F58 Residents with occupations, daily routines and limited barter stock. F59 Delivery requests using farm and furnace output. | Compare two seeds. Follow a traversable path to a trader. Compete for the last offer from both seats. Charge and reward only the successful player. |
| H2 · Underground expeditions | F60 Branching dungeons with flooded vaults, abandoned quarries and optional side rooms. F61 Spears, shortbows and visible attack warnings. F62 Distinct site rewards and permanent repairs. | Enter a vault, find a safe way out, return with a pump part and restore a workshop once. Keep a route through the puzzle with hostile encounters disabled. |
| H3 · Peaceful wildlife | F63 Five new peaceful species. F64 Shearing, pollination, pack transport, fishing clues and weaving. | Load a pack animal, cross a region boundary, reconnect and recover the same cargo. Harvest wool again only after regrowth. |
| H4 · Hostile wildlife | F65 Five new hostile species. F66 Habitat, light and time rules with local population limits. F67 Field journal observations and defensive tips. | Avoid or defeat each threat using a readable cue. Test reduced motion, muted audio, safe respawns, threat settings and two players approaching the same encounter. |

| Peaceful species | Interaction | Hostile species | Warning and response |
|---|---|---|---|
| Moss ram | Shear wool for rugs and banners. | Shale burrower | Watch moving gravel and step onto solid stone. |
| Orchard bee | Plant flowers near squash for pollination. | Thorn spitter | Watch its buds open and block the volley with a shield. |
| Fen otter | Follow dives to productive fishing pools. | Mire lurker | Watch ripples and move onto a raised walkway. |
| Hill yak | Fit panniers to haul expedition supplies. | Vault sentinel | Sidestep its glowing charge to expose a weak spot. |
| Lantern finch | Follow dusk calls and visible circling to sheltered cave mouths. | Ashwing | Take cover when its shadow tightens before a dive. |

Keep residents separate from the ten species. Use seed-based layouts in new worlds, preserve existing terrain and player builds, and keep discoveries private until shared. Reconnect and reopen with both seats in reverse order to check loot, deliveries, animal cargo and village repairs. Measure frame time and save growth in populated areas before increasing density.

## Stage G proposal

**Farming, automation and settlement development.** On 2026-12-21 the owner asked to record these ideas for the next planning session. The proposed goal is to let players prepare a working settlement, leave on an expedition and come home to useful supplies. The owner approved F47–F49 on 2026-12-21. The owner approved [F50–F56](specs/31-settlement.md) on 2026-12-21 in three stacked PRs. G2 (F50–F52), G3 (F53–F55) and G4 (F56) merged in order on 2026-12-22 in PRs #125, #126 and #127. See the [garden specification](specs/30-stage-g-gardens.md).

Start with the [existing crops, campfire and wildlife](specs/21-survival.md) and [Stage E farming, furnaces and personal progression](specs/25-stage-e.md). Grain, marsh beans, hill roots, irrigation and garden stew already work. Preserve existing gardens and recipes when adding new options.

| Feature | Example player check |
|---|---|
| F47 Farming and crop growth · merged | Grow a new crop beside grain. Reopen mid-growth and harvest each plant once. |
| F48 Soil hydration and irrigation · merged | Show which plots receive water. Dam a channel and verify the soil indicator and growth rate change together. Dry plots still grow. |
| F49 Expanded cooking and food recipes · merged | Discover a new campfire meal using the harvest. A full pack leaves the ingredients intact. |
| F50 Animal domestication and breeding · merged | Feed and breed a pair of animals. Reload and find the same parents and one offspring. |
| F51 Item transfer hoppers · merged | Move supplies between cabinets. Fill the destination and check that the source retains the next item. |
| F52 Automated furnaces · merged | Feed ore and fuel through hoppers and collect the output. Reopen during smelting and verify one charge and one result per job. |
| F53 Item sorting and storage filters · merged | Route ore and produce to separate cabinets. A full cabinet must not send items into the wrong one. |
| F54 Mechanical power generation · merged | Connect a generator to a machine. Disconnect it and verify that work stops without losing progress. |
| F55 Powered resource processing · merged | Process a batch using mechanical power. Restore power after an interruption and collect the batch once. |
| F56 Settlement progression and production objectives · merged | Track a production goal in the journal. Reconnect and verify that the same delivery cannot earn credit twice. |

**Proposed expedition demo.** Plant an irrigated garden, cook provisions and load a production line with a counted batch of ore and fuel. Travel beyond sight of camp to the cistern and return. Compare finished goods, remaining supplies and work in progress with the starting batch. Reload and repeat the count with a second player collecting output. No items should disappear or duplicate.

**Planning decisions.** The first group uses running-world time for unloaded crops. The merged settlement implementation credits successful deliveries to both players. The [decision record](adr/0015-settlement.md) remains proposed. The [other candidate directions](#from-the-first-trip-to-release) include broader fluid simulation, additional dimensions and public hosting.

## Stage F

Proposed 2026-12-19 after the owner's survival and inventory playtest. The [HUD and crafting follow-up](specs/26-survival-hud.md) is a separate change. The owner approved [F37 through F39](specs/27-survival-accessibility.md) on 2026-12-19. PRs #107 through #109 merged at `c28685c`. On 2026-12-19 the owner approved [F40 through F42](specs/28-expedition-planning.md) as separate PRs. PRs #110 through #112 merged in order at `7c1fc51`. The owner approved [F43 through F46](specs/29-trail-and-restoration.md) on 2026-12-19 in four PRs. PRs #114 through #117 merged in order at `5a94f64`.

**Owner acceptance on 2026-12-21.** The owner completed the expedition objectives, then reported getting stuck on beds and hitting the cabinet name limit. After [PR #120](https://github.com/Vimtoooo/cairloam/pull/120) merged, the owner verified crouching and jumping on beds and naming a cabinet `Expedition supplies`, then approved closure. See [F27-AC3 and F35-AC3](specs/25-stage-e.md) and the [scripted expedition results](benchmarks/stage-f-expedition.md).

**Goal.** A player starts a trip, understands danger, recovers from a mistake, and finds the way home with the corner details off. Keep each aid optional and avoid permanent text over the world.

### First group · Understand and recover

| Order | Player outcome | First acceptance check |
|---|---|---|
| F37 · Recover health | Make high hunger useful after a fight. Recover one heart after 20 active seconds without damage at five or six food, costing one food. Hunger Off waives both threshold and cost. | F37-AC1. At two hearts and five food, wait 1,199 ticks and verify no gain. Tick 1,200 restores exactly one heart and spends one food. Damage restarts the wait. At full health, four food or below, or during a sleep time jump, grant nothing. Keep partial timers by seat through reconnect. |
| F38 · Read danger | Briefly mark the source of a hit with a directional cue or a distinct hunger or lightning symbol. A low-food prompt shows the Eat key and what the selected meal restores. | F38-AC1. With F3 off distinguish starvation, a prowler strike and a blocked hit. Never imply HP loss when armor absorbs a hit. Verify reduced motion, muted audio and no color-only warning. |
| F39 · Customize controls | Rebind gameplay keys across movement, belt, inventory and map contexts. Offer icon size and optional numeric health and food. | F39-AC1. Resolve a conflicting key, restart, then restore defaults. Verify typing in a cabinet, search or map never fires an action. Each device keeps its own layout. |

**First playable review.** Start injured on the ridge. Reach a safe spot, eat, recover and continue without opening diagnostics. Repeat in both seats with one player still taking hits. Confirm no timer gain from offline wall time.

### Second group · Plan an expedition

| Order | Player outcome | First acceptance check |
|---|---|---|
| F40 · Track one journal goal | Let a player select a next step, see a short contextual hint and dismiss it. Link discovered objectives to the relevant recipe or known pin. | F40-AC1. Track first smelt, follow the furnace recipe and collect the output. Clear the hint only for that player. Never expose an undiscovered site. |
| F41 · Crafting shopping list | Pick a target quantity and see materials owned, staged and missing, with separate station and fuel requirements. Build on ingredient discovery and Shift crafting. | F41-AC1. Request three windows with one glass in the grid. Count it once. Show the remaining sand and planks and valid glass-making options without spending anything. |
| F42 · Find supplies at camp | Search named, visited cabinets and highlight the correct page on opening. Show last-seen stock until the player opens the box again. | F42-AC1. Find clay on page two. A teammate withdraws it. Reopening refreshes the result and cannot award stale items. Never reveal unopened caches or allow remote withdrawals. |

**Second playable review.** Track a furnishing, gather supplies, craft it, and find the remaining materials in a labeled cabinet. Check that all three features disappear cleanly when dismissed.

### Third group · Make the trip worthwhile

| Order | Player outcome | First acceptance check |
|---|---|---|
| F43 · Homeward compass | Point a crafted compass at a bound bed, a chosen discovered pin or a private death cache. Keep coordinates optional. | F43-AC1. Cross a region boundary and return without F3. Break the bed or empty the cache and clear the stale target. Only explicit pin sharing can reveal another seat's marker. |
| F44 · Trail equipment | Place recoverable rope ladders down cliff faces and across cistern entrances. Give Windscar and underground trips a safer route back. | F44-AC1. Climb a rope across a chunk edge, reconnect midway and recover each segment once. Reject missing anchors and removal beneath another climber. |
| F45 · Active defense | Add a timed shield guard with visible recovery and a short shove to escape a rush. Keep lighting and avoidance useful. | F45-AC1. Block a warned frontal rush, miss a late block and verify a single durability debit. A guard must never prevent hunger or storm damage. |
| F46 · Landmark restoration | Repair a ridge observatory using a glazed tile, a cobalt bar and glass. Completing it reveals bearings between already discovered sites and adds an original camp decoration. | F46-AC1. Interrupt the last repair and reconnect B first. Publish one repair and one reward, preserve private surveys and keep pre-existing structures and player edits intact. |

**Third playable review.** In a disposable world, prepare at camp, descend a cistern, evade a prowler, restore a landmark and navigate home. Recheck frame times, memory, save growth and shared snapshot traffic with a populated camp. Keep broader automation and new dimensions separate until this loop plays well.

## Stage E

On 2026-12-16 the owner approved all ten features in [the implementation plan](specs/25-stage-e.md). The [state design](adr/0010-stage-e-state.md) is proposed. All ten features merged in order on 2026-12-19 in PRs #96 through #105. See [current state](state.md) for verification and remaining playtests.

| Group | Implementation order | Playable check |
|---|---|---|
| E1 Survival foundations | F27 beds, F28 furnaces, F29 tools, F30 armor | Bind separate beds, sleep together, refine ore and equip gear. |
| E2 World expansion | F31 biomes, F32 structures, F33 creatures, difficulty presets and custom world rules | Explore a new region, find a ruin, meet wildlife and recover after danger. |
| E3 Long-term progression | F34 farming, F35 decoration, F36 achievements | Irrigate a garden, furnish camp and reopen a personal journal. |

## Stage D quality of life

On 2026-12-15 the owner prioritized a right-side recipe browser, instant names, a larger inventory, a simpler chest and visible stack movement and splitting. The owner approved all ten features, the 36-slot pack and expandable chest pages. Implementation is tracked in the [Stage D specification](specs/23-quality-of-life.md). The owner approved PRs #76 through #86 on 2026-12-16. All merged in order. On 2026-12-16 the owner approved [F20 through F26](specs/24-inventory-actions.md). PRs #87 through #93 merged in numerical order.

**Merged order.** F16, F17, F18, F10, F11, F12, F19, F13, F14, F15. The new inventory and chest work comes first so the recipe browser and tooltips can reuse the same slot layout and pointer behavior. Existing IDs remain stable.

### F16 - Larger player inventory

The [field bag](../prototypes/libgdx/FieldBag.java) now has three rows of nine reserve slots plus the existing hotbar, for 36 slots total. Keep the stack limit at 32 to isolate the capacity change.

- **F16-AC1.** Open the pack. Show a compact, quiet panel with original pixel icons, legible bottom-right counts, a clear selected slot and a small gap above the hotbar. Keep the hotbar in the same position when a chest or crafting station opens. Reserve room on the right for F10. Check small windows, resizing and keyboard focus.
- **F16-AC2.** Load old solo and shared saves with all 18 slots occupied. Preserve the hotbar, active selection, original reserve order, quantities and tool condition. Start the extra 18 slots empty. Version the inventory encoding in saves and network messages together. Refuse incompatible clients before inventory data is read. Reopen with both seats in reverse order.
- **F16-AC3.** Fill the last new slot, then attempt to mine or craft with no room. Preserve ingredients, terrain and tool wear. Recheck old overflow recovery in the [pack tests](../tests/FieldBagCheck.java).

### F17 - Pick up, drag and split stacks

[Implementation draft](specs/23-quality-of-life.md) available for review.

[Stack pickup](../prototypes/libgdx/PlayerPack.java) replaces the old brush and active-slot swap. Use one interaction model for real item slots. Preserve [manual crafting](specs/09-field-pack.md) with clearly marked pattern previews.

| Action | Expected behavior |
|---|---|
| Left-click a stack | Immediately lift the entire stack. Its slot appears empty. The icon and count follow the pointer until placed. |
| Left-click a destination or drag and release over it | Place into an empty slot, merge matching items up to 32 or swap with a different stack. Keep any remainder or displaced stack on the pointer. A release on the original slot after a simple click leaves the stack held. |
| Right-click a stack with an empty pointer | Pick up half rounded up. Picking up from seven leaves three and holds four. |
| Right-click while holding items | Place one in an empty or matching slot. A full or incompatible target changes nothing. |
| Click outside or cancel | Never silently discard items. An outside click keeps the stack held. Esc cancels the held move before closing the panel. |

- **F17-AC1.** Move seven items using both click-to-pick and press-drag-release. Repeat with a half stack, place one, then merge into a stack of 31. Check the exact pointer and slot counts after each action. Verify a drag never also triggers a second click or a world action.
- **F17-AC2.** Manual cells hold real stacks. Use the same pickup, placement and split controls as the pack. Click the separate result slot to craft once and pick up the output. Recipe browser previews remain free to inspect. See the [2026-12-16 follow-up](specs/23-quality-of-life.md#inventory-follow-up).
- **F17-AC3.** Test Esc, panel close, focus loss, death, disconnect, save and interrupted publication while holding a stack. Preserve completed placements. Return the remainder once to its source or another valid slot. If space runs out, persist a recoverable held stack for that player. Never silently delete, duplicate or drop it. Verify the total across pack, chest and pointer before and after recovery.

### F18 - Chest layout and shared transfers

[Implementation draft](specs/23-quality-of-life.md) available for review.

[Storage](../prototypes/libgdx/TripWorld.java) retains aggregate totals and records ordered slots. The chest shows a 3 by 9 grid above the player inventory, with the same controls and spacing. Allow more pages as needed so existing capacity is preserved. Hide page controls when one page suffices. Keep crafting controls out of the chest view.

- **F18-AC1.** Give each stack a stable slot. Move, split, merge and swap within the chest and across both grids. Close and reopen to verify order and quantities. Holding a stack must survive changing pages. A full target must leave the excess on the pointer.
- **F18-AC2.** Open a legacy chest holding 865 soil and another material. Preserve all 865 across 27 full stacks and one partial stack, plus the other material. Convert large totals without allocating an unbounded array. Repeat after interruption and reopening. Keep loose piles separate from chest migration.
- **F18-AC3.** Extend the [shared storage checks](specs/08-shared-worlds.md). The host validates the seat, chest identity, reach, slot contents and operation sequence. Two players picking up the last stack must receive exactly one stack between them. Reconcile rejected moves immediately. Disconnect the holder, replace an empty chest and replay a stale request. Verify neither seat loses items or changes the replacement chest.

### F19 - Optional inventory shortcuts

[Implementation draft](specs/23-quality-of-life.md) available for review.

- **F19-AC1.** With an empty pointer, Shift-click to transfer between chest and pack, or between reserve and hotbar when no chest is open. Fill matching stacks first and leave excess in the source. Hover and press 1 through 9 to swap with that hotbar slot. Suppress shortcuts in text fields.
- **F19-AC2.** Offer a compact controls hint and keyboard equivalents for pickup, split, place and cancel. Verify a new player can move seven items, store three and keep four without reading a guide.

**Follow-up, 2026-12-16.** The owner promoted these experiments to [inventory actions](specs/24-inventory-actions.md). Review protected positions, sorting, collection, drag distribution, quick deposit, favorites and ingredient uses together.

### F10 - Visual recipe browser

[Implementation draft](specs/23-quality-of-life.md) available for review.

[PlayerPack](../prototypes/libgdx/PlayerPack.java) replaces station-specific text pages with a scrollable right-hand grid. Keep the inventory on the left and the selected recipe in the middle.

- **F10-AC1.** Open the pack in a new expedition. Browse all recipes supported by the world and mode, grouped by building, materials, tools and food. Show the output icon and quantity using [Cairloam item art](../prototypes/libgdx/ItemArt.java). Distinguish equipment upgrades and repairs even when their recipe has no material output. Keep alternate ways to make the same item accessible.
- **F10-AC2.** From the hand grid, select a window and inspect the required bench, ingredients and owned counts. Inspect glass and see the campfire requirement. At the wrong station, show the requirement and disable crafting. Never copy a three-wide pattern into a two-wide grid.
- **F10-AC3.** At the right station, selecting a pattern previews it. Taking the result consumes ingredients once. Preserve manual patterns, full-pack rejection, tool wear and host validation. Keep older worlds and solo-only recipes within their existing rules. Verify the [marker journey](../tests/TrailMarkerDesktopCheck.java) by recipe identity instead of page number.

### F11 - Instant item names

[Implementation draft](specs/23-quality-of-life.md) available for review.

- **F11-AC1.** Hover over a pack, belt, storage, equipment, recipe, ingredient, grid or result icon. Show its name beside the pointer on the first rendered frame. Moving to a different item updates the name immediately. Empty space and closing the panel clear it.
- **F11-AC2.** Show the same detail on keyboard focus. At small and large window sizes, keep the tooltip inside the viewport and clear of the hovered icon. Check quantity, missing counts and tool condition where relevant. Reuse the existing [ingredient preview](specs/09-field-pack.md#ingredient-preview). Test via [PixelCheck](../tests/PixelCheck.java) and [PackDesktopCheck](../tests/PackDesktopCheck.java).

### F12 - Recipe discovery

[Implementation draft](specs/23-quality-of-life.md) available for review.

- **F12-AC1.** Search by name or ingredient, select a category or filter to craftable recipes. Show how to obtain a selected item and what uses it. Follow sand to glass to a window, then go back without losing the search or scroll position.
- **F12-AC2.** Clear a search with no matches. Verify the full list returns. Typing in search must not move the player or trigger shortcuts. Recompute availability after a craft or shared inventory update. Browsing must never send a craft request.

### F13 - World details and rename

[Implementation draft](specs/23-quality-of-life.md) available for review.

- **F13-AC1.** Add Manage beside each eligible solo and locally hosted world in the [picker](../prototypes/libgdx/HomeDesktop.java). Show name, seed, mode and last played. Rename one of two same-name worlds through [WorldLibrary](../prototypes/libgdx/WorldLibrary.java) by updating its metadata atomically. Reopen and verify Continue, progress, waypoints and the other world are unchanged.
- **F13-AC2.** Reject blank names and report failed writes without losing the original. Keep seed, generator, mode and folder identity fixed. Show why guests, active sessions, legacy loose files or damaged entries cannot be edited. Review further editable fields with the owner before expanding scope.

### F14 - Recoverable world deletion

[Implementation draft](specs/23-quality-of-life.md) available for review.

- **F14-AC1.** Select Delete, show the exact name, mode and seed, and default to Cancel. Confirming moves only that managed world into a recoverable trash area. Remove stale Continue references. Restore and verify both seat inventories, terrain and maps. Permanent purge is outside this proposal.
- **F14-AC2.** Use disposable worlds only. Simulate a lock, interrupted move, invalid path and restore collision. Refuse links and paths outside managed storage. Preserve existing worlds and offer recovery without overwriting another entry. Cover the [home checks](../prototypes/libgdx/check_home.py).

### F15 - Volume controls

[Implementation draft](specs/23-quality-of-life.md) available for review.

- **F15-AC1.** [Settings > Audio](specs/19-player-settings.md#audio-and-recovery) provides labeled sliders, numeric percentages, mute and keyboard adjustment for master, effects and ambience. Reuse existing preference keys, local gain rules and category reset.
- **F15-AC2.** From the title and both pause menus, compare rainfall and footsteps while adjusting volume. Muting ambience should leave effects audible. Master mute silences both. Verify restart, missing audio hardware, failed settings writes and unchanged guest volume using [audio checks](../tests/MaterialAudioCheck.java) and a listening session.

## Future feature proposals

The 2026-12-13 proposals below have merged. Use their checks for regression and playtesting. Keep feature PRs separate and follow the [merge rule](../AGENTS.md#delivery-loop).

| Stage | ID and feature | Proposed first check |
|---|---|---|
| A · Polish | [F9 · Player settings](specs/19-player-settings.md) | Merged with camera, motion, HUD and audio controls. Open Settings from the title or either pause menu, change local preferences and resume the same session. |
| A · Polish | [F1 · Mining depth](specs/20-mining-depth.md) | Verified face cracks, tool timing, dull picks, sharpening and per-seat wear. Belt and pack feedback checked. Merged and verified. Playtest maintenance costs and mining feel. |
| A · Polish | F2 · Audio settings | Implemented in F9. Adjust master, ambience and effects independently. Reopen settings after restart. Muting ambience leaves footsteps audible. Preserve play without an audio device. |
| B · Survival | [F3 · Food production](specs/21-survival.md) | Merged. Forage berries and mushrooms, plant a crop and cook a meal at a campfire. Save and reopen mid-growth. Verify one harvest, ingredient cost and replenishment against the greens baseline. |
| B · Survival | [F4 · Passive animals](specs/21-survival.md) | Merged. Hunt roaming animals for food. Verify one meat reward per animal, campfire cooking and recovery after restart. |
| C · World | F5 · Dynamic water | [Merged](specs/22-world-expansion.md). Test transparent water and waterfalls, then dam a channel across a chunk edge. Verify drainage, visibility and recovery from both seats. |
| C · World | F6 · Expanded weather | [Merged](specs/22-world-expansion.md). Compare storm timing and wild vegetation fires. Protect all player placements. Check cover and the transition back to clear skies. |
| C · World | F7 · Building pieces | [Merged](specs/22-world-expansion.md). Build with doors, windows, stairs, fences and slabs across a chunk boundary. Check orientation, traversal, collision and reopening the structure. |
| C · World | F8 · Navigation | [Merged](specs/22-world-expansion.md). Explore independently, place a waypoint and share a copy. Verify the other seat sees only the shared pin in unexplored territory after reopening. |

Use the [expedition benchmark](benchmarks/expedition-stability.md) as a comparison for expensive changes. Confirm save compatibility and host authority for persistent features. See the [regression checks](state.md#regression-checks) for repeatable scenarios.

## Milestone 3 · Ridge survival

| Story | Status | Observable outcome |
|---|---|---|
| M3.1 · Make the pick | Merged. [Guidance fix](specs/03-ridge-survival.md#flint-guidance) merged in PR #29 | Follow the nearest remaining seam and craft a permanent pick. |
| M3.2 · Harvest ridgeglass | Merged. [Dropped ridgeglass guidance](specs/03-ridge-survival.md#dropped-ridgeglass) merged in PR #34 | Harvest the gated deposit and return with progress saved. |
| M3.3 · Survive the grazer | Merged | Avoid the patrol or recover in the meadow after three hits. |
| M3.4 · First-time playtest | Session prepared; awaiting first-time player | A new player earns the pick and harvests ridgeglass using in-game cues. |

See the [acceptance checks and reproduction steps](specs/03-ridge-survival.md).

## Milestone 1 backlog

Work in the order below where dependencies require it. Each row describes a reviewable outcome. The story IDs also identify the work in research notes and future issues.

| Story | Depends on | Outcome and acceptance check | Status |
|---|---|---|---|
| M1.1 · Address a block | — | Record how continuous positions map to blocks and sections on both sides of zero. Supply examples an implementation can test. | Research done. [Evidence and test vectors](milestone-one-research.md#coordinate-convention) |
| M1.2 · Choose the stack | M1.1 | Run the same small playable workload on two shortlisted language/framework combinations. Record versions, results, costs and decision. | Complete. The owner accepted Java/libGDX on 2026-11-29. See the [evaluation and scorecard](benchmarks/m12-stack-review.md) and [ADR 0001](adr/0001-stack.md). |
| M1.3 · Explore a generated world | M1.2 | Spawn on solid terrain, move under gravity across positive and negative chunk edges and return. The same seed and generator version reproduce sampled blocks, regardless of chunk load order. | Complete. [Exploration checks](specs/01-first-trip.md#m13-exploration-verification)  |
| M1.4 · Change the world | M1.3 | Mine and place at a border. Both neighbors display the correct faces and collision. Replaying a mining intent gives at most one drop. Reject placement inside the player. | Complete. [Boundary edit checks](specs/01-first-trip.md#m14-boundary-edit-verification) |
| M1.5 · Make something useful | M1.4 | Collect two resource units and craft one placeable item. A failed craft consumes nothing. A successful craft updates inventory and awards the first milestone once. | Complete. [Crafting checks](specs/01-first-trip.md#m15-crafting) |
| M1.6 · Return to the same world | M1.4, M1.5 | Close and reopen. Position, inventory, earned milestone and the edited block agree. Interrupt a save and recover either complete committed state. | Complete. [Restart and recovery](specs/01-first-trip.md#m16-restart-and-recovery) |

**Milestone demo.** Start with an empty save directory. Run the trip across the negative-to-zero chunk edge. Record the seed, build, before/after inventory and edited coordinates. Restart the process, revisit the edit, and run the repeat-action and interrupted-save checks. Keep the demo and the first performance capture together so later changes can be compared on the same workload.

## Exploration backlog

**Seeded landscapes.** [Generator 4](specs/02-exploration.md#seeded-landscapes) is ready for review. New solo and shared worlds use the same rules. Signed seeds reproduce height, caves, mineral fields and grass colors independently of traversal order. Earlier saves retain their original generator.

M2 covers the safe world border and player-selected seeds on 16-block columns. See the [route, checks and measurements](specs/02-exploration.md). The [8- and 16-block mesh and view-culling comparison](specs/02-exploration.md#m22-ac2--compare-terrain-mesh-sizes-and-view-culling) is complete.

- **Safe world border.** An invisible barrier stops the player from walking or jumping beyond the edge of generated terrain into the void. Check both actions at the outer edge, then cross a shared edge between two generated chunks in both directions. If generation extends the terrain, the former border must open for exploration.
- **Player-selected seeds and chunked terrain.** Let players enter a seed when creating a world. With the same generator version, entering the same seed recreates the terrain. Use chunks at least eight blocks across. The [existing benchmark](milestone-one-research.md#coordinate-convention) uses 16-block section edges. Evaluate chunk size and view culling on the same seeded route by measuring frame times and checking that visible terrain stays drawn.

## From the first trip to release

| Phase | Milestones in order | What earns the phase review |
|---|---|---|
| 1 · Playable foundation | M1 complete trip | A reviewer can play the trip from a packaged build and reproduce the saved outcome. |
| 2 · Exploration and survival | M2 stream a longer route with lighting and distinct terrain. M3 add health, one creature, a tool upgrade and a reason to explore. | Repeat the route while recording frame times and memory. In a playtest, a new player can discover the upgrade, earn it and use it to reach a new resource. |
| 3 · Shared worlds | M4 host the simulation and join from two clients. M5 reconnect and recover after interruption. | Two players competing for one block receive one total drop. After a disconnect both inventories and the world converge with the host. Scheduling assumes multiplayer is part of the intended release. |
| 4 · Content and usability | M6 author an original set of recipes, encounters and progression goals. M7 refine input, menus, accessibility, audio and onboarding. | A designer adds a recipe using data alone. New players can create a world, learn the main loop and recover their session with the supported input and accessibility settings. |
| 5 · Release and upkeep | M8 package a beta and exercise performance, save upgrades and recovery. M9 ship a versioned build and rehearse a patch. | Install on a clean target machine, upgrade a previous save fixture and complete the M1 trip. Publish known issues and keep the prior release available for recovery testing. |

Bounded channel flow merged with Stage C. Broader fluid simulation, automation, additional dimensions and public hosting remain candidate epics. Promote one when it serves a player goal and has a measurable demo. Confirm platforms, team capacity, multiplayer scope and release goals before converting later phases into sprint commitments.

## Working cadence

Use one ordered product backlog and plan only the next iteration in detail. Start with one-week iterations as a provisional cadence. At planning, choose a single player outcome or decision and pull the stories that fit available capacity. Track them as ready, in progress, in review or done. During the iteration, record blockers against the affected story. At review, run its acceptance check and link the evidence here. At retrospective, record one adjustment and reorder the remaining work.

A research story is done when it has a source, an observation and a consequence for Cairloam. A feature story is done when it works through the normal player entry point, its acceptance checks pass and any save or performance effects are recorded. Research findings belong in the [research log](milestone-one-research.md). Update story status here so the project has one authoritative backlog.
