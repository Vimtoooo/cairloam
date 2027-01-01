# Mining efficiency

The owner approved work on [ME1](../roadmap.md#mining-efficiency-follow-up) on 2027-01-01. Initial durations are playtest values. Keep earlier generator timing and existing resource gates.

## Contact

**ME1-AC2.** Hold on stone, change from copper to iron or cobalt to starsteel after 200 ms, and keep holding. The next valid contact starts fresh. The old time cannot complete a break. Check a second slot with the same tool too. Losing the target, releasing the button and missing contact for over 300 ms keep the [original reset rule](20-mining-depth.md). Shared progress comes from the host.

## Hardness and tool choice

Base durations in milliseconds include sand 450, soil 600, clay 800, willow 1000, ordinary wood 1200 and pine 1400. A standard matching axe or spade takes a third of the base time, with a 100 ms minimum. Stone starts at 2200 before a required pick scales it to 50%, 36%, 30%, 23%, 17% or 12% in ascending tier order. Swift uses 18% and braced uses 36%. See [TripWorld](../../prototypes/libgdx/TripWorld.java) for the full material list.

**ME1-AC1.** In a generator 30 world, time a continuous hold on sand, soil, clay, each wood species and stone. The selected material determines the base time. An unsuitable tool ties bare hands and incurs no wear. Compare the first drop and remaining uses after an accepted break, a repeated request and a rejected harvest. Check cracks before completion and an empty target afterward.

**ME1-AC3.** Match axes to timber, wooden fittings and foliage, spades to sand, soil and clay, and picks to masonry, rock and ore. Keep the chisel requirement for veinstone. Use a shaped piece's actual material and the harvested species of a natural log. Keep player-built pieces removable. Bare hands cannot bypass tool requirements on natural deposits.

**ME1-AC4.** Compare flint, copper, iron, cobalt, ruby and starsteel picks on the same stone. Each successive tier breaks it faster. Keep the smith's choice between swift speed and braced durability. Higher efficiency cannot open a deposit locked behind a stronger pick. Check both a solo world and a hosted world after reconnecting.

## Axe and spade upgrades

**ME1-AC5.** Equip a basic axe or spade at a bench. Put an iron bar immediately left of shale to fit an iron edge. Repeat with a cobalt bar and shale on the iron tool. Each upgrade consumes one of each ingredient and restores 64 uses. The pack marks iron with II and cobalt with III. Reject missing benches, skipped tiers and repeats without consuming resources. See the [tool state proposal](../adr/0028-edges.md).

**ME1-AC6.** Compare the same pine or clay block at every tier. Iron takes one quarter of the base duration and cobalt takes one fifth, subject to the same minimum as the basic tool. Repair a worn tool with Mend gear. The quality must survive repair, storage, restart and reconnect. The last use breaks the tool.

## Player feedback

**ME1-AC7.** Enable the detailed HUD and hints. Hold primary input over a willow staircase with an iron axe. Expect Willow wood, Iron axe and 250 ms. With a spade, expect a suggestion to use an axe and 1000 ms. Let go to return to exploration guidance. A blocked deposit still explains its requirement. The time is the continuous contact threshold. Input sampling, drawing and round trips can delay the visible drop.

## Verification on 2027-01-01

The [regression test](../../tests/EfficiencyCheck.java) against main failed on the first copper-to-iron change. After the fix, the timer restarted for every tested slot, including two swift picks. A loopback desktop started a cobalt hold, switched to starsteel and broke stone, then mined pine and clay with upgraded tools. The restarted host retained one item per break and charged only the finishing tools.

For upgrade compatibility, compile main at `3aa3e5a` in a separate directory. Start disposable solo and hosted generator 30 worlds on seed 41027. Equip an axe with 33 uses and give the other seat a spade with one use. Save and load the fixtures with the new code. Both tools kept their condition and base quality. The new chest test also restored upgraded tools on their last use.

On seed 41027, alternate three logs for each axe and three ground materials for each spade. All six tools completed exactly 64 harvests, yielding 384 drops and breaking on their final use. These are the measured simulation thresholds in milliseconds.

| Material | Hands | Basic | Iron | Cobalt |
|---|---:|---:|---:|---:|
| Alder | 1200 | 400 | 300 | 240 |
| Pine | 1400 | 466 | 350 | 280 |
| Willow | 1000 | 333 | 250 | 200 |
| Soil | 600 | 200 | 150 | 120 |
| Sand | 450 | 150 | 112 | 100 |
| Clay | 800 | 266 | 200 | 160 |

Repeating the [original hold survey](../roadmap.md#mining-efficiency-follow-up) gave stone thresholds of 1100, 792, 660, 506, 374 and 264 ms with flint through starsteel. Bare hands were blocked. Flint to copper, copper to iron and cobalt to starsteel all restarted at the first contact value.

In `prototypes/libgdx` with JDK 25 on the path and `JAVA_HOME` set, the final package passed these checks.

```powershell
mvn -o -q package
python -u check_shared.py --rendered
python -u check_replay.py --rendered --jdk $env:JAVA_HOME
python -u check_home.py
python check_playtest.py
```

The [desktop check](../../tests/HomeDesktopCheck.java) upgraded a guest axe at a bench and confirmed the cost and condition. The crack test verified six faces, eight stages and occlusion. The root check `python scripts/check_docs.py` passed across 97 documents. Existing LWJGL JNI and Unsafe warnings remain. Balance, physical-network input latency and opening upgraded saves in earlier builds remain unverified.
