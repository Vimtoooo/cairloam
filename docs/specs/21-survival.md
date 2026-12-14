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

## F4-AC1 · Reed hares

Four original meadow hares move on dry soil, avoid occupied cells and flee the nearer active player within 3.5 blocks. Check the same position and hop phase after reopening mid-stride. A barrier ahead cancels a step. Existing ridge and night encounters retain their own rules. Fences await F7.

Packaged checks passed a nearby player's approach, a newly blocked path, dry footing and a mid-hop restart. The host advances the population once for both seats and stops when empty.

## F4-AC2 · Hunt and gather

Aim at a visible reed hare within four blocks and press H. The host checks sight, range, seat intent and animal identity. A successful hunt grants one raw meat. With a full pack, a portion remains in the world. Aim at it and press H after freeing space. Recovery begins at collection and takes 10,800 active ticks.

The packaged loopback test submits competing claims and restarts with B first. The first player retained the only meat and the animal stayed absent. The solo check passed a blocking wall, a full pack, reloading an uncollected portion and timed recovery.

## F4-AC3 · Eat the catch

Select raw meat and press G for one food point, or use the campfire's Roast meat pattern and take one cooked portion for three points. Preserve the six-point cap. The focused nutrition test and direct guest cooking test passed. Both cooking paths spend the input only on successful collection.

## Verification on 2026-12-14

After the offline JDK 25 package, run these commands from the repository root with disposable worlds.

- `python prototypes/libgdx/check_shared.py --rendered` passed two-client recovery, personal crafting, equipment, storage and interrupted publication. A workbench compatibility regression was fixed by restricting the new station history check to campfires. The final non-rendered rerun included a stale crop harvest with a seed selected, competing meat claims and reverse-order rejoining.
- `python prototypes/libgdx/check_home.py` passed the guest campfire menu, consumption and the [rendered scene](../../tests/PixelCheck.java) including right-click harvesting. Storage now uses three rows to keep meat and food slots clear of the belt.
- `python prototypes/libgdx/check_replay.py --mesh-order` passed the legacy and generator 10 routes and desktop agreement with headless play. The full replay and rendered shared runs preceded the final texture pass. Home checks and the benchmark were repeated afterward.
- `python prototypes/libgdx/check_playtest.py` passed the observer workflow. Human evidence for discovery, balance, hunting feel and multiplayer visibility is pending.

The [expedition benchmark](../benchmarks/expedition-stability.md) on the RTX 3050 with audio produced grove, rain and swim p95 times of 7.19, 7.22 and 7.18 ms on the first run and 7.22, 7.20 and 7.17 ms on the second. Worst frame was 10.71 ms. Peak working sets were 343.0 and 341.9 MiB. The [F1 runs](20-mining-depth.md#tool-feedback-and-verification) peaked near 336 MiB. These short samples do not establish long-term costs or measure a full 256-patch farm.
