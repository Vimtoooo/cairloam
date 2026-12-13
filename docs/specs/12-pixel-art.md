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
