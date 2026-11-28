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

## Peak process memory

Godot had the smaller peak working set in every measured trip and reopen on 2026-11-28. For the full trip, the median of three peaks was 205.25 MiB for Godot and 247.02 MiB for Java, a difference of 41.77 MiB (17% of the Java median).

| Process | Run 1 (MiB) | Run 2 (MiB) | Run 3 (MiB) |
|---|---:|---:|---:|
| Godot trip | 213.12 | 205.25 | 205.23 |
| Java trip | 250.03 | 246.69 | 247.02 |
| Godot reopen | 190.09 | 192.04 | 189.68 |
| Java reopen | 217.45 | 215.69 | 218.81 |

For this capture, both runners used the same packaged builds as the frame comparison. Each ran one warm-up followed by three trips, sequentially. Every trip passed the coordinate and inventory checker and restored the edits and position after restart. All 16 process logs identified the RTX 3050. The [raw byte counts](first-trip-memory-rtx3050.csv) include the excluded warm-ups.

To reproduce, add `--memory` to each candidate's documented benchmark command, choose fresh output directories, and supply `--adapter "RTX 3050"` for both runners. The collector holds a handle to the direct game process and reads the Windows lifetime peak after successful exit. This includes startup, save and shutdown. The unit is resident process memory, including shareable pages. Dedicated GPU memory and heap allocation by subsystem are outside the measurement. See Microsoft's [working set definition](https://learn.microsoft.com/en-us/windows/win32/memory/working-set) and [process memory counters](https://learn.microsoft.com/en-us/windows/win32/api/psapi/ns-psapi-process_memory_counters).

As a collector check, a Python child allocating and releasing 64 MiB before exit raised the recorded peak by 64.07 MiB relative to an empty child. A child exiting with status 7 propagated that status and produced no memory report.

## Movement ticks and visible edits

On 2026-11-28, each packaged client completed a warm-up and three measured RTX 3050 trips with the same route, controls, resolution and adapter checks. All six measured trips restored the expected edits, inventory and position after restart. The table reports nearest-rank percentiles within each run and the slowest of its three confirmed edits.

| Candidate and run | Movement ticks | p50 (microseconds) | p95 (microseconds) | p99 (microseconds) | Max tick (microseconds) | Max edit to readback (ms) |
|---|---:|---:|---:|---:|---:|---:|
| Godot 1 | 627 | 116 | 140 | 171 | 273 | 20.491 |
| Godot 2 | 627 | 116 | 138 | 160 | 209 | 21.839 |
| Godot 3 | 627 | 115 | 136 | 156 | 229 | 20.521 |
| Java 1 | 624 | 4.9 | 11.0 | 40.8 | 80.2 | 11.594 |
| Java 2 | 624 | 4.5 | 12.8 | 52.2 | 114.1 | 13.404 |
| Java 3 | 624 | 4.7 | 11.5 | 35.6 | 69.0 | 10.715 |

**Tick boundary.** The timers cover the synchronous player update on the five-stop route, including movement, gravity and collision. Godot times its move-and-slide call and surrounding state update. Java times its approach call, including block-grid collision and arrival detection. Both stop before chunk streaming or drawing. Engine-wide physics and scheduling outside these calls are unmeasured. The clients use different arrival tests and take slightly different numbers of ticks. The [ordered tick samples](first-trip-movement-rtx3050.csv) use nanoseconds, with microsecond clock resolution in Godot.

**Visible edit boundary.** The replay holds the camera still and reads a terrain pixel eight pixels right of center before each accepted mine or placement. The timer starts after the world accepts the edit and before mesh refresh. It stops after reading the updated full framebuffer and sampling the same pixel. All 18 measured edits changed the pixel. The slowest was the first mine in run 2 for both clients. This gives a software upper bound that includes readback overhead. Display scanout and input latency are unmeasured. In a disposable control build, suppressing mesh refresh made the pixel check fail. The [edit samples](first-trip-visible-edits-rtx3050.csv) include the observed before and after RGB values.

To reproduce, rebuild the clients and add `--profile` and `--adapter "RTX 3050"` to each documented benchmark command, using a fresh output directory. The extra readbacks change frame pacing, so the ordinary frame results above come from separate captures.

## Minimum-hardware qualification

Windows enumerated Iris Xe driver 32.0.101.6790 but reported an active display mode only on NVIDIA. Each candidate was launched with a temporary Windows power-saving GPU preference scoped to a disposable executable. Both OpenGL device logs still identified NVIDIA. Both runners rejected the warm-up and the preferences were removed. A repeat qualification attempt on 2026-11-28 produced the same NVIDIA device logs for both clients. Iris Xe remains unverified.

**Decision status.** Java had shorter frame stalls and Godot had lower peak resident memory on this trip. Keep [ADR 0001](../adr/0001-stack.md) proposed. The owner's subsequent [dedicated-GPU decision](../adr/0001-stack.md) closes the Iris Xe qualification work for this evaluation. Java also had lower measured movement-tick cost and shorter acceptance-to-readback times on RTX 3050. The [Godot interrupted-save check](../../prototypes/godot/README.md#interrupted-save-recovery) passed.
