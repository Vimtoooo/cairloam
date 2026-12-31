# Field corrections

The owner approved [PR #166](https://github.com/Vimtoooo/cairloam/pull/166) on 2026-12-30 and supplied four gameplay screenshots. These checks follow the [first playtest pass](46-wilds.md).

## Mineral faces

**FC1-AC1.** Walk from red Sunstep Terraces to high shale. Check an amber and a flint seam from above and from the side. The mineral stays recognizable and the surrounding pixels match the face material. A green bank on shale fails. Repeat on sand, snow, slate, clay and local grass, then expose the underside. The default atlas bakes 34 backgrounds per mineral. A supplied full-tile pack override still wins.

[PixelCheck](../../tests/PixelCheck.java) exercises crystal and background pixels, distinct atlas slots and the two rock cases during `python check_home.py` in `prototypes/libgdx`.


## Cave routes and fluids

See the [proposed generation and save decision](../adr/0025-field-corrections.md).

**FC2-AC1.** Enter the region below elevation 5 with either seat. Without editing, observe all open supported edges of the deep lava basin. No new cell fills before tick 12. At tick 12 the exposed ring advances. Block one outlet halfway through. The remaining exits keep their deadlines. Reload and check the wet cells again. On the same channel with a drop, water takes six ticks per step and lava takes twelve. Seal the source and check that disconnected cells drain.

**FC3-AC1.** Compare generator 29 with 30. Only older terrain retains the shallow hollow layer. On seeds 7 and 41027, check headroom and walk the teaching descent both ways. Generate regions in reverse order and compare cuts, floors and springs. On seed 7 require several headings, structures in fewer than half the entrances and a recessed two-deep pond. Fill a pond cell with stone and reopen it. Water must respect the solid and return after excavation.

Run [CorrectionsCheck](../../tests/CorrectionsCheck.java), [DeepCheck](../../tests/DeepCheck.java), [WildernessCheck](../../tests/WildernessCheck.java) and [UnderCheck](../../tests/UnderCheck.java) via `python check_shared.py --rendered`. [LandscapeCheck](../../tests/LandscapeCheck.java) runs with `python check_replay.py --rendered`. Updated biome, harvest, inlet and spill coordinates track the new terrain. Older generator checks retain their own coordinates.

## Physical hit response

**FC4-AC1.** Face a hare on flat soil, strike it through the usual aim action and save during travel. Compare its position with continuous play after the red flash expires. It must stay displaced, stop before a wall and agree after a reload. A goat hit along the other axis rises at most 0.4 block, lands and remains targetable at its new coordinates. A blocked player hit adds no recoil. A successful contact pushes the player out of reach. Reapproach before checking jump and crouch avoidance.

[CorrectionsCheck](../../tests/CorrectionsCheck.java) isolates hare and goat motion. [ExpeditionCheck](../../tests/ExpeditionCheck.java) exercises night contact. [WildernessCheck](../../tests/WildernessCheck.java) checks shields, player landing and the grazer after the tint expires. The largest guardians take a smaller impulse so a player can still finish a counterattack.

## Verification on 2026-12-30

Before the change, seed 7 left an open neighbor at (-488, -54, -470) dry after twelve ticks on generator 29. With the fix, the shoreline check passed on 29 and 30. The final standalone run included blocking one outlet mid-spill and comparing physical goat and target positions. Seed 7 produced 62 entrances, 18 underground sites and 44 natural galleries with ponds.

With JDK 25 in `prototypes/libgdx`, `mvn -o -q package`, `python check_replay.py --rendered`, `python check_shared.py --rendered`, `python check_home.py` and `python check_playtest.py` passed. The final [CorrectionsCheck](../../tests/CorrectionsCheck.java) also passed after compiling the game and test sources with `javac --release 21`. From the root, `python scripts/check_docs.py` verified local links. Existing LWJGL JNI and Unsafe warnings remain.

The checks used disposable worlds. They do not establish the appearance of every seasonal transition, the feel of combat, or the ideal encounter frequency. Lava searches are bounded to the originating 128-block region. Test a hand-dug cross-region channel separately before extending that rule.
