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
