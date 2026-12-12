# B1 · Build with the terrain

The owner prioritized general block editing after M3. This Phase 2 iteration applies to both Java world generators.

- **B1-AC1.** Dig soil, amber ore, masonry or flint by hand. Shale and ridgeglass require the flint pick. A successful break adds one matching block to the pack. Air, the lowest world layer and repeated intents yield nothing.
- **B1-AC2.** Select a material with keys 1–6. Right-click a visible face within five blocks to place one unit in the adjoining empty cell. Empty stacks, occupied cells, player overlap, grazer overlap and world bounds prevent placement. Pick up and reuse placed blocks under the same material rules.
- **B1-AC3.** Reopen a saved world with matching edits, counts and selected slot. Earlier saves retain their existing items and start with empty soil and shale stacks.

## Verification

On 2026-11-29, `python prototypes/libgdx/check_replay.py --mesh-order` and the [block rules check](../../tests/BlockInteractionCheck.java) exercised material recovery, duplicate intents, foundation and tool restrictions, invalid placements, old inventory formats and saved selection. The M1 rendered seam, collision, stale mesh, restart and interrupted-save regressions passed.

After packaging, `python prototypes/libgdx/benchmark_frames.py build/block-rules-01 --ridge --adapter "RTX 3050"` ran two trips on the dedicated GPU. Use a fresh output directory on repeat. The camera mined meadow soil at (−17, 6, 1) and placed it above the next column at (−16, 7, 1). Both trips completed the ridgeglass route and restored the excavated cell, solid placed block and active soil slot. The replay sets the selected slot directly. Physical number-key input remains a manual playtest step.

## Stone and foundation

- **SF-AC1.** In a new meadow, mine three layers of soil. The next cell is stone. Bare hands leave it intact. A flint pick awards one stone that can be placed, mined again, stored or carried across restart.
- **SF-AC2.** Follow the shaft down to Y = -16. The dark patterned foundation supports the player. Even with a pick, repeated mining leaves the floor solid and grants nothing. Building on top works.
- **SF-AC3.** In a shared session, observe a partner's underground edits. Restart and verify the same floor, stone stacks and edits. Reopen earlier saves with their original depths, materials and storage widths.

Generator 5 retains [seeded landscape](02-exploration.md#seeded-landscapes) surfaces, teaching seams and caves. The extra 16 cells per column cost mesh generation time. They give a level meadow 19 stone blocks below the soil. Solo format 8 and shared format 0x434D3505 extend stored materials. Older boxes read at their original width. The foundation has no item ID.

On 2026-12-12, `python prototypes/libgdx/check_replay.py --mesh-order` exercised [harvest and recovery](../../tests/StrataCheck.java) and sampled the patterned floor and shaded wall. Repeated seed 41027 matched every pixel. Seed 41028 changed 295,944 of 360,000. The host test in `python prototypes/libgdx/check_shared.py --rendered` used a prepared shaft, rejected a pick on the floor and retained one stone after a retry and B-first restart. `python prototypes/libgdx/check_home.py` checked fresh worlds and Continue. Human digging pace remains unmeasured.

To try it, run `prototypes\libgdx\play.cmd` from the repository root. Create a fresh solo expedition with seed 41027, make the flint pick and dig a staircase near X 3, Z 0. Standing on the foundation reads Y -15. Mine the floor, then place stone against it and reopen the save.
