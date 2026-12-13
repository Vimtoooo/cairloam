# Pixel art overhaul

On 2026-12-13 the owner approved original 16x16 art and seven rendering stages. No world data changes. Run the offline Maven package and the desktop checks in [the expedition guide](11-expeditions.md).

## Pixel atlas

**ART1-AC1.** Load the title, a solo world and a shared world. Atlas tiles use nearest magnification, mipmaps and duplicated gutters. Untiled faces stay white before tint. Switching worlds releases the atlas. A malformed optional override must fall back to built-in pixels.

## Terrain

**ART2-AC1.** Look from the grass surface to a cut bank, shaft wall and shale ridge. Blades, pebble clusters, fracture lines and strata must read separately. Grass keeps regional color. Repeated coordinates keep their variant across streaming.

## Minerals

**ART3-AC1.** Compare the amber nodules, ivory flint shards, copper seams, blue cobalt clusters, violet veinstone and cyan ridgeglass. The foundation uses a single tiled dark face. Mining and relighting must preserve the remaining faces.

## Trees and workshops

**ART4-AC1.** Inspect a trunk from the side and above. Check sky through leaf gaps and solid faces behind foliage. Compare plank joints, latched storage, the bench grid, lit lamp, torch and marker. These are visual changes only. Leaves retain their original collision and light blocking.

## Inventory and drops

**ART5-AC1.** Open the belt, pack and storage. Each material must have a transparent 16x16 icon. Drop a mineral and a building block. Both should bob and turn in place. Collection and storage still operate on the original cells.

## First person

**ART6-AC1.** Select a block, a mineral and an empty slot with a pick. Inspect the lower right hand, turn and swing. The tool replaces the item during mining and the belt selection returns afterward. Opening the pack hides the hand. Compare both player seats. The overlay must leave the center aim and all world interactions alone.

## Sprint-jump motion

**ART6-AC2.** Sprint across the meadow and jump with a block or pick visible. Render at 120 FPS with positions arriving at 60 and 30 Hz. The hand and item should move slightly without snapping between updates. At 768 by 576, check that the visible top edge moves at most two pixels per frame through takeoff and landing, and that motion remains visible. Keep aim, player movement and action swings unchanged.

The former renderer sized each frame's bob directly from the change in position. Frames between simulation ticks therefore alternated between sprint and idle heights. [FirstPerson](../../prototypes/libgdx/FirstPerson.java) now averages grounded travel over roughly 120 ms, fades toward idle in the air and eases the wrist toward its target over roughly 45 ms. The hand and held model share that transform. No movement, collision, camera or network rules changed.

On 2026-12-13 the packaged [pixel check](../../tests/PixelCheck.java) drove the normal sprint and jump simulation on the meadow and measured the top edge of the rendered overlay against a fixed background. Before smoothing, the wood block moved up to 10 pixels between frames over a 25-pixel range. After smoothing, both the block at 60 Hz and the copper pick at 30 Hz moved up to one pixel between frames over a seven-pixel range. The renderer received a fixed 1/120 second step for 168 frames per case. These are simulated update rates, not a live network timing measurement. Run the package and home commands below to repeat. Human comfort still needs a player.

## Skins and particles

**ART7-AC1.** Inspect the two coats, gloved hands, grazer markings, beetle shell and moth wings. Mine a block near a torch or tree. Verify short-lived material chips and nearby sparks or leaves. A rejected hit must create no chips. Rejoining must not replay old debris.

## Art sources and overrides

The [atlas](../../prototypes/libgdx/PixelAtlas.java) generates the bundled 16x16 artwork from pixel rules. Repeated patterns use integer coordinates. The sheet uses a half-tile gutter on every side and limits mip levels to keep neighboring tiles separate. Face direction, soil color, terraced shale, time and block light still come from the scene. The original bench strips and foundation tessellation were replaced by textured faces.

For an optional desktop block pack set the JVM property `-Dcairloam.textures=ABSOLUTE_DIRECTORY` and optionally `-Dcairloam.tileSize=32` or `64`. Use a square PNG at the selected resolution and a lowercase tile name such as `bark.png`, `rings.png` or `stone.png`. Missing tiles use the original pixel art. Grass, shale and stone use grayscale artwork multiplied by the local tint. Leaf alpha below half is cut out. The white utility tile is reserved. Only the block sheet supports these overrides.

[Item art](../../prototypes/libgdx/ItemArt.java) defines the 16x16 silhouettes and extrudes opaque pixels one pixel deep. The hand camera samples light at the miner's eye and shares the terrain material for held blocks. The [skin sheets](../../prototypes/libgdx/SkinSheet.java) use 64x64 for miners and 32x32 per creature, with base colors chosen by body part and seat. [Particles](../../prototypes/libgdx/WorldDust.java) use three 8x8 masks and a fixed pool of 64. They are local visual effects. The host continues to decide world edits.

## Verification on 2026-12-13

Use JDK 25 and run these commands from the repository root with cached dependencies.

```powershell
mvn -o -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/check_home.py
python prototypes/libgdx/check_replay.py --mesh-order
python prototypes/libgdx/check_shared.py --rendered
python scripts/check_docs.py
```

[PixelCheck](../../tests/PixelCheck.java) captures the uploaded atlas, meadow, inventory and five held models in a disposable folder. It tests a valid override alongside a malformed file, checks silhouettes, drops and collection, checks the center aiming pixel, and bounds particle counts. The atlas was also exercised at 32 and 64 pixels. The shaft sample initially fell below its existing contrast threshold. Two clients then sampled amber as 0xab6c30 and waited for the brighter seam. Adjusting the stone and amber palettes preserved the original assertions. Separate placement and contention runs passed after tuning.

The final packaged home, rendered shared, mesh-order replay and documentation checks passed. Repeating seed 41027 matched all 360,000 pixels. Seed 41028 changed 301,277. Across 160 corner edits, p95 synchronous work took 6.03 ms and p95 through pixel readback took 6.81 ms. Both clients saw torch placement and removal, character gestures, crafting and restart. The invalid tile and blocked save messages are deliberate negative cases.

Human judgments of motion comfort, distant readability and the balance of sparkle and debris remain open. The automated checks sample specific scenes on one Windows machine.
