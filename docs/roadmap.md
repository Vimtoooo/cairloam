# Cairloam development roadmap

**Current work · [Stage C world expansion](specs/22-world-expansion.md).** Review the cumulative drafts in order from F5 through F8. F9 and F2 merged in PRs #57 through #59. PR #64 completed F1 integration after #60. PRs #65 through #70 completed [Stage B survival](specs/21-survival.md).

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

## Future feature proposals

Requested for handoff on 2026-12-13. Each row is a proposed player outcome and first acceptance check. These rows do not advance phases. Choose one outcome after reviewing human evidence and confirming product scope with the owner. Keep feature PRs separate and follow the [merge rule](../AGENTS.md#delivery-loop).

| Stage | ID and feature | Proposed first check |
|---|---|---|
| A · Polish | [F9 · Player settings](specs/19-player-settings.md) | Merged with camera, motion, HUD and audio controls. Open Settings from the title or either pause menu, change local preferences and resume the same session. |
| A · Polish | [F1 · Mining depth](specs/20-mining-depth.md) | Verified face cracks, tool timing, dull picks, sharpening and per-seat wear. Belt and pack feedback checked. Merged and verified. Playtest maintenance costs and mining feel. |
| A · Polish | F2 · Audio settings | Implemented in F9. Adjust master, ambience and effects independently. Reopen settings after restart. Muting ambience leaves footsteps audible. Preserve play without an audio device. |
| B · Survival | [F3 · Food production](specs/21-survival.md) | Merged. Forage berries and mushrooms, plant a crop and cook a meal at a campfire. Save and reopen mid-growth. Verify one harvest, ingredient cost and replenishment against the greens baseline. |
| B · Survival | [F4 · Passive animals](specs/21-survival.md) | Merged. Hunt roaming animals for food. Verify one meat reward per animal, campfire cooking and recovery after restart. |
| C · World | F5 · Dynamic water | [In review](specs/22-world-expansion.md). Test transparent water and waterfalls, then dam a channel across a chunk edge. Verify drainage, visibility and recovery from both seats. |
| C · World | F6 · Expanded weather | [In review](specs/22-world-expansion.md). Compare storm timing and wild vegetation fires. Protect all player placements. Check cover and the transition back to clear skies. |
| C · World | F7 · Building pieces | [In review](specs/22-world-expansion.md). Build with doors, windows, stairs, fences and slabs across a chunk boundary. Check orientation, traversal, collision and reopening the structure. |
| C · World | F8 · Navigation | [In review](specs/22-world-expansion.md). Explore independently, place a waypoint and share a copy. Verify the other seat sees only the shared pin in unexplored territory after reopening. |

Use the [expedition benchmark](benchmarks/expedition-stability.md) as a comparison for expensive changes. Confirm save compatibility and host authority for persistent features. The [current state](state.md#recommended-order) lists the same sequence.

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

Bounded channel flow is in review. Broader fluid simulation, automation, additional dimensions and public hosting remain candidate epics. Promote one when it serves a player goal and has a measurable demo. Confirm platforms, team capacity, multiplayer scope and release goals before converting later phases into sprint commitments.

## Working cadence

Use one ordered product backlog and plan only the next iteration in detail. Start with one-week iterations as a provisional cadence. At planning, choose a single player outcome or decision and pull the stories that fit available capacity. Track them as ready, in progress, in review or done. During the iteration, record blockers against the affected story. At review, run its acceptance check and link the evidence here. At retrospective, record one adjustment and reorder the remaining work.

A research story is done when it has a source, an observation and a consequence for Cairloam. A feature story is done when it works through the normal player entry point, its acceptance checks pass and any save or performance effects are recorded. Research findings belong in the [research log](milestone-one-research.md). Update story status here so the project has one authoritative backlog.
