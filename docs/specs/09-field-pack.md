# Field pack and patterned crafting

The owner requested finite inventory slots, a different workbench and revised crafting and acquisition after M4 merged. This iteration uses Cairloam's existing materials and a slate-inlaid clay work surface. The 18-slot capacity, stack size of 32 and recipe costs are implementation choices for playtesting.

## Recipes

Each occupied pattern cell represents one unit. A pattern may shift within the grid. Click a pack material to draw with it or select a named pattern as a guide. Ingredients stay in their slots until the player takes the result. Tools retain their existing equipment and durability state.

| Result | Station | Pattern |
|---|---|---|
| Masonry | Hand or bench | Two amber beside each other |
| Workbench | Hand or bench | Four soil in a square |
| Flint pick | Hand or bench, ridge world | One flint |
| Storage box | Bench | Two soil separated by a gap, with one masonry directly beneath the gap |
| Masonry from shale | Bench | Three shale in one row |
| Shale chisel | Bench | Two shale in one column |
| Repair | Bench | One shale, with a worn or depleted chisel |

A miner can build the first bench from surface soil. Amber supplies early masonry. Once the player has earned a pick, the ridge supplies shale for further masonry and storage boxes. The storage recipe supersedes the B3 inventory shortcut. The older B3 and B4 specifications retain the evidence from those iterations.

The [ridgeglass trail marker](11-trail-marker.md) adds a data-authored bench pattern to this set.

## Acceptance

- **P1-AC1.** In a fresh world the slots start empty. Gather material. Fill a matching stack to 32, then occupy the next empty slot. Swap a reserve stack with the active belt slot, save and reopen with identical slot order, quantities and belt position.
- **P1-AC2.** With every slot occupied, try to mine a different material. The block remains and tool condition is preserved. When only part of a loose pile fits, leave the excess in the world. A craft whose ingredients fit but whose output has no space preserves the ingredients.
- **P1-AC3.** Use the hand grid to make a placeable bench. Try a bench-only recipe away from the bench, then craft it at the placed bench. Missing ingredients, an incomplete pattern and a repeated intent award nothing extra. A storage-box transfer moves the clicked pack stack up to available space, with a right-click moving half rounded up.
- **P1-AC4.** Load a format-5 world with more material than the new bag can carry. The carried quantity and the excess pile sum to the original count. Reopen the migrated format-6 save without duplicating that pile.
- **P1-AC5.** Two graphical clients competing for one amber receive one total unit. Both see the host's terrain edit and their own ordered pack. The shared meadow supports movement and mining. Workbench placement, storage and crafting are single-player features.

## Verification

Use the [headless and rendered suite](../../prototypes/libgdx/check_replay.py) with `--mesh-order`, and the [two-client check](../../prototypes/libgdx/check_shared.py) with `--rendered`. The [capacity and migration fixture](../../tests/FieldBagCheck.java) supplies oversized legacy stock and tests an output that cannot fit. The [desktop input check](../../tests/PackDesktopCheck.java) covers the successful and rejected hand recipe, the bench output, harvesting, repair and moving items through storage. Human usability and balance remain open.

**P1-AC6.** Press E in solo or shared play. The inventory opens with the free pointer at the center of the current game window. Moving the mouse can then reach any slot. Close and reopen to center it again.
