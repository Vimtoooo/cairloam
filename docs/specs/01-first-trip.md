# Milestone 1 · A persistent trip across a chunk edge

Use the [shared fixture](../../tests/fixtures/m1-trip.json) for both candidates. Surface targets refer to their original heights when the scenario starts. Save those heights before mining so replaying an intent cannot silently retarget the block below. The fixture uses synthetic terrain resources. Its ingredient and result names describe roles and leave room for original art.

For both spikes, use the fixture's inclusive world bounds. Center a square of visible chunks on the player's chunk at each route position. With radius four, each stop requests 81 columns; crossing one chunk edge brings nine columns into view. Emit a unit quad for each exposed block face, including at section boundaries where the adjacent cell is air. These settings define the comparison workload only.

| Criterion | Setup and action | Observable result |
|---|---|---|
| M1.2-AC1 | Load the same fixture in each candidate. Replay the route and intents both in the client and without a renderer. | The world edits, player state, inventory and earned milestone agree at every checkpoint. Record actual timings separately. |
| M1.2-AC2 | Run the packaged client at 1280 × 720 with VSync enabled. Discard one warm-up trip, then replay three fresh worlds on the same adapter. Restart and check each save. | Retain the adapter and driver, raw frame intervals, sample count and per-run p50, p95, p99 and maximum. A failed trip or mismatched adapter invalidates that run. |
| M1.2-AC3 | Repeat AC2 with Windows process memory accounting enabled. Launch each trip and each reopen in a fresh client process. | Record a positive lifetime peak working set in bytes for each successful process. Compare the three trip peaks separately from the three reopen peaks. Exclude warm-ups, failed trip checks and adapter mismatches. |
| M1.2-AC4 | Profile three packaged trips after warm-up on a verified adapter. Time the movement and collision update at every route tick, before terrain streaming. | Retain per-tick durations, sample count and per-run percentiles. All five stops and the independent restart check pass. |
| M1.2-AC5 | Aim at each of the two resources and the placement target. Capture a terrain pixel with the camera still, accept the edit, rebuild, draw and read the same pixel. | The pixel changes for each accepted edit and inventory matches the fixture. Record three acceptance-to-readback durations per trip and the worst observed value. |
| M1.2-AC6 | Build the same revision in two empty directories with the same toolchain. Save with A and reopen with B, then reverse the direction on a fresh save. | Record package hash equality and any content or metadata differences. Both trips restore the edits and position and pass the coordinate and inventory checker on the dedicated GPU. |
| M1.3-AC1 | Generate the route in forward and reverse chunk order using the fixture seed. Walk it under gravity. | Sampled blocks agree across generation orders. The player stays supported and crosses both zero and the positive section edge. |
| M1.4-AC1 | Mine the first resource, then resend its original intent ID. Place a block at the boundary after crafting. | A single resource is awarded. The placed block has collision and both sections display the shared boundary correctly after unload and reload. |
| M1.4-AC2 | Start two mesh builds of the same section. Finish the newer build first. | The older completion cannot replace the new geometry. Repeat after unloading and reloading that section. |
| M1.5-AC1 | Attempt crafting with one ingredient, then two. Attempt to place the result inside the player. | Each inventory checkpoint matches the fixture. Rejected actions preserve items and the first craft earns one milestone. |
| M1.6-AC1 | Save, exit the process, relaunch, and load. | The first mined cell contains the crafted block, the second remains empty, position and inventory match, and one milestone is stored. |
| M1.6-AC2 | Commit a baseline immediately before the first mine. Attempt a second save after mining and interrupt it at the storage commit boundary. Reopen. | Either the baseline block exists with zero resources or the cell is empty with one resource. A mixed state fails. |

Each candidate exports its observed coordinate triples under `coordinates` and its inventory triples under `inventory_checkpoints`, in fixture order. Run `python scripts/check_trip.py <report.json>` on each export. The checker covers those two fields. Process restart, collision, geometry and interrupted writes require direct integration checks.

The [full M1.2 review](../benchmarks/m12-stack-review.md) records the AC1–AC6 rerun and the proposed [stack decision](../adr/0001-stack.md).

## M1.3 exploration verification

On 2026-11-29 the Java client and headless simulation passed the fixture trip on Windows. New worlds spawn with the player's feet at the top of the solid surface. The [exploration check](../../tests/ExplorationCheck.java) verifies initial support and clearance, jumps and lands, then checks support every tick from X = −17 through −1, 0 and 16 and back to 0.

With generator version 1 and seed 41027, all 131,072 block values across eight chunk columns agreed between fresh worlds queried in opposite chunk orders. The sample includes uneven terrain outside the level route. Changing only the seed to 41028 changed the sampled terrain. This checks the block generator used by collision and rendering.

Run `python prototypes/libgdx/check_replay.py --rendered` with JDK 21 or newer (or select the JDK with `--jdk`). The rendered trip and reopen used the RTX 3050 Laptop GPU, driver 621.01. All five stops passed, the restored player position and inventory agreed with the headless replay, and the interrupted-save check recovered the baseline. The desktop replay drives movement automatically.

## M1.4 boundary edit verification

On 2026-11-29, `python prototypes/libgdx/check_replay.py --mesh-order` passed on Windows with JDK 25.0.5.1 and the RTX 3050 Laptop GPU (driver 621.01). Use `--jdk` to select the JDK. The command runs a headless trip, the rendered edit sequence and a fresh desktop process that reopens the disposable save.

- **M1.4-AC1.** The [boundary check](../../prototypes/libgdx/BoundaryReplay.java) inspected the installed triangles on each side of X = 0 and probed player collision in both edited cells. The two solid resources initially hid the shared face. Mining the west resource exposed the east face. Mining the east resource cleared it. Placing the crafted block exposed the west block's outward face. After unloading and reloading both columns, the same face and collision checks passed. Each exposed face had two triangles wound toward the empty cell. The repeated mining intent yielded one resource in total. Placement inside the player left that cell empty and preserved the crafted item.
- **M1.4-AC2.** The rendered replay rejected the delayed pre-mine mesh both within a loaded column and across unload and reload. The mine stayed visible in the framebuffer, and a subsequent valid build could still publish. The replay controls completion order on the render thread.
- **Counterexample.** In a disposable build, limiting mesh refresh to the edited column caused the first mine to fail with “Wrong face count at Cell[x=0, y=6, z=1]”. The neighboring column had kept its old geometry.

## M1.5 crafting

On 2026-11-29 the packaged Java trip passed M1.5-AC1. Mining and retrying the first resource left one ore. Attempting to craft preserved it. Mining the second resource brought the total to two. Crafting produced one placeable block and one milestone award. Placement inside the player preserved the item, and valid placement consumed it.

The [repeat-craft check](../../tests/CraftingCheck.java) also starts with enough ore to exercise a second successful craft after a save and load. A failed craft preserved the existing block and ore. Reusing the last processed intent ID preserved both ingredients. A fresh intent produced the second block and the award count stayed at one.

## M1.6 restart and recovery

Run `python prototypes/libgdx/check_replay.py --mesh-order` with JDK 21 or newer. The 2026-11-29 milestone demo used seed 41027, generator version 1 and client revision `e0209dc`. On restart the player stood at (0.5, 7, 0.5), the crafted block occupied (−1, 6, 1), and (0, 6, 1) remained empty. Initial inventory was zero ore, zero blocks and zero awards. Final inventory was zero ore, zero blocks and one award. The rendered and headless reports agreed. A separate inventory case restored two ore and one crafted block together.

For M1.6-AC2 a JVM committed the baseline, mined one resource, flushed the replacement save and halted before the atomic move. A fresh JVM recovered the original resource, zero ore and the original intent ID. This tests process interruption at the commit boundary on the local Windows filesystem.

### Packaged milestone demo

After the acceptance run packaged the client, `python prototypes/libgdx/benchmark_frames.py build/m1-complete-e0209dc --adapter "RTX 3050"` ran a warm-up and three fresh trips. Use a new output directory for a repeat. All eight processes, including restarts, reported the RTX 3050 Laptop GPU, driver 621.01. Each trip passed the six coordinate and eight inventory checkpoints.

| Measured trip | Frame intervals | p50 (ms) | p95 (ms) | p99 (ms) | Maximum (ms) |
|---|---:|---:|---:|---:|---:|
| 1 | 598 | 6.943 | 7.134 | 11.023 | 184.375 |
| 2 | 598 | 6.944 | 7.176 | 13.748 | 201.494 |
| 3 | 598 | 6.942 | 7.149 | 12.688 | 174.017 |

The slowest interval in every trip was the first, which includes synchronous construction of the initial terrain. Five of the 1,794 measured intervals exceeded 16.67 ms. See the [raw intervals](../benchmarks/m1-complete-frames.csv) and the [earlier first-trip capture](../benchmarks/libgdx-rtx3050.md).

## Research informing the rendering test

**M1.4-AC2 prototype evidence, 2026-11-29.** Both Windows candidates passed on the RTX 3050 Laptop GPU (driver 621.01). The replay holds an amber-block mesh, mines the block and publishes the updated mesh, then delivers the held result. For the second mine it streams the target column out, applies the edit while unloaded and streams it back before delivering the old result. In both cases the current mesh stays installed, a framebuffer pixel shows the mine, and another pending rebuild can still publish. The packaged clients restored the edits after restart and passed all six coordinate and eight inventory checkpoints.

Each renderer assigns a revision when it prepares a column and checks that revision when installing the result. Unloading cancels the column's pending revision. Godot installs collision geometry along with the accepted mesh. Java disposes the rejected model and reads collision from the block grid. The test controls delivery order on the render thread. Worker scheduling and concurrent world access remain untested.

To repeat, add `--mesh-order` to the [Godot replay](../../prototypes/godot/README.md) or [Java replay](../../prototypes/libgdx/README.md) command. Both runners use disposable saves. As a counterexample, disabling the revision check in disposable copies made both replays fail with “Accepted an obsolete mesh.” Godot also detected the stale terrain pixel.

In the installed Java 26.3 client, bytecode for `SectionRenderDispatcher$RenderSection.createCompileTask` calls `cancelTasks` before registering its next compile task. The dispatcher queues work on an executor and separately stages vertex and index uploads in `uploadTerrainBuffersToGpu`. For Cairloam, M1.4-AC2 checks the visible result regardless of whether an engine uses cancellation, revision numbers or another mechanism. These bytecode observations alone do not establish every possible completion order.
