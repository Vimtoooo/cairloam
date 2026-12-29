# Living Wilderness

## LW1-AC1

Create fresh solo and hosted worlds for 7 and 41027. Repeat each creation. Compare region boundaries, surface materials and tree shapes across both seats and solo. Find snowy mountains, pine forest, desert, swamp and flowering meadow on each seed. Check separate dry starts and restart with the second seat first. A different seed must change the terrain.

Reopen the [generator 26 controls](../adr/0022-wilderness.md) after the change. A missing stone edit, changed terrain sample or blocked descent fails the check even if the new biomes appear.

## LW2-AC1

On both seeds, harvest wild pine and swamp willow, meadow flowers and swamp reeds. Return home, split logs into standard planks or combine them with plants for decorative panels. Place a panel, reload and recover it. Check the flint pick in both camps. Compete for a trunk on two clients. A full pack must preserve the harvest and replacing a block must never regenerate its plant.

### Regional crafting route

Use generator 28 and matching protocol 42 builds. Dig beneath the flowers and cut two pine logs at the [LW1 locations](#play-route). Find a willow at (-238, 9, -157) on seed 7 or (-221, 9, -112) on 41027. Dig the clay or soil beneath swamp reeds for rushes. In the hand grid, put a blossom above pine for two rose panels or a rush above willow for two woven panels. One log alone gives two ordinary planks. The starter route still has alder and the flint pick still takes one flint.

[RegionalCheck](../../tests/RegionalCheck.java) covers both routes, partial inventory capacity, replacing the flower bed, panel recovery, generator 27 alder drops and competing clients on seed 7. The host publishes a single trunk removal and both players retain their inventory across a B-first restart.

## LW3-AC1

Cross from wet lowland to a snowy peak during the same storm. Compare two clients together, apart and after reconnect. Verify morning fog, desert conditions, reduced motion, shelter and lightning safety for player construction. A dry or snowy host must not disable strikes at an exposed wet guest.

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

In generator 27, snow and flowers are visual details. Mining a snowy crest yields shale. Pines in that generator yield ordinary wood. See [LW2](#lw2-ac1) for the new harvests.

## Verification

Run `mvn -o package` in `prototypes/libgdx` with JDK 25. Run `python check_replay.py --rendered` and then `python check_shared.py --rendered` sequentially. The latter runs [BiomeCheck](../../tests/BiomeCheck.java). Run `python scripts/check_docs.py` from the root.

For each seed the check samples 7,225 columns and eleven tree layers, then compares 21 east-west transects in reverse X order. Each of two fresh hosts starts with seat A and restarts with B first. The legacy check compares against the pre-change fingerprints and walks the recorded path cells for dry clearance. The initial development run also reopened the actual pre-change solo files. The regular suite creates disposable controls with generator 26.

**2026-12-29.** The offline package, rendered replay and shared suites passed. An early rebuild during the shared suite interrupted class loading. The sequential rerun passed. The final standalone BiomeCheck also reopened hosted generator 26 controls with B first and checked both seats. Both seeds retained their solo edits, sampled terrain and cave clearance. All 84 documents passed link checks.

The seed 7 desktop camera at noon showed all five surfaces along the route. The first nearby snow sample was a small outcrop, so the route now favors larger patches. LWJGL reported JNI and deprecated Unsafe warnings. Physical network latency and unaided player recognition remain untested.
