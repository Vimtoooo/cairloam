# Cairloam development roadmap

The first playable milestone is one complete trip. A player starts a seeded world, walks across a chunk boundary, mines a resource, crafts and places a block, then quits and finds the same block and inventory on return. Use this trip as the first integration demo and as a regression scenario through release.

**Current iteration goal:** establish one coordinate convention and gather the evidence needed to choose the stack. The coordinate investigation is complete. The language, framework and engine decision is open. The Godot and Java/libGDX trips run. Both packaged candidates have RTX 3050 frame captures. Dedicated-GPU performance measurements are complete on the RTX 3050.

## Milestone 1 backlog

Work in the order below where dependencies require it. Each row describes a reviewable outcome. The story IDs also identify the work in research notes and future issues.

| Story | Depends on | Outcome and acceptance check | Status |
|---|---|---|---|
| M1.1 · Address a block | — | Record how continuous positions map to blocks and sections on both sides of zero. Supply examples an implementation can test. | Research done. [Evidence and test vectors](milestone-one-research.md#coordinate-convention) |
| M1.2 · Choose the stack | M1.1 | Run the same small playable workload on two shortlisted language/framework combinations. Record versions, results, costs and decision. | In progress. [Shared acceptance scenario](specs/01-first-trip.md) prepared. Windows and GPU targets confirmed. [Godot replay](../prototypes/godot/README.md) verified headlessly and on RTX 3050. [Godot pre-commit recovery and retry](../prototypes/godot/README.md#interrupted-save-recovery) passed. [Java/libGDX desktop and headless replays](../prototypes/libgdx/README.md) verified on Windows, including RTX 3050 rendering and pre-commit recovery. [RTX 3050 comparison](benchmarks/first-trip-comparison.md) complete for frame intervals, peak process memory, movement ticks and framebuffer-confirmed edit latency. [Clean-build and cross-build save tests](benchmarks/first-trip-clean-builds.md) recorded. Both prototypes passed the [delayed mesh and unload/reload check](specs/01-first-trip.md#research-informing-the-rendering-test) on RTX 3050. The owner scoped testing to dedicated graphics in [R-0001.2](adr/0001-stack.md). [Evaluation protocol](milestone-one-research.md#language-and-framework-decision) |
| M1.3 · Explore a generated world | M1.2 | Spawn on solid terrain, move under gravity across positive and negative chunk edges and return. The same seed and generator version reproduce sampled blocks, regardless of chunk load order. | Queued |
| M1.4 · Change the world | M1.3 | Mine and place at a border. Both neighbors display the correct faces and collision. Replaying a mining intent gives at most one drop. Reject placement inside the player. | Queued |
| M1.5 · Make something useful | M1.4 | Collect two resource units and craft one placeable item. A failed craft consumes nothing. A successful craft updates inventory and awards the first milestone once. | Queued |
| M1.6 · Return to the same world | M1.4, M1.5 | Close and reopen. Position, inventory, earned milestone and the edited block agree. Interrupt a save and recover either complete committed state. | Queued |

**Milestone demo.** Start with an empty save directory. Run the trip across the negative-to-zero chunk edge. Record the seed, build, before/after inventory and edited coordinates. Restart the process, revisit the edit, and run the repeat-action and interrupted-save checks. Keep the demo and the first performance capture together so later changes can be compared on the same workload.

## From the first trip to release

| Phase | Milestones in order | What earns the phase review |
|---|---|---|
| 1 · Playable foundation | M1 complete trip | A reviewer can play the trip from a packaged build and reproduce the saved outcome. |
| 2 · Exploration and survival | M2 stream a longer route with lighting and distinct terrain. M3 add health, one creature, a tool upgrade and a reason to explore. | Repeat the route while recording frame times and memory. In a playtest, a new player can discover the upgrade, earn it and use it to reach a new resource. |
| 3 · Shared worlds | M4 host the simulation and join from two clients. M5 reconnect and recover after interruption. | Two players competing for one block receive one total drop. After a disconnect both inventories and the world converge with the host. Scheduling assumes multiplayer is part of the intended release. |
| 4 · Content and usability | M6 author an original set of recipes, encounters and progression goals. M7 refine input, menus, accessibility, audio and onboarding. | A designer adds a recipe using data alone. New players can create a world, learn the main loop and recover their session with the supported input and accessibility settings. |
| 5 · Release and upkeep | M8 package a beta and exercise performance, save upgrades and recovery. M9 ship a versioned build and rehearse a patch. | Install on a clean target machine, upgrade a previous save fixture and complete the M1 trip. Publish known issues and keep the prior release available for recovery testing. |

Fluids, automation, additional dimensions and public hosting are candidate epics. Promote one when it serves a player goal and has a measurable demo. Confirm platforms, team capacity, multiplayer scope and release goals before converting later phases into sprint commitments.

## Working cadence

Use one ordered product backlog and plan only the next iteration in detail. Start with one-week iterations as a provisional cadence. At planning, choose a single player outcome or decision and pull the stories that fit available capacity. Track them as ready, in progress, in review or done. During the iteration, record blockers against the affected story. At review, run its acceptance check and link the evidence here. At retrospective, record one adjustment and reorder the remaining work.

A research story is done when it has a source, an observation and a consequence for Cairloam. A feature story is done when it works through the normal player entry point, its acceptance checks pass and any save or performance effects are recorded. Research findings belong in the [research log](milestone-one-research.md). Update story status here so the project has one authoritative backlog.
