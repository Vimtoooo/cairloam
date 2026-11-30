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
