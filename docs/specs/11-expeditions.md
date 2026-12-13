# Expedition features

On 2026-12-13 the owner approved five gameplay additions in order and deferred the texture pass. Names, costs and locations below are initial tuning choices.

## Copper pick

**EX1-AC1.** In a new solo or hosted meadow, mine orange copper at X 24 to 26, Z 2 with a flint pick. Hands fail. At a field bench arrange two copper horizontally over one stone under the left piece. Missing ingredients or a repeat upgrade cost nothing. The permanent copper pick keeps earlier pick abilities and opens blue cobalt at X 36 to 38, Z 2. Check an underground seam too.

**EX1-AC2.** Reopen with the same pick, ores, box contents and depleted cells. A second seat has its own tool. Generator 5 retains its former stone. New worlds use generator 6. Use matching host and client builds.

The packaged home suite and [expedition check](../../tests/ExpeditionCheck.java) passed for the upgrade, solo reload and two-seat save round trip. Run `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package` then `python prototypes/libgdx/check_home.py` with JDK 25. New expeditions write solo format 11 or shared 0x434D3508 with a material count. Older builds cannot open them. The model check supplies a station and isolates mining from travel.

## Alder groves

**EX2-AC1.** In a new generator 7 world, find the first alder at X -14, Z 5. Mine the trunk by hand, build with the wood, and reopen. Both the gap and the new block persist. Crowns extend across columns. The same seed repeats the grove layout. Older worlds retain open air and the teaching route remains clear. Leaves are separate harvestable building blocks.

The packaged ExpeditionCheck passed with seed -17. It sampled 25,600 columns, checked the starter crown, harvested and placed wood and reloaded both edits. The test excludes the deliberately placed block when checking the route. Leaves remain until harvested.

## Woodcraft

**EX3-AC1.** Open a bench in an alder world. Cycle the pattern list and turn one alder wood into two planks. Use four planks in a square for a storage box, or cobalt above a plank for a solid light source. Reject a craft if the full result cannot fit. Confirm light beside a placed lamp, then mine it. Solo and shared benches use the same patterns.

ExpeditionCheck passed the partial-output rejection, shared patterns, lamp placement, illumination and removal checks. The packaged marker expedition clicked through both bench pages with supplied materials and continued to the original marker recipe. Recipe costs and the two-plank yield are initial tuning.

## Highland terraces

**EX4-AC1.** In a fresh generator 8 expedition explore beyond the meadow and ridge. Look for stepped, banded shale on the Sunstep terraces and low green basins in Moss Hollow. The status line names the region underfoot. Test repeatable columns across process and traversal order, variation between seeds, an unchanged teaching route and unchanged generator 7 terrain.

`python prototypes/libgdx/check_replay.py` passed with 16,384 columns per seed in both traversal orders. Seven generator 8 seeds each included over 200 samples of each new region. The corresponding generator 4 checks and packaged ExpeditionCheck passed. These samples do not guarantee every map has the same proportions.
