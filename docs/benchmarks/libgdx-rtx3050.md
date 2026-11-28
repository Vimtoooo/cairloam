# Java first-trip frame intervals on RTX 3050

On 2026-11-28 the packaged libGDX 1.13.1 candidate ran the [first-trip fixture](../../tests/fixtures/m1-trip.json) on Windows with JDK 25.0.5.1, OpenGL 4.6.0, NVIDIA RTX 3050 Laptop GPU and driver 621.01. The window was configured for 1280 × 720 with VSync enabled. All eight processes, including warm-up and restart checks, reported the same adapter and driver. Each trip passed the route and restart assertions and the coordinate and inventory checker.

| Measured trip | Intervals | p50 (ms) | p95 (ms) | p99 (ms) | Maximum (ms) |
|---|---:|---:|---:|---:|---:|
| 1 | 632 | 6.943 | 7.098 | 10.025 | 151.865 |
| 2 | 632 | 6.945 | 7.099 | 9.166 | 170.125 |
| 3 | 632 | 6.941 | 7.154 | 10.844 | 188.535 |

Only the first interval of each trip exceeded the proposed 16.67 ms frame budget. That interval includes the initial build of 81 visible chunk columns. The capture measures elapsed time between render callbacks and includes driver pacing. It does not isolate mesh build cost or measure presentation latency at the display. The replay advances one simulation tick per route frame, so its wall-clock walking speed depends on frame pacing.

The [raw intervals](libgdx-rtx3050.csv) are in nanoseconds, in capture order. Each percentile uses the nearest rank within one run. Follow the [package and capture instructions](../../prototypes/libgdx/README.md#measure-frame-intervals) to repeat. The full [stack evaluation](../milestone-one-research.md#language-and-framework-decision) now includes a [matched Godot capture](first-trip-comparison.md) and still needs minimum-hardware runs, simulation cost, peak memory and edit-to-visible latency.
