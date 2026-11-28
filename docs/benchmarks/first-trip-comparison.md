# Packaged first-trip comparison on RTX 3050

On 2026-11-28, Java/libGDX had shorter stalls than Godot/GDScript across three trips per candidate. Both ran on the RTX 3050 Laptop GPU, driver 621.01, at 1280 × 720 with VSync enabled. Windows reported a 144 Hz display. The median interval in both clients was about one refresh.

| Candidate and trip | Intervals | p50 ms | p95 ms | p99 ms | First and longest interval ms | Intervals above 16.67 ms |
|---|---:|---:|---:|---:|---:|---:|
| Godot 1 | 634 | 6.944 | 7.059 | 21.870 | 648.898 | 8 |
| Godot 2 | 634 | 6.943 | 7.080 | 22.300 | 651.776 | 8 |
| Godot 3 | 634 | 6.941 | 7.084 | 21.892 | 647.799 | 8 |
| Java 1 | 632 | 6.943 | 7.098 | 10.025 | 151.865 | 1 |
| Java 2 | 632 | 6.945 | 7.099 | 9.166 | 170.125 | 1 |
| Java 3 | 632 | 6.941 | 7.154 | 10.844 | 188.535 | 1 |

The first interval includes building 81 columns in both clients. Godot crossed the budget at the same seven later intervals in every trip. Four occurred during traversal (62–90 ms) and three during the edit sequence (about 22–23 ms). Java stayed within budget after its initial build. Timing alone cannot apportion these stalls between terrain generation, mesh upload, collision construction and the graphics driver. Godot builds a triangle collision mesh per column. Java queries the block grid directly for movement.

## Method and correctness

Each candidate used one discarded warm-up, then three fresh processes and disposable worlds following the [shared fixture](../../tests/fixtures/m1-trip.json). Godot 4.5.1 used the official Windows x86-64 release template with an editor-exported PCK and OpenGL Compatibility. Java used the packaged libGDX 1.13.1 client on JDK 25.0.5.1. The replays advance a fixed simulation step per route frame. Godot's fixed-FPS option decouples simulation time from real time. The recorded intervals use monotonic wall clocks between client callbacks, including initial streaming and excluding the final save and restart. Each replay has its own edit and render-check sequence, which accounts for differing sample counts. The intervals measure client pacing. Neither runner timestamps physical display presentation.

Both candidates matched all six coordinate cases and eight inventory checkpoints, reached the five stops and restored both edits and their own final position after a process restart. The final positions differed by less than 0.001 block on every axis. Use the [Godot runner](../../prototypes/godot/README.md#measure-the-packaged-first-trip) and [Java runner](../../prototypes/libgdx/README.md#measure-frame-intervals) to repeat. The [Godot raw series](godot-rtx3050.csv) use microseconds and the [Java series](libgdx-rtx3050.csv) use nanoseconds. Percentiles use nearest rank within each run.

## Minimum-hardware qualification

Windows enumerated Iris Xe driver 32.0.101.6790 but reported an active display mode only on NVIDIA. Each candidate was launched with a temporary Windows power-saving GPU preference scoped to a disposable executable. Both OpenGL device logs still identified NVIDIA. Both runners rejected the warm-up and the preferences were removed.

**Decision status.** The RTX result favors the Java prototype for frame pacing on this trip. Keep [ADR 0001](../adr/0001-stack.md) proposed. Repeat on a display configuration or machine where the OpenGL log identifies Iris Xe. Simulation tick cost, peak memory and edit-to-visible latency remain open. The subsequent [Godot interrupted-save check](../../prototypes/godot/README.md#interrupted-save-recovery) passed.
