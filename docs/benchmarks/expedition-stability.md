# Generator 9 expedition benchmark

**STAB-AC6.** Package the desktop client, then run two independent audio-enabled JVMs with the same seed and adapter. Check that the route exercises held mining, rain, a meal, diving and surfacing. Preserve frame intervals and process peak working sets in a fresh local folder. Run from the repository root with JDK 25 bin first on PATH.

```powershell
mvn -o -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/benchmark_frames.py prototypes/libgdx/build/expedition-01 --expedition --memory --adapter "RTX 3050"
```

The [desktop fixture](../../tests/ExpeditionProfile.java) uses seed 41027, 1280 × 720 and VSync. After 120 warmup frames it records 180 callback intervals per scene. The grove includes interrupted mining holds and scripted soil cues. The rainy shore includes streaming and eating. The final scene starts underwater with Space held. Scene transitions count toward the destination scene. Memory includes startup. Use a fresh output directory on each run.

## Measurements on 2026-12-13

Windows, RTX 3050 Laptop GPU, driver 621.47, OpenAL. The baseline and first candidate used the same fixture directly with the Windows memory wrapper. The final pair verified the packaged command and added assertions that cracking and submersion occurred.

| Build and run | Grove p95 ms | Rain p95 ms | Swim p95 ms | Worst frame ms | Peak MiB | Highest swimmer feet Y |
|---|---:|---:|---:|---:|---:|---:|
| Main d4f43df · 1 | 7.15 | 7.15 | 7.14 | 7.87 | 349.2 | 8.175 |
| Main d4f43df · 2 | 7.14 | 7.11 | 7.15 | 8.35 | 342.6 | 8.175 |
| Candidate b5138d8 · 1 | 7.14 | 7.10 | 7.10 | 9.66 | 345.7 | 6.600 |
| Candidate b5138d8 · 2 | 7.21 | 7.12 | 7.10 | 10.02 | 341.7 | 6.600 |
| Final command · 1 | 7.25 | 7.28 | 7.16 | 10.05 | 335.7 | 6.600 |
| Final command · 2 | 7.18 | 7.19 | 7.14 | 9.65 | 329.1 | 6.600 |

The surface is Y 7. The [shore fix](../specs/16-waterways.md#surface-control) kept feet submerged across all candidate runs. Frame medians stayed between 6.94 and 6.95 ms. The worst candidate frame was longer than the baseline maximum. These short, VSync-limited samples cannot establish a speedup, isolate each feature's cost or predict long-session memory growth. Repeat on the same adapter before attributing isolated spikes to gameplay.

## Stage E integration sample on 2026-12-19

Ran the expedition command above with a fresh output directory, memory tracking, JDK 25 and the RTX 3050 Laptop GPU. Both clients reported OpenAL. This measurement was taken during integration, before the final icon and recipe validation changes.

| Run | Grove p95 ms | Rain p95 ms | Swim p95 ms | Worst ms | Peak MiB | Peak swimmer Y |
|---|---:|---:|---:|---:|---:|---:|
| 1 | 7.13 | 7.09 | 7.10 | 8.05 | 354.7 | 6.600 |
| 2 | 7.10 | 7.11 | 7.07 | 8.76 | 356.4 | 6.600 |

These short runs retained the earlier swim limit and similar frame intervals. Peak memory exceeded the December 13 final samples. The route does not measure a populated Stage E camp, a long trip across regions or shared snapshot bandwidth. Repeat those scenarios before drawing a capacity conclusion.
