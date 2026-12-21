# Stage F expedition review

Tested the packaged game from main `70b7158` on 2026-12-19. The reviewed PR #118 tree matched main and only the roadmap and state changed since `5a94f64`. Use disposable worlds with seed 41027 and matching desktop protocol 15 clients. Keep any existing saves separate.

## F43 to F46 route and performance

Run from the project root on Windows with JDK 25 first on PATH. Choose a new output directory each time.

```powershell
mvn -o -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/benchmark_frames.py prototypes/libgdx/build/stage-f-review --stage-f --memory
```

The first offline build lacked a cached Maven resources plugin. The normal Maven package command fetched the missing dependencies. The [benchmark runner](../../prototypes/libgdx/benchmark_frames.py) saves frame intervals and peak process working sets. [StageFProfile](../../tests/StageFProfile.java) uses the current generator, Challenging rules, VSync, 1280 x 720 and F3 off. The camp sits on a raised platform crossing a region boundary. It has a bound bed, a bench, a chair and 32 named cabinets. The fixture supplies ingredients, tracks a furnishing, checks the recipe list and crafts equipment.

The test opens a shaft through a generated cistern roof, places four ladder segments, descends, introduces a night prowler, guards after its warning, restores a discovered ridge observatory and follows the compass across the boundary to within two displayed metres of the bed. It places the spindle at camp. The test jumps between distant locations and advances extra simulation steps for movement and combat. It measures scene rendering and streaming. It cannot establish natural encounter frequency, travel time, resource balance or how easily a player learns the controls.

Two pairs of independent JVMs ran on an RTX 3050 Laptop GPU, driver 621.47. After 120 warmup frames, each scene had 180 callback intervals including entry. Each value below is the 95th percentile in milliseconds.

| Run | Camp | Cistern | Rush | Ridge | Return | Worst frame | Peak MiB |
|---|---:|---:|---:|---:|---:|---:|---:|
| 1 | 7.33 | 7.43 | 7.26 | 7.22 | 7.23 | 10.16 | 379.4 |
| 2 | 7.20 | 7.31 | 7.28 | 7.32 | 7.23 | 9.28 | 367.4 |
| 3 | 7.20 | 7.48 | 7.20 | 7.30 | 7.33 | 12.17 | 376.2 |
| 4 | 7.20 | 7.40 | 7.11 | 7.11 | 7.13 | 12.99 | 370.5 |

All four solo saves grew from 13,322 bytes to 67,231 after camp setup and 71,975 after the trip. A separate capture run showed the blocked prowler cue, the restored star above the ridge and the home compass. Screenshot writes were excluded from the timing runs. These measurements apply to this workload and hardware only. The [older benchmark](expedition-stability.md) uses different terrain and scenes.

## F37 to F42 shared checks

[StageFCampCheck](../../tests/StageFCampCheck.java) joins B first and counts incoming game bytes consumed by each desktop after joining. Two seats repeatedly look around with no new edits and a 50 ms delay between request pairs. This excludes transport overhead, handshake, initial terrain transfer and active inventory transactions.

| Named cabinets | Pairs | Bytes per reply per seat | Shared save before / after in bytes |
|---|---:|---:|---:|
| 0 | 100 | 7,188 | 13,315 / 21,716 |
| 32 | 440 | 7,978 | 63,289 / 71,690 |

Each seat received 790 additional bytes per idle reply in the populated case. With 32 cabinets the first seat ate and recovered one heart for one food while the second stayed injured at four food. The test queried 32 labeled cabinets 10,000 times and checked that all 64 separated stacks and intervening gaps per cabinet survived reopening.

The longer check advanced one simulated hour at 60 ticks per second on Peaceful at a stationary camp. Every simulated second it withdrew clay, refreshed the index, checked the result and returned the clay. It saved every minute and reloaded at minutes 1, 15, 30, 45 and 60. The solo save was 67,618 bytes at minute 1 and 67,630 at all four later samples. This checks storage stability during repeated operations. It does not establish long-session graphics memory behavior or continuous exploration growth.

## Regression checks

The rendered replay, shared suite, home suite and playtest harness passed. The first shared run stopped at the two-window midnight lighting check. The complete rerun passed including both torch views. The reason for the first failure remains uncertain. Existing LWJGL JNI and deprecated API warnings appeared. The suites cover key assignment round trips, text entry, recovery and stale supply results. See the [roadmap](../roadmap.md#stage-f) for the three player reviews.

## First-time and guided review

Run `python prototypes/libgdx/playtest.py stage-f prototypes/libgdx/build/player-01` with a new directory per player. The [session launcher](../../prototypes/libgdx/playtest.py) isolates the profile, prints the goal and prepares an observer worksheet. The [harness check](../../prototypes/libgdx/check_playtest.py) passed prompt ordering and directory protection. Do not commit notes or saves.

Record the unaided outcome first. The default Standard world disables roaming threats. For the guided night encounter, use Pause > World Settings and enable roaming threats or choose Challenging. Check physical key reach, readability with sound muted, reduced motion, the cost of preparing supplies, shield timing, climbing and the complete walk back without F3. Repeat the shared checks separately with two players. Record skipped tasks as unobserved.

The owner completed the expedition objectives and [approved Stage F closure](../roadmap.md#stage-f) on 2026-12-21. Independent first-time and two-player observations are separate follow-up research.
