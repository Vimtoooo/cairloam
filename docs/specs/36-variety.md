# New worlds, wildlife and sticks

Owner request on 2026-12-28. Preserve the [earlier travel route](33-play-controls.md) and [river rules](35-water.md). Keep explicit seeds reproducible.

- **V-AC1.** Create new solo and hosted worlds with blank seeds. Compare nearby slopes, water, tree cover and start coordinates. With an explicit seed, regenerate the same terrain, choose the same safe starting area, and give the second seat its own dry position. Continue must keep the saved position. Earlier terrain generators stay unchanged.
- **V-AC2.** Explore away from the original camp and check for wild hares, ducks on water and goats on dry ground. Split two players between habitats. Keep populations bounded and do not relocate pets, young animals or unclaimed drops.
- **V-AC3.** Stack two planks vertically by hand to make four sticks. Use sticks for the torch, rope ladder and tools with wooden handles. Check the preview, manual grid and shared crafting. The old plank handle must fail without consuming ingredients. Keep plank construction recipes and pre-tree progression.

## Implementation choices

The menu already drew a random signed integer when the seed was empty. A broad level path, a fixed camera start and four fixed hare positions hid much of the variation. Generator 23 changes the scale and strength of terrain relief, grove density, lake outlines, lowland ponds and the locations and widths of six river networks. It retains the teaching landmarks and quest sites. A seed can repeat by chance. Entering the same seed on the same generator reproduces the world.

For fresh solo and hosted exploration, try up to 192 seeded clearings near the teaching route. Require two neighboring soil cells with dry headroom and a walkable margin. Fall back to the teaching meadow if none fits. The scripted benchmark keeps its route. The generator stored in each older save protects its landscape. Desktop peers use protocol 31 for the expanded item list.

Ducks seek exposed water and goats favor hills with some meadow grazing. Every 180 ticks, check both players for room under the local cap of three per species. Wild adult hares in generator 23 can move to habitat near either traveler once over 55 blocks from both. Keep the village pasture, pack animal and quest encounters tied to their existing activities.

The four-stick yield and vertical pattern are implementation choices. Sticks replace plank handles in the cobalt pick, wood axe, spade, spear, shortbow and cobalt sword. Use amber over one stick for a torch. Put a stick between two leaves in each of two rows for three rope ladders. Plank furniture, shields and building recipes stay intact. Early tools that never needed planks keep their recipes. Worlds before generator 7 lack trees and keep their old progression.

## Verification

Run `mvn -o -q -ntp package` in `prototypes/libgdx`, then `python check_shared.py --rendered`, `python check_replay.py --rendered`, `python check_home.py` and `python check_playtest.py`. Use a JDK 25 environment and disposable worlds. Run `python scripts/check_docs.py` from the repository root.

- [VarietyCheck](../../tests/VarietyCheck.java) found 12 distinct starts, grove layouts, elevation samples and spring lists for 12 seeds including both integer extremes. Paired worlds agreed at each sampled coordinate. A split party on seed 41027 found ducks near the lake and goats and hares near the distant player. The check protects pets, young hares and drops and verifies saved coordinates.
- [ControlsCheck](../../tests/ControlsCheck.java) rejected the plank torch without spending ingredients. The shared crafting check rejected horizontal planks and accepted a vertical pair. The rendered pack test consumed one of 33 sticks for a torch.
- Fixed-coordinate scenarios retain the earlier bridge and starter tree checks on generator 22. The new tests look up the generated shore and trunk. The marker and inventory scripts use the old tutorial coordinates for the camera actions. The lightning check requires open sky.

The offline package, rendered shared and replay checks, home checks, playtest harness and links across 71 documents passed during development. After requiring soil under both seats, the package, 12-seed checks, home and playtest checks passed again. Hosted tests used explicit and random seeds, mined the soil under the guest, rejoined live and reopened with the second player first. The final shared grid assertions and controls checks also passed separately. Local verification used disposable saves. A longer human playthrough would help assess encounter frequency and travel from the new starts.
