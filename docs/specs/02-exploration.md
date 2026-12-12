# M2 · Follow the shale ridge

The owner opened Phase 2 on 2026-11-29 after the M1 merge. M2 extends the single-player trip on the Windows Java client. M3 survival remains the next separate milestone.

- **M2.1-AC1.** Start an exploration world with a signed integer seed. Walk east from the meadow to the shale ridge beyond x = 96 and return. Observe changes in elevation and surface material. Reopening the same seed restores position and edits. Existing generator-1 saves retain their terrain.
- **M2.2-AC1.** Walk the route and reverse direction. The occupied column loads first, distant columns leave the resident set, and at most one incoming column is built per render call. Record frame intervals and peak working set on two trips. At the outer terrain edge, walking and jumping stop at the border. Internal chunk edges remain traversable.
- **M2.3-AC1.** See grass and shale under directional daylight. Opposite slopes receive different light. Inspect a terrain pixel at each end of the rendered route, including the return after the spawn column has been evicted.

## Verification on 2026-11-29

The [packaged route runner](../../prototypes/libgdx/benchmark_frames.py) ran twice on the RTX 3050 Laptop GPU, driver 621.01, JDK 25.0.5.1, at 1280 × 720 with VSync. Both runs followed seed 41027 from x = −17 to 102 and back, four fixed walking ticks per frame. The camera mined an amber block on the outward leg. The replay verified the occupied column throughout, read grass, shale and grass pixels at the three stops, then reopened the disposable save in a fresh world model and checked ore, position and the mined cell.

| Run | Frame intervals | p95 | p99 | Maximum | Intervals over 16.67 ms | Peak working set |
|---|---:|---:|---:|---:|---:|---:|
| 1 | 752 | 7.083 ms | 7.445 ms | 53.132 ms | 1 | 277.0 MiB |
| 2 | 752 | 7.094 ms | 7.660 ms | 75.721 ms | 2 | 279.3 MiB |

The [raw frame intervals](../benchmarks/m2-ridge-frames.csv) include the first terrain upload. Timing ends before saving. Column builds still run on the render thread, and nearby terrain fills in over the first frames. The finite world retains 16-block columns and a four-column viewing radius. The measurements cover this route and adapter.

To reproduce, use the [Java client guide](../../prototypes/libgdx/README.md). Run `python prototypes/libgdx/check_replay.py --mesh-order` for the seed and border counterexamples and the M1 regression suite. Changing the exploration seed changed sampled heights. Walking and jumping toward each outer edge kept the player's body inside. The M1 replay verified placement on the shared edge, stale mesh rejection, restart in another JVM and recovery after an interrupted save.

## M2.2-AC2 · Compare terrain mesh sizes and view culling

On seed 41027, run the packaged ridge route twice for each combination of 8- or 16-block mesh edges and frustum culling on or off. Hold world bounds, requested viewing area, one mesh build per frame and camera route constant. Reject any trip that loses the occupied mesh, misses a terrain or grazer pixel checkpoint, fails to restore the trip, or enables culling without skipping any submissions.

On 2026-11-30 all eight trips passed on the RTX 3050 Laptop GPU, driver 621.01, JDK 25.0.5.1 at 1280 × 720 with VSync. Each pair below shows the two trips in execution order. [Raw frame intervals](../benchmarks/m2-mesh-comparison.csv) include initial streaming.

| Mesh edge | Culling | p95 (ms) | Maximum (ms) | Peak working set (MiB) | Skipped terrain submissions |
|---|---|---|---|---|---|
| 16 | Off | 7.102 / 7.113 | 95.8 / 79.5 | 274.8 / 274.1 | 0 / 0 |
| 16 | On | 7.114 / 7.122 | 103.5 / 78.8 | 273.9 / 274.1 | 33717 / 33717 |
| 8 | Off | 7.116 / 7.132 | 72.4 / 69.2 | 265.0 / 263.5 | 0 / 0 |
| 8 | On | 7.114 / 7.106 | 89.1 / 63.2 | 262.9 / 262.4 | 120261 / 120261 |

Retain the 16-block gameplay mesh on this evidence. Culling removed draw submissions, but the p95 intervals clustered within 0.03 ms. Two VSync-limited trips per configuration on one adapter cannot establish a general frame-time advantage. Smaller meshes progressively fill the requested area in more frames. Pixel checks sample the meadow, ridge, grazer and return view.

Package the client, then run from the repository root:

```sh
python prototypes/libgdx/benchmark_frames.py prototypes/libgdx/build/compare-16-all --ridge --memory --adapter "RTX 3050" --mesh-edge 16
```

Repeat with a new output directory per combination, substituting `--mesh-edge 8` and adding `--cull` for the two culled variants.

## Seeded landscapes

- **SG-AC1.** Create two new worlds with the same signed seed. Generate terrain in different orders and across process boundaries. Heights, grass colors, rock layers, caves and resources must agree at the same coordinates. Mining in one world leaves the other untouched.
- **SG-AC2.** Compare adjacent seeds including zero and negative values. Sample the map across chunk boundaries. Verify broad elevation differences, distinct hillside openings and mineral patches. The starting meadow and essential route landmarks stay accessible.
- **SG-AC3.** Start a fresh solo world and host a fresh two-player world with the same seed. All use the same terrain rules. Save and reopen. Earlier generator versions keep their old terrain, edits, borders and stockpiles.

The [generator proposal](../adr/0003-seeded-landscapes.md) describes the terrain layers and compatibility contract. On 2026-12-12, `python prototypes/libgdx/check_replay.py --mesh-order` ran the [column comparison](../../tests/LandscapeCheck.java) in two JVMs with reversed visit order. All seven seed signatures agreed. Across the seven adjacent-seed comparisons, elevations differed at 15,629 to 15,757 of 16,384 sampled positions. The [fixed-camera check](../../tests/LandscapeDesktopCheck.java) rendered 41027, 41028 and 41027. Repeated views matched all 360,000 pixels. The other seed differed at 294,014 pixels on the same GPU.

`python prototypes/libgdx/check_home.py` verified fresh worlds in both modes, independent same-seed progress and reopening an edited generator-2 solo save. `python prototypes/libgdx/check_shared.py --rendered` passed the two-client expedition and existing multiplayer checks. The legacy shared fixture also reopened with generator 3. These are sampled checks on Windows. They do not establish unique maps for every possible seed or identical rendering across GPUs.

## Day and night

- **DN-AC1.** Start an expedition at 09:00. Advance through midnight, save and reopen. The clock resumes at the saved tick. Older expeditions start at 09:00. Solo inventory pauses the clock.
- **DN-AC2.** Join a host partway through a day. Both players see the same time within network delay. With two players the day runs at the same rate. Restart with B first and recover the same sky. Empty sessions stop.
- **DN-AC3.** Compare noon, sunset and midnight at a fixed position. The sun crosses from east to west. The sky warms, then stars and a moon appear. Terrain stays readable and obscures the sky. The belt, inventory and labels retain their brightness.

A day takes 43,200 simulation ticks at 60 Hz, or 12 minutes. Start a new expedition and look west after about four and a half minutes for sunset. At midnight, seven and a half minutes into play, look high to the south for the moon. The first-trip tutorial stays in daylight. Solo format 9 stores time after the ordered pack. [ADR 0002](../adr/0002-shared-host.md#expedition-time) describes shared recovery.

The sky draws before terrain. The initial day and night release used a scene tint that also shaded enclosed rooms. [Torchlight](#torchlight) replaces that pass while preserving full brightness for labels and menus. Moving shadows, sleep and night encounters remain outside this change.

On 2026-12-12, [solo checks](../../tests/StrataCheck.java) advanced through midnight, restored tick one and reopened a format 8 save in the morning. [Rendered checks](../../tests/LandscapeDesktopCheck.java) sampled noon, dusk, stars, sun, moon, ground shading and the shaft. The [shared check](../../prototypes/libgdx/check_shared.py) compared a late arrival with the first player, measured the two-seat rate, paused an empty host and reopened with B first. The packaged runs of `python prototypes/libgdx/check_replay.py --mesh-order`, `python prototypes/libgdx/check_home.py` and `python prototypes/libgdx/check_shared.py --rendered` passed in sequence. Human assessment of night visibility remains open.

## Torchlight

On 2026-12-12 the owner approved placeable torches and sky exposure for solo and shared expeditions. The recipe and light levels are initial tuning choices.

- **LT-AC1.** In the hand grid put one amber above one soil. Craft one torch. Missing ingredients or a blocked destination leave the pack unchanged. Select its slot and place it against a block. Like a trail marker it occupies one cell. Mining it by hand returns one torch.
- **LT-AC2.** Let A place a torch, then restart with B first. Both seats recover the same source. B can remove it once. Retrying either action gives no extra torch or edit.
- **LT-AC3.** At noon, dusk and midnight sample the meadow, an open shaft and a roofed stone room. Outdoor and shaft floors dim in that order. The enclosed floor stays dark. Opening the roof restores daylight.
- **LT-AC4.** Place a torch at x = −1 behind a solid partition. The floor at x = 1 stays dark. Open one cell in the partition. That floor brightens more than a farther floor, remains lit across eviction and reload, and returns to its original shade on removal.
- **LT-AC5.** With two graphical clients at midnight, aim each at a different patch beside the same torch. A places it and B mines it. Both samples brighten and return to their original red values.

Solo format 10 adds a torch count after stone in the pack totals and each box and pile. Shared format 0x434D3507 extends box contents. Updated desktop clients request the extended box with bit 0x08. Use matching client and host builds. The light itself is derived from blocks.

The [solo check](../../tests/StrataCheck.java) loaded formats 8 and 9 and recovered a placed torch. The [two-seat check](../../prototypes/libgdx/check_shared.py) passed the craft, retry, restart and removal sequence on 2026-12-12.

[ADR 0004](../adr/0004-block-light.md) describes the proposed propagation and rendering rules. On 2026-12-12, the [fixed-camera test](../../tests/LandscapeDesktopCheck.java) recorded these center pixels in RGB on the development GPU. The assertions compare brightness and recovery within a run.

| Floor | Noon | Dusk | Midnight |
|---|---|---|---|
| Meadow | `76914d` | `676840` | `39493c` |
| Open shaft | `677378` | `5e575a` | `323c4e` |
| Sealed room | `111213` | `111213` | `111213` |

The blocked sample stayed at `111213`. The opening brightened it to `876b44` and a farther tile reached `644e31`. Reload reproduced `876b44` and removal restored `111213`. Both [shared windows](../../tests/SharedDesktopCheck.java) observed the change across the border. Run `python prototypes/libgdx/check_replay.py --mesh-order`, `python prototypes/libgdx/check_home.py` and `python prototypes/libgdx/check_shared.py --rendered` in order. Human visibility and recipe balance still need review.

## Sustained lighting edits

- **LT-AC6.** At midnight on seed 41027 alternate placing and mining one torch at (-1, 7, 0), a four-column corner. Warm up for 40 edits and measure the next 160. Check inventory and the target on every edit. A floor pixel across the boundary must alternate between two distinct, repeatable values. Report median, p95 and maximum synchronous edit time and time through pixel readback.
- **LT-AC7.** Load just two adjacent meshes, with the torch in an unloaded third column. Exercise both orientations at mesh edges 8 and 16. Reject an old build of the source column. Compare every retained light value with independently prepared meshes, then remove the source. Light at the diagonal neighbor must drop from six to zero.

Run `python prototypes/libgdx/check_replay.py --mesh-order` from the project root. The [rendered check](../../tests/LandscapeDesktopCheck.java) uses the normal solo edit action with 81 columns resident and an 800 by 450 viewport. The second timer includes the edit, assertions, camera change, scene draw and synchronous readback of one pixel. It excludes input polling and monitor presentation.

### Corner edit measurements

On 2026-12-12 two fresh desktop JVMs per implementation ran the same workload on the RTX 3050 Laptop GPU with JDK 25.0.5.1. Each row summarizes 160 edits in milliseconds. The baseline commit `8a67557` adds the measurement to PR #27.

| Version | Edit median | Edit p95 | Edit max | Through readback median | Through readback p95 | Through readback max |
|---|---:|---:|---:|---:|---:|---:|
| Baseline 1 | 6.84 | 9.20 | 12.06 | 7.64 | 10.62 | 12.95 |
| Baseline 2 | 7.02 | 9.91 | 11.40 | 7.80 | 10.80 | 12.22 |
| Shared scan 1 | 3.85 | 5.41 | 6.86 | 4.56 | 6.10 | 7.79 |
| Shared scan 2 | 3.67 | 5.17 | 7.68 | 4.37 | 6.18 | 8.59 |

All 640 measured edits preserved the expected inventory and alternating pixels. The two optimized runs reduced synchronous p95 by 41% and 48% respectively. The timings describe this corner on one machine. No absolute timing threshold is enforced. Network latency, streaming while walking and other GPUs remain unmeasured by this test.

The packaged replay passed LT-AC6 and LT-AC7, including stale build rejection. Run `python prototypes/libgdx/check_shared.py --rendered` after the replay finishes. Both clients recovered the original midnight readings and passed rejoin and restart. An overlapping package rebuild interrupted an earlier shared run with a class-loading failure. The isolated rerun passed.
