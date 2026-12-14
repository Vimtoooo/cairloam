# F1 · Mining depth

The owner approved this iteration on 2026-12-13. Keep [continuous contact and host validation](15-progressive-mining.md) and the permanent flint and copper unlocks.

## World-space feedback

**F1-AC1.** Start a valid hold and move across a block. Keep elapsed time as the visible face changes. Draw eight increasingly fractured stages on that face only. Removing the old screen-space spokes keeps the fracture attached to the world even when the crosshair is hidden. Other players see the mining swing.

The packaged seeded [desktop test](../../tests/CrackCheck.java) passed on JDK 25. Read back the framebuffer for all six face normals and eight stages. A nearer depth value hides the marks. Run with `python prototypes/libgdx/check_home.py` after packaging.
