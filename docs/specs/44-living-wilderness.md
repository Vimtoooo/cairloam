# Living Wilderness

## LW1-AC1

Create fresh solo and hosted worlds for 7 and 41027. Repeat each creation. Compare region boundaries, surface materials and tree shapes across both seats and solo. Find snowy mountains, pine forest, desert, swamp and flowering meadow on each seed. Check separate dry starts and restart with the second seat first. A different seed must change the terrain.

Reopen the [generator 26 controls](../adr/0022-wilderness.md) after the change. A missing stone edit, changed terrain sample or blocked descent fails the check even if the new biomes appear.

## Play route

Start a new expedition with generator 27. Use desktop protocol 41 on both peers. Coordinates below are surface blocks (X, Y, Z). Approach the pine from the side and the swamp from dry ground.

| Look for | Seed 7 | Seed 41027 |
|---|---|---|
| Sand in the desert | (90, 8, 196) | (-88, 13, -166) |
| Blossoms in a flowering meadow | (198, 15, 284) | (-52, 15, -192) |
| Tall pine with tiered branches | (-32, 13, 310) | (-22, 12, -186) |
| Snow on a mountain crest | (84, 34, 254) | (-30, 45, 186) |
| Shallow swamp over clay | (-198, 5, -120) | (-128, 3, -212) |

The teaching route retains its starter grove. Beyond it, a seed-dependent boundary starts between 80 and 112 blocks north and south. Existing named districts, lakes and channels take priority. Elevation selects mountain crests. A moisture field separates dry sand, flowering grassland, dense pine stands and low wet ground. Swamp water below level six uses the same source and runoff checks as Reedfen.

Snow and flowers are visual details. Mining a snowy crest yields shale. Pines currently yield ordinary wood. Regional harvests belong to [LW2](../roadmap.md#living-wilderness).

## Verification

Run `mvn -o package` in `prototypes/libgdx` with JDK 25. Run `python check_replay.py --rendered` and then `python check_shared.py --rendered` sequentially. The latter runs [BiomeCheck](../../tests/BiomeCheck.java). Run `python scripts/check_docs.py` from the root.

For each seed the check samples 7,225 columns and eleven tree layers, then compares 21 east-west transects in reverse X order. Each of two fresh hosts starts with seat A and restarts with B first. The legacy check compares against the pre-change fingerprints and walks the recorded path cells for dry clearance. The initial development run also reopened the actual pre-change solo files. The regular suite creates disposable controls with generator 26.

**2026-12-29.** The offline package, rendered replay and shared suites passed. An early rebuild during the shared suite interrupted class loading. The sequential rerun passed. The final standalone BiomeCheck also reopened hosted generator 26 controls with B first and checked both seats. Both seeds retained their solo edits, sampled terrain and cave clearance. All 84 documents passed link checks.

The seed 7 desktop camera at noon showed all five surfaces along the route. The first nearby snow sample was a small outcrop, so the route now favors larger patches. LWJGL reported JNI and deprecated Unsafe warnings. Physical network latency and unaided player recognition remain untested.
