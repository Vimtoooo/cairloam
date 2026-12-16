# Field pack and patterned crafting

The owner requested finite inventory slots, a different workbench and revised crafting and acquisition after M4 merged. This iteration uses Cairloam's existing materials and a slate-inlaid clay work surface. The 18-slot capacity, stack size of 32 and recipe costs are implementation choices for playtesting.

## Recipes

The [Stage D follow-up](23-quality-of-life.md#inventory-follow-up) supersedes the original drawing controls. A manual cell holds a stack. Each craft spends one unit per occupied cell. Patterns may shift within the grid. Selecting a named recipe previews its requirements without moving items. Tools retain their existing equipment and durability state.

| Result | Station | Pattern |
|---|---|---|
| Masonry | Hand or bench | Two amber beside each other |
| Workbench | Hand or bench | Four soil in a square |
| [Torch](02-exploration.md#torchlight) | Hand or bench, expedition | One amber above one soil |
| Flint pick | Hand or bench, ridge world | One flint |
| Storage box | Bench | Two soil separated by a gap, with one masonry directly beneath the gap |
| Masonry from shale | Bench | Three shale in one row |
| Shale chisel | Bench | Two shale in one column |
| Repair | Bench | One shale, with a worn or depleted chisel |
| [Sharpen pick](20-mining-depth.md#condition-and-maintenance) | Bench | Two shale side by side, with a worn or dull pick |

A miner can build the first bench from surface soil. Amber supplies early masonry. Once the player has earned a pick, the ridge supplies shale for further masonry and storage boxes. The storage recipe supersedes the B3 inventory shortcut. The older B3 and B4 specifications retain the evidence from those iterations.

The [ridgeglass trail marker](11-trail-marker.md) adds a data-authored bench pattern to this set.

## Acceptance

- **P1-AC1.** In a fresh world the slots start empty. Gather material. Fill a matching stack to 32, then occupy the next empty slot. Swap a reserve stack with the active belt slot, save and reopen with identical slot order, quantities and belt position.
- **P1-AC2.** With every slot occupied, try to mine a different material. The block remains and tool condition is preserved. When only part of a loose pile fits, leave the excess in the world. A craft whose ingredients fit but whose output has no space preserves the ingredients.
- **P1-AC3.** Use the hand grid to make a placeable bench. Try a bench-only recipe away from the bench, then craft it at the placed bench. Missing ingredients, an incomplete pattern and a repeated intent award nothing extra. A storage-box transfer moves the clicked pack stack up to available space, with a right-click moving half rounded up.
- **P1-AC4.** Load a format-5 world with more material than the new bag can carry. The carried quantity and the excess pile sum to the original count. Reopen the migrated format-6 save without duplicating that pile.
- **P1-AC5.** Two graphical clients competing for one amber receive one total unit. Both see the host's terrain edit and their own ordered pack. At the time of P1, workbench placement, storage and crafting were solo features. [Shared worlds](08-shared-worlds.md) now support them.

## Ingredient preview

The pattern preview originally shared P1-AC6 with pointer centering. P1-AC9 now identifies the preview and P1-AC6 retains its original meaning.

- **P1-AC9.** Choose a pattern or draw it by hand. Highlight the matching recipe and list each material once with amounts carried and required. Count both belt and reserve stacks. An unmatched pattern clears the preview. A storage box shows its own contents.
- **P1-AC7.** Select a recipe with two missing ingredients. Both shortages are visible before taking the result. A failed click preserves the pack. After a successful craft, show the new counts. Sufficient ingredients alone cannot override a full pack, an unavailable tool or a station restriction.
- **P1-AC8.** At a shared bench use only the local player's supplies. Recalculate after the host responds. A changed workbench pattern must update the preview without changing client code.

The **Have / need** strip uses the same material costs as the recipe matcher. Green counts mean the player carries enough of that material. Orange counts show a shortage. The result panel still explains tool and capacity restrictions. For custom recipes using more than three distinct materials, hover over an icon to see its name. Ingredient counts exclude storage, loose items and other players.

### Checks on 2026-12-12

Run these commands in sequence on a desktop with disposable worlds. The [preview check](../../tests/SupplyPreview.java) samples the colors in the count columns. The inventory assertions verify quantities separately.

- `python prototypes/libgdx/check_replay.py --mesh-order` passed the [full pack counterexample](../../tests/FieldBagCheck.java) and [rendered crafting sequence](../../tests/PackDesktopCheck.java). Torch showed both shortages, then 33/1 soil across two stacks and 1/1 amber. Crafting left 32 soil and no amber. Erasing the pattern cleared the preview.
- `python prototypes/libgdx/check_home.py` passed the [trail marker check](../../tests/TrailMarkerDesktopCheck.java) with two ingredients and again with a three-ingredient replacement recipe.
- `python prototypes/libgdx/check_shared.py --rendered` passed the [two-player bench check](../../tests/SharedDesktopCheck.java). The second player saw sufficient amber before crafting masonry and a shortage after the host replied.

A separate 1280 by 720 visual check used a disposable nine-material marker recipe and 500 soil. The compact row fit after allowing extra width for three-digit counts. The solo desktop check also passed after that adjustment. No recipe cost, save format or shared message changed.

## Verification

Use the [headless and rendered suite](../../prototypes/libgdx/check_replay.py) with `--mesh-order`, and the [two-client check](../../prototypes/libgdx/check_shared.py) with `--rendered`. The [capacity and migration fixture](../../tests/FieldBagCheck.java) supplies oversized legacy stock and tests an output that cannot fit. The [desktop input check](../../tests/PackDesktopCheck.java) covers the successful and rejected hand recipe, the bench output, harvesting, repair and moving items through storage. Human usability and balance remain open.

**P1-AC6.** Press E in solo or shared play. The inventory opens with the free pointer at the center of the current game window. Moving the mouse can then reach any slot. Close and reopen to center it again.
