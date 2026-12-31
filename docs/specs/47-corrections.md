# Field corrections

The owner approved [PR #166](https://github.com/Vimtoooo/cairloam/pull/166) on 2026-12-30 and supplied four gameplay screenshots. These checks follow the [first playtest pass](46-wilds.md).

## Mineral faces

**FC1-AC1.** Walk from red Sunstep Terraces to high shale. Check an amber and a flint seam from above and from the side. The mineral stays recognizable and the surrounding pixels match the face material. A green bank on shale fails. Repeat on sand, snow, slate, clay and local grass, then expose the underside. The default atlas bakes 34 backgrounds per mineral. A supplied full-tile pack override still wins.

[PixelCheck](../../tests/PixelCheck.java) exercises crystal and background pixels, distinct atlas slots and the two rock cases during `python check_home.py` in `prototypes/libgdx`.
