# River habitats

The [five acceptance scenarios](../roadmap.md#river-habitats) apply to generator 24. Use disposable expeditions. Keep the terrain generator and water simulation unchanged.

- F85-AC1. Follow both exits through a closure and reopening. Reject solids, falls and unsupported water. After drainage rest on the exposed floor.
- F86-AC1. Check repeatable wild sightings away from villages, a dry control and overlapping seats. Only the pasture animal offers trade.
- F87-AC1. Compare school and ordinary casts on land and aboard. A drained target or failed reel yields nothing.
- F88-AC1. Require an excavated pocket beside a shallow margin with a wet route to natural habitat. Seal and reopen before and after saving. Buckets alone cannot establish habitat.
- F89-AC1. Return by survey pin. A copied pin carries directions alone. Local observations survive drainage.

## Compatibility

Use desktop protocol 38 for host-selected wild otters and feeding sites. Rebuild these transient groups after loading. Reserve bits 11 through 13 of the existing personal journal word for observations. New builds read earlier saves. Earlier builds reject unfamiliar journal flags after a sighting. Keep the existing survey and catch formats.

## Play route

Enter seed 41027 in a disposable expedition. Leave roaming threats off. Look near (-208, 5, -200) for quiet water beside a shelf. On seed 7 try (-194, 6, 72). The first school depends on approach. Three fish and pale ripple marks identify a feeding cell without audio. Cast directly at that cell from shore or a stopped skiff. The float dips after 60 ticks, the same as the pasture pond. Ordinary casts take 150 to 240 ticks. Reel within 75 ticks.

For the test inlet on 41027, leave a shallow channel at (-208, 5, -201). Cut a pocket at (-208, 5, -202) through the block below the surface. Keep a solid floor below that, clear the air overhead and wall the sides. Let water enter from the source at Z -200. Close the channel with stone, then reopen it. No extra bucket is needed. The [fixture](../../tests/HabitatCheck.java) supplies exact block edits.

Within six blocks with a clear sight line, check **Field journal → River habitats**. Opening the field map focuses a visible refuge. Use Pin to save it as Fen refuge. Track, rename or share it like any other pin. A partner can navigate to the copy before seeing the site. Historical sightings stay checked when the current feeding indicator disappears.

## Host rules

- Swimmers search about 80 surface cells and validate the next step while moving. They reject falls, unsupported edges and blocked headroom. Dry animals rest on the exposed floor.
- Scan a strip per tick around each active seat. Wild otters share the 120 wildlife ceiling, with at most two per world. They have no trade target. Natural schools require slow, deep water near a shelf or bank at least 32 blocks from village centers. Up to eight schools and four refuges are grouped effects.
- An occupied refuge requires a mined lower block, a supported two-cell pocket, a solid bank, a shallow neighbor and a wet route of at most 12 steps to an active school. Check twice 30 ticks apart so distant flow cannot delay local recovery. Space refuge centers at least five blocks apart. Habitat operations leave terrain, irrigation and inventory alone.
- A desktop snapshot adds three count bytes, 12 per site and 44 per otter, at most 235 bytes. The host alone awards sightings and validates catches.

## Verification

From `prototypes/libgdx`, package with `mvn -o package`. Run `python check_shared.py --rendered` with the JDK bin directory first on PATH. On Windows use `--jdk` with the JDK root to bypass launcher processes that can leave a host holding its test lock. Run the replay and shared checks sequentially because replay rebuilds the package.

[HabitatCheck](../../tests/HabitatCheck.java) exercises a blocked fork from either seat, a drop, drainage and refill. The first implementation let a swimmer loop in a dead end until the search penalized backtracking. Independent runs found two shores on each seed. The other coordinates were (-160, 6, 206) and (-160, 6, -161), respectively. Cast checks inject a school at a known shore and skiff target and compare the real cast and reel actions. [RiverCheck](../../tests/RiverCheck.java) covers a full pack and reconnect. The inlet test uses natural inflow after two isolated bucket controls, a solo restart, shared pin transfer and a second-seat-first host restart. It checks identical occupied sites on both clients and personal credit only for the observer.

### Results on 2026-12-29

Offline packaging, `python check_replay.py --rendered`, `python check_shared.py --rendered --jdk <JDK-root>`, `python check_home.py` and `python check_playtest.py` passed on the final game code. A desktop capture near (-209, 5, -200) showed three fish, ripple marks, an otter, a duck and the feeding journal message together. The documentation check at the project root covered 78 files.

One overlapping home run failed the random-seed host seat or meadow assertion. Separate verification passed with explicit and random seeds. The failed seed was not captured, so the cause remains unresolved. The Windows Java launcher also left disposable hosts alive during a restart test. Closing those test processes and using the JDK directly resolved the lock failure. No live saves were used.

### Desktop measurements

[HabitatProfile](../../tests/HabitatProfile.java) uses the [Stage F approach](../benchmarks/stage-f-expedition.md) at 1280 × 720 with VSync, seed 41027, Challenging rules, night, 120 warmup frames and 180 samples per scene. Compile it with StageCCheck and VarietyCheck against the packaged classes and dependencies. Pass a fresh directory as its only argument. Values show baseline, F85 and all five features in order. Counts cover Wildlife actors. Bytes cover land, meadow, fishing and the new groups, a subset of the snapshot.

| Scene | Frame p95 in ms | Wildlife | Bytes |
|---|---|---|---|
| Village | 7.26 / 7.03 / 7.08 | 2 / 2 / 2 | 3628 / 3628 / 3631 |
| Pasture pond | 7.21 / 7.03 / 7.08 | 4 / 4 / 4 | 3726 / 3726 / 3729 |
| Natural outlet | 10.41 / 13.90 / 13.90 | 0 / 0 / 0 | 3498 / 3498 / 3569 |
| Outlet with another seat at the pond | 11.00 / 13.91 / 13.95 | 8 / 6 / 6 | 3922 / 3824 / 3895 |

The last scene adds a split-seat simulation tick in the same desktop process. It does not measure a second renderer or transport. Outlet p95 increased even at F85 with no ducks active there. Median intervals remained near 6.95 ms. Single runs cannot isolate the cause. Check pacing on another device, muted night cues, reduced motion and unaided discovery separately.
