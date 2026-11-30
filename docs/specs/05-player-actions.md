# B2 · Move, equip and build

The owner requested a player-action plan and a playable inventory after B1 merged. B2 and [B3](06-gather-and-store.md) have merged. [B4](07-craft-and-harvest.md) is implemented for review.

| Milestone | Player outcome | Acceptance scenario |
|---|---|---|
| B2 · Movement and pack | Sprint, crouch at an edge, select a material and build directly from the pack. | Cross the meadow, sneak to a ledge, crouch through a one-block opening and place a selected stack against a face. |
| B3 · Gather and store | Drop and pick up item stacks. Build a storage box, split a stack and transfer it. | Move half a stack into a box and reopen the save. Breaking a full box returns its contents once. |
| B4 · Craft and harvest | Discover recipes at a workbench and choose tools for different materials. | Craft a tool from gathered ingredients, use it to harvest a harder block and repair it when worn. Unavailable recipes explain the missing ingredient. |

B3 builds on B2 inventory selection and needs persistent item entities and containers. B4 builds on B3 transfers and needs recipe definitions and persistent tool condition. Review each playable outcome before scheduling the next.

- **B2-AC1.** Over equal fixed ticks on flat land, forward sprint outruns walking. Crouch takes priority, lowers the camera and collision height, and stops grounded movement at unsupported edges. Releasing crouch under a low ceiling leaves the player crouched until there is room.
- **B2-AC2.** The hotbar shows six material icons, quantities and selection. Open the pack to inspect all materials and equipped tool. Click a slot, close the pack and place that material. Opening and closing the pack consumes the input and pauses the single-player simulation.
- **B2-AC3.** Craft from the pack using existing recipes and item counts. Middle-click a visible block to select that material when owned. Picking an unowned block grants nothing.

## Verification

The [movement check](../../tests/PlayerMovementCheck.java) measured 5 blocks walking, 7.5 sprinting and 1.8 crouching over 60 ticks. It checked ledge support, tunnel clearance and reopening a world under a low ceiling.

On the RTX 3050 Laptop GPU, `python prototypes/libgdx/check_replay.py --mesh-order` passed the existing boundary and restart regressions and the [inventory input check](../../tests/PackDesktopCheck.java). Scripted input opened the inventory, crafted both recipes, selected soil, closed the pack, placed soil and picked the matching block. The unowned-material counterexample preserved selection and count. The hotbar and inventory captures were visually inspected at 1280 × 720. Movement feel with a physical keyboard and mouse remains a playtest item.
