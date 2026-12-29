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

### Weather route

Create a generator 28 expedition on seed 7. Around midnight compare the snowy surface at X 91, Z 230 with the next column east at X 92. Snow drifts slowly across the first view. Rain slows sprinting and thunder is possible in the next. Check the HUD and use a roof for cover. Turning off weather particles or enabling reduced motion removes moving flakes. Snow has no accumulation or cold damage.

The shared clock keeps the [existing storm schedule](22-world-expansion.md#f6-weather). During the wet period, flowering meadows receive lighter rain without local strikes. Pine forests and swamps can have thunderstorms with mist. Swamp mist is denser. Mountain peaks receive snow. Deserts stay dry and clear. Compare the swamp and desert again around dawn. Nearby lightning can be seen or heard across a boundary.

[WeatherCheck](../../tests/WeatherCheck.java) compares the two sides, an exposed strike and a panel roof, replaced wood, rain at a remote fire, a desert host with an active guest in the swamp and generator 27 weather. Two loopback clients start apart and reconnect B first. The test then aligns their local clocks and viewpoints to compare exactly the same sample. [LandscapeDesktopCheck](../../tests/LandscapeDesktopCheck.java) counts visible flakes at the seed 41027 summit and checks reduced motion, disabled particles and indoor cover.

### Combined verification

On 2026-12-29 the offline package and the rendered replay and shared suites passed on JDK 25 using the [commands below](#verification). The home and playtest checks passed with `python check_home.py` and `python check_playtest.py`. All 85 documents passed link checks. The shared suite includes RegionalCheck and WeatherCheck. Both seeds produced the two panels and recovered them after placement and reload. Two clients received one pine log in total after restart. The final standalone WeatherCheck also checked remote fire extinction and the two client views at an aligned tick.

The extended landscape fixture ran separately after replay. At 800 by 450 the outdoor snow overlay had 957 bright pixels. Reduced motion, disabled particles and a roof each gave zero. The existing LWJGL JNI and Unsafe warnings remain. Tests used local connections and direct fixture positioning. A walk from camp, perceived fog density and latency between physical machines still need player observation.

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
