# Living mobs

The owner requested original pixel skins and animation for every mob on 2026-12-28 after [natural flow](39-natural-flow.md). This is a presentation change. Keep hit tests, saves, simulation clocks, spawn rules and multiplayer messages unchanged.

- M-AC1. Render every wildlife, pasture, settlement, encounter and patrol kind, the ridge grazer and both hare coats. Each must have distinct pixel artwork and a recognizable silhouette. Include a check for an accidentally repeated skin.
- M-AC2. Advance the clock with the camera fixed. Each actor changes pose. Replay the same instant after drawing another pose and require the original pose again. Idle residents keep their feet planted. The title grazer walks too.
- M-AC3. Compare tame and wild hares, a young hare, shorn ram and fitted yak. Preserve size, collar and harvest cues. Winding up a strike changes posture while the existing warning geometry remains visible. Never animate a meat drop.
- M-AC4. Circle a stationary animal in sunlight at both extremes of its breathing cycle. Every joint should use the same light as the animal. Queue a second animal with the same skin in deep shade and verify that the two keep separate brightness levels.

## Rendering and verification

[MobSkin](../../prototypes/libgdx/MobSkin.java) builds four pixel tiles per coat. [MobRig](../../prototypes/libgdx/MobRig.java) groups the boxes around local pivots. A renderer reuses each model and calculates its pose afresh for every submission. World clocks drive the pose without adding state to a save. The menu uses its own elapsed time. This replaces the rigid animal meshes and their retired grayscale sheets. Terrain props, loot and player skins keep their previous paths.

From `prototypes/libgdx` run `python check_replay.py --rendered`. [MobDesktopCheck](../../tests/MobDesktopCheck.java) draws two views of 22 skins with extra panels for a fitted yak and young hare. The check found distinct skin hashes, moving joints, repeatable poses and changed pixels in all 24 panels. It also checks idle feet, strides, panniers and five encounter windups. The gallery is framed for detail, so panel sizes do not represent relative world scale.

The rendered replay, home and playtest checks passed. Run `python check_shared.py --rendered` after packaging completes. A concurrent rebuild interrupted the first run. The rerun passed through the two-window restart. For the [water reproduction](39-natural-flow.md), place the camera at (381.5, 9.6, -401.5), yaw -2.08 and pitch -0.46 radians after 120 ticks. The desktop view showed a cascade entering the lower channel. This was a seeded reproduction. No live save was opened. Frame cost in a crowded village and every encounter at night remain manual checks.

## Lighting during animation

On 2026-12-29 the owner reported black patches while circling animals. The gallery used a different shader from the world. The new M-AC4 check draws a goat at four angles in [the expedition renderer](../../prototypes/libgdx/ExpeditionSky.java), freezing the animation at ticks 26 and 77 on a flat stone platform.

The torso pivot moves 0.012 blocks above and below the actor origin. [Terrain lighting](../../prototypes/libgdx/TripTerrain.java) used each joint's transformed position. The downward pose sampled solid stone. On the original build the red channel on the same goat flank fell from 206 to 33. The hare torso also read the fully shaded code 72 in sunlight. Camera movement alone was unnecessary.

[MobRig](../../prototypes/libgdx/MobRig.java) now captures a single cell just above the actor origin when it submits the posed model. Each submission retains its own immutable position. The original textures, breathing motion and terrain shadows remain intact. One animal has uniform environmental lighting even when its head crosses a shadow boundary.

Run `python check_replay.py --rendered` from `prototypes/libgdx`. The rendered replay passed. The goat kept its coat across all four views and both poses. For each of 22 skins the test queues a second instance in an enclosed chamber before checking both sets of parts. All sunlit and shaded samples matched, and the existing 24 animated panels passed.
