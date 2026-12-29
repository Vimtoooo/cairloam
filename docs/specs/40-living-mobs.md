# Living mobs

The owner requested original pixel skins and animation for every mob on 2026-12-28 after [natural flow](39-natural-flow.md). This is a presentation change. Keep hit tests, saves, simulation clocks, spawn rules and multiplayer messages unchanged.

- M-AC1. Render every wildlife, pasture, settlement, encounter and patrol kind, the ridge grazer and both hare coats. Each must have distinct pixel artwork and a recognizable silhouette. Include a check for an accidentally repeated skin.
- M-AC2. Advance the clock with the camera fixed. Each actor changes pose. Replay the same instant after drawing another pose and require the original pose again. Idle residents keep their feet planted. The title grazer walks too.
- M-AC3. Compare tame and wild hares, a young hare, shorn ram and fitted yak. Preserve size, collar and harvest cues. Winding up a strike changes posture while the existing warning geometry remains visible. Never animate a meat drop.

## Rendering and verification

[MobSkin](../../prototypes/libgdx/MobSkin.java) builds four pixel tiles per coat. [MobRig](../../prototypes/libgdx/MobRig.java) groups the boxes around local pivots. A renderer reuses each model and calculates its pose afresh for every submission. World clocks drive the pose without adding state to a save. The menu uses its own elapsed time. This replaces the rigid animal meshes and their retired grayscale sheets. Terrain props, loot and player skins keep their previous paths.

From `prototypes/libgdx` run `python check_replay.py --rendered`. [MobDesktopCheck](../../tests/MobDesktopCheck.java) draws two views of 22 skins with extra panels for a fitted yak and young hare. The check found distinct skin hashes, moving joints, repeatable poses and changed pixels in all 24 panels. It also checks idle feet, strides, panniers and five encounter windups. The gallery is framed for detail, so panel sizes do not represent relative world scale.

The rendered replay, home and playtest checks passed. Run `python check_shared.py --rendered` after packaging completes. A concurrent rebuild interrupted the first run. The rerun passed through the two-window restart. For the [water reproduction](39-natural-flow.md), place the camera at (381.5, 9.6, -401.5), yaw -2.08 and pitch -0.46 radians after 120 ticks. The desktop view showed a cascade entering the lower channel. This was a seeded reproduction. No live save was opened. Frame cost in a crowded village and every encounter at night remain manual checks.
