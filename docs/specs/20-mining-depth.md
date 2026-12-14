# F1 · Mining depth

The owner approved this iteration on 2026-12-13. Keep [continuous contact and host validation](15-progressive-mining.md) and the permanent flint and copper unlocks.

## World-space feedback

**F1-AC1.** Start a valid hold and move across a block. Keep elapsed time as the visible face changes. Draw eight increasingly fractured stages on that face only. Removing the old screen-space spokes keeps the fracture attached to the world even when the crosshair is hidden. Other players see the mining swing.

The packaged seeded [desktop test](../../tests/CrackCheck.java) passed on JDK 25. Read back the framebuffer for all six face normals and eight stages. A nearer depth value hides the marks. Run with `python prototypes/libgdx/check_home.py` after packaging.

## Timing

- **F1-AC2.** Release, lose contact for over 300 ms, switch tools or target another block. The next hold starts fresh without an edit or award.
- **F1-AC3.** Time a stone hold with flint and then copper. Stone, copper and shale take 800 and 500 ms respectively. Ridgeglass takes 1000 and 650 ms. Cobalt takes 800 ms with copper. Soil and leaves stay at 300 ms and remaining eligible blocks at 500 ms.
- **F1-AC4.** Try bare hands on stone and flint on cobalt. Reject both before starting cracks. The chisel still gates veinstone.

The packaged [timing checks](../../tests/MaterialAudioCheck.java) passed with synthetic contact timestamps, tool changes and cancellation. Both clients use the same simulation rule, with the host timing shared holds.

## Condition and maintenance

- **F1-AC5.** Each successful pick-required harvest spends one use, up to 64 for flint and 128 for copper. Reject a full pack or duplicate intent without charging. Other blocks do not wear a pick.
- **F1-AC6.** Exhaust a pick and harvest shale. Keep the drop and the tool at zero remaining. Double the required hold on pick materials only. A copper upgrade starts sharp.
- **F1-AC7.** Place two shale horizontally at the bench to restore a worn pick. A full pick, missing bench or missing shale consumes nothing. Retain the chisel's one-shale repair.
- **F1-AC8.** Load an older save with an unlocked pick. Start sharp and preserve existing inventory and terrain. Reject wear above capacity.

[Pick checks](../../tests/PickCheck.java) passed for crafting, speed, shortages, rejected harvests, saved condition, a malformed counter and format 12 migration. The [strata fixture](../../tests/StrataCheck.java) now removes the format 13 trailer before reconstructing older layouts. The mesh replay suite passed on 2026-12-14.

## Shared mining

- **F1-AC9.** Hold on the same stone from both seats. Confirm one drop and one charge on the same seat.
- **F1-AC10.** Harvest ridgeglass as A, restart the host and join as B first. A retains the worn pick and B keeps independent equipment. No partial hold survives.

The [condition record](../adr/0006-pick-condition.md) describes migration and protocol limits. The packaged `python prototypes/libgdx/check_shared.py --rendered` passed both checks with disposable loopback worlds.

## Tool feedback and verification

- **F1-AC11.** Equip a pick. A bar beside the belt shows condition and the pack shows exact remaining uses. At or below 20% the warning appears. At zero the empty bar and notice explain the penalty. With reminders, crosshair and hints disabled and reduced motion enabled, the warning and mining feedback remain visible. The [pixel test](../../tests/PixelCheck.java) checks full, low and empty states. The [guest test](../../tests/HomeDesktopCheck.java) opens a bench, selects the second-page sharpening recipe and verifies the host restores the pick for two shale.
- **F1-AC12.** Package offline with JDK 25 and repeat the [existing integration commands](18-food.md#verification-on-2026-12-13). On 2026-12-14 the home, rendered shared, mesh replay, headless comparison and playtest launcher checks passed with disposable worlds.

Repeat the [stabilization benchmark](../benchmarks/expedition-stability.md) with a fresh output directory. On the same RTX 3050 Laptop GPU with audio and VSync, the two F1 runs produced these values.

| Run | Grove p95 ms | Rain p95 ms | Swim p95 ms | Worst ms | Peak MiB |
|---|---:|---:|---:|---:|---:|
| 1 | 7.25 | 7.20 | 7.16 | 10.10 | 335.6 |
| 2 | 7.18 | 7.15 | 7.16 | 10.18 | 334.8 |

The earlier final pair had p95 values from 7.14 to 7.28 ms and a worst frame of 10.05 ms. The short runs give no long-session guarantee. For human review, follow a face across a corner, release early, compare flint with copper and try finding the sharpening recipe from the low warning. Record whether the duration and maintenance cost feel appropriate.
