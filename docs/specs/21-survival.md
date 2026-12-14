# Stage B · Survival

Approved for implementation on 2026-12-14. Use new solo and shared expeditions with the [meadow state proposal](../adr/0007-meadow-state.md). [StageBCheck](../../tests/StageBCheck.java) runs in `python prototypes/libgdx/check_shared.py` after packaging.

## F3-AC1 · Foraging

Right-click the soil beneath berries on open ground or orange mushrooms under leaves near camp. A full pack leaves the patch ready. A successful harvest starts a 7,200-tick regrowth period. Select the food and press G for one point. At full hunger, spend nothing. Otherwise keep the two-leaf greens shortcut for non-food slots. Foraged items cannot be placed as blocks.

Focused package checks passed harvest, rejection, eating and save recovery. Preserve the generator 9 first-time hunger study separately.

## F3-AC2 · Farming

Right-click under pale wild seed heads, select a seed and right-click clear soil. One seed produces a sprout, green stalks after 2,700 active ticks and golden grain after 5,400. Use the same action to harvest one grain and one seed. Mining the supporting soil clears the plant. The shared host distinguishes planting from harvesting to prevent a second harvester spending a seed on a stale target.

Focused checks passed mid-growth reopening, early harvest rejection, a full pack and final yield.

## F3-AC3 · Cook at camp

In the hand grid place two alder wood side by side above two stone. Place the campfire and open it with right-click. Select Mushroom stew, using grain to the left of a mushroom. Cook and take spends one of each for a four-point meal. There is no fuel, waiting period or automatic consumption.

Packaged checks passed crafting, placement, reopening, inventory capacity, missing station and nutrition. The station filters available recipes and shared crafting revalidates the ray and intervening station edits.
