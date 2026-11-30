# B4 · Craft and harvest

- **B4-AC1.** In a ridge world, gather four soil, craft a workbench in the pack, place it and open it. The bench lists chisel crafting and repair, including ingredient shortages. Rejected recipes retain the ingredients.
- **B4-AC2.** Gather two shale with the flint pick and craft a shale chisel at the bench. Use T to switch tools. Only the equipped chisel can harvest the purple vein at x = 104–107, z = 2. Each successful harvest spends one of four uses. A miss, wrong tool or replayed intent spends nothing.
- **B4-AC3.** Reopen with the same equipment, condition and edited terrain. Repair a worn or depleted chisel with one shale at the bench. Older saves retain their items and start without a chisel.
- **B4-AC4.** In a first-trip world, open the pack with three soil and try the workbench recipe. Close it, mine a fourth soil, reopen and click Workbench. The first attempt preserves the three soil. The second produces one bench and consumes all four. Ridge materials remain specific to the seeded generator.

## Verification on 2026-11-30

From the repository root, run `python prototypes/libgdx/check_replay.py --mesh-order`. The [world-model check](../../tests/WorkbenchCheck.java) gathered the bench and tool ingredients, verified a one-shale shortage, tried both tools at the natural vein, exhausted the chisel, reopened the save and repaired it. Duplicate mining intents and empty-cell retries preserved the charge count. A populated format-4 fixture retained its pick, boxed soil and loose shale.

The [desktop input check](../../tests/PackDesktopCheck.java) ran on the RTX 3050 Laptop GPU. It placed and opened the bench, inspected a disabled recipe, crafted the tool, mined a natural veinstone block through the camera and repaired the worn tool through the bench screen. The test supplies ingredients and moves the player between the bench and ridge to isolate those controls. The workbench was visually inspected at 1280 × 720. Recipe balance over a first-time player's full trip remains a playtest question.
