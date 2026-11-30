# Current state

**Phase:** Exploration and survival. B3 merged and the owner opened B4 on 2026-11-30.

- **Active story:** [B4 craft and harvest](specs/07-craft-and-harvest.md) is implemented for review. A placed workbench makes and repairs the shale chisel. Players switch tools to harvest different materials on the ridge.
- **Evidence:** The model validated ingredient shortages, failed and repeated mining, depletion, repair and migration with populated B3 storage. The desktop check exercised the bench screen, camera harvest and repair through player inputs.
- **Next step:** Playtest the recipe costs and four-use chisel on the ridge. B4 is the final entry in the [player-action plan](specs/05-player-actions.md). The earlier first-time M3 playtest remains open.

The B4 follow-up exposes the four-soil workbench recipe in both first-trip and ridge inventories. The [desktop regression](../tests/PackDesktopCheck.java) reproduces the original first-trip failure by mining the fourth soil before clicking the recipe.
