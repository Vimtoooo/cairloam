# Water and rivers

Approved on 2026-12-28. See [water state](../adr/0017-water.md) and the [earlier channel rules](22-world-expansion.md).

## In scope

- **Eight blocks of ordinary spread**. Exposed sources stand at 90% of a block. For bucket water on level ground each horizontal step lowers the surface by ten percentage points, reaching 10% at step eight. Join the heights with a smooth slope. Water regains its full spreading range when it lands after a drop.

- **Persistent source blocks**. Players can collect water with a bucket and pour it elsewhere. Each pour places a source that keeps feeding nearby flow without running out.

- **Bucket collection**. Collect permanent sources and sufficiently deep water in natural pools, lakes, rivers and supplied canals. A scoop removes water locally. A connected supply can refill the gap. Shallow spreading water and falling water cannot fill a bucket.

- **Renewable sources**. Two adjacent sources can create or restore a collectible source in the cell between them when it has solid support below. This applies to natural and player-built pools.

- **Terrain-driven river networks**. In new worlds, rivers start in high ground, follow valleys, merge with tributaries and feed lakes. Include changes in elevation and waterfalls.

- **Dynamic currents**. Lakes and ponds stay calm. Swimmers can make headway against gentle river currents. Narrow channels push harder, rapids make upstream swimming difficult and waterfalls can carry swimmers over the edge and down. Currents follow bends and the direction of spreading water.

- **Dynamic damming and redirection**. A dam backs water up upstream. Water seeks a lower outlet. Downstream stretches without another supply gradually drain, leaving still pools in depressions.

- **River-fed canals**. A river can carry water beyond eight level blocks through a connected channel while the upstream supply lasts. Water poured from a bucket still has the eight-block limit.

- **Existing worlds**. Keep the original terrain, shorelines and player builds. Upgrade buckets, flow, surface height and animations in existing saves. Only new worlds get the new river layout. Long channels may need another source to keep farms irrigated.

- **Detailed animated pixel art**. Use an original translucent blue-green texture, subtle moving highlights on still water, directional streaks in currents and foam in fast water and at falls.

## Playing

At a workbench, put two copper bars at the ends of a row and the third below the center. Worlds with water that predate furnaces (generators 9â€“11) use copper ore in the same pattern. Select the bucket and use it at the water surface. Use the filled bucket against a reachable face to place a source. A stack needs space for the exchanged item. A rejected operation keeps the item and water unchanged.

New worlds use generator 22. Each of six drainage areas has two upland arms and a lower reach ending in a lake. [RiverMap](../../prototypes/libgdx/RiverMap.java) samples heights before carving, then chooses each step by local terrain and distance to the junction. The original tutorial corridor and nearby lake remain. [RiverSupply](../../prototypes/libgdx/RiverSupply.java) traces the remaining feed after edits, fills a reservoir toward the first outlet and retains enclosed hollows. This is a discrete channel model. It does not conserve water volume or calculate pressure.

[Runoff](../../prototypes/libgdx/Runoff.java) updates every six ticks. [Bucket](../../prototypes/libgdx/Bucket.java) uses the same target on the desktop and host. Desktop protocol 30 adds the observed item and target for bucket requests. Match host and client versions. The save reader accepts the previous list of wet cells and the new tagged water section with supply, drainage and active paths.

## Generator 22 route samples

Follow these X, Y, Z coordinates in disposable worlds. Y identifies the surface cell. These are survey points, not certified launch sites.

| Seed | Spring | Upper reach | Lower reach | Lake center |
|---|---|---|---|---|
| 41027 | -450, 21, -354 | -380, 13, -331 | -285, 8, -277 | -208, 5, -292 |
| 7 | -450, 31, -336 | -380, 20, -349 | -285, 13, -339 | -208, 10, -266 |

## Acceptance checks

Pour water on a ledge above Y 6, outside a natural channel. With a persistent source, the waterfall should keep running until someone scoops up its source. A separate stream should keep flowing. Reopen the world with two players and check that both see the same result.

**W-AC1 Ã‚Â· Renewable pool.** In a three-cell trench with a solid floor, place a source at each end. Scoop the middle twice, waiting for it to refill each time. Both end sources should remain. Repeat in fresh trenches with just one source or a hole under the middle. Water may flow through, but the middle must never become a source.

**W-AC2 Ã‚Â· Spread and drops.** Pour one source into a dry, level channel across a chunk edge. Check heights of 90%, 80%, 70%, 60%, 50%, 40%, 30%, 20% and 10% from the source through step eight. Step nine stays dry. Add a drop at step six. Verify eight fresh steps from the landing, with no new collectible source there.

**W-AC3 Ã‚Â· Existing worlds.** Preserve the sixteen-step lake test in `tests/StageCCheck.java` as historical evidence. Upgrade a disposable old save with a level, lake-fed trench isolated from rivers. Check that ordinary flow drains beyond step eight. Add a source at step eight and verify irrigation returns at the far end. Compare terrain, builds and generator identity before and after reconnect. Separately verify an existing river-fed canal still carries water past step eight.

**Save handling.** `Runoff.java` stores wet cells in worlds from generator 11 onward. Recalculate their supply without turning residual flow into sources. Test an earlier world without this data as well. Track the new water rules separately from the terrain version so loading a save never carves a new river.

**W-AC4 Ã‚Â· Follow a river.** On a recorded seed, trace a spring through a valley, a tributary junction and a drop to a lake. Check for uphill stretches, dry seams and water spilling through intact banks. Approach the same route from opposite ends in fresh copies of the world. The channel, elevations and junctions should match.

**River supply.** Trace the river back to springs and connected tributaries. A river cell can carry water without being a permanent source. Only actual sources count toward two-source regeneration. Otherwise a disconnected stretch could refill itself behind a dam. Preserve independent bucket sources and still pools when a river changes course.

**W-AC5 Ã‚Â· Swim a bend.** Compare idle drift in a lake, a bend that turns west and rapids. The lake should produce no drift, the bend should carry the swimmer west and the rapids should move them farther in the same time. Swim against each current, then go over a fall and check that the player can swim out of the landing pool. Repeat with two clients. Verify that surface streaks track the actual movement.

**W-AC6 Ã‚Â· Divert a river.** Build a dam above a tributary junction with a low side outlet, a downstream hollow and a higher bank. Water should rise to the outlet and turn into it before crossing the higher bank. The cut-off stretch should gradually drain except for the hollow. The tributary should continue feeding its own route. Reload during drainage with two players, compare water levels and irrigation, then remove the dam and verify that flow resumes.

**W-AC7 Ã‚Â· Long canal.** Dig two dry, level, 30-block channels with banks and open outlets across chunk boundaries. Feed one from a river and the other from one bucket. The river reaches the far outlet. Bucket flow stops at block eight. Close the river inlet and verify the current stops and the channel drains where water can escape. Reopen it and check that both players see the current return.

**W-AC8 Ã‚Â· Fill and pour.** Use the selected empty bucket on a source or deep river. The bucket fills once. Pour against a reachable face into an open cell above Y 6. One persistent source appears and the bucket empties. A blocked pour leaves the bucket full. Race two pickups of the same isolated source. Only one succeeds, including after reconnect.

**Depth and targeting.** Require at least half a block of continuous water at the point of contact for eligible bodies of water. Test 0.49 and 0.50 blocks. Ordinary runoff and falling columns remain ineligible regardless of depth. Use the existing Use binding and show the same target for the prompt and action. A rejected scoop should leave the bucket empty without activating a block behind the water or using an offhand item.

**W-AC9 Ã‚Â· Surface height.** Use the same surface height for rendering and immersion. At the center of a full exposed cell, a camera at 0.89 blocks should be underwater and one at 0.91 should see clear air. Keep stacked water continuous.

**W-AC10 Ã‚Â· Animation.** Watch a still pool, a bend, rapids and a waterfall from shore and underwater. Highlights should move in place on the pool. Streaks should turn with the current, accelerate in rapids and fall vertically into foam and spray. Dam the channel and check that the animation settles with the water. Inspect shallow beds, deep water and chunk seams in daylight and at night.

## Simulation verification

Use JDK 25 in `prototypes/libgdx`. Run `mvn -o -q -ntp package` followed by `python check_shared.py --rendered`. The suite includes [WaterCheck](../../tests/WaterCheck.java), [StageCCheck](../../tests/StageCCheck.java) and [MaterialAudioCheck](../../tests/MaterialAudioCheck.java).

The focused run crafted a bucket, collected lake water, poured at Y 42, checked the nine heights and dry ninth step, crossed a chunk edge, dropped and drained. The two-source trench refilled on a solid bed. Removing its floor prevented renewal. A generator 21 canal reached 30 blocks, drained on closure and refilled on reopening. Two connected seats claimed one source. Exactly one filled bucket survived a reverse-order restart. A generator 9 save retained the filled bucket and refilled the scooped lake cell.

On seeds 41027 and 7, the first spring reached a lake after 234 steps with 14 and 19 drops respectively. The test blocked an upland arm, saw backwater and 520 and 533 dry cells respectively, reopened the save, removed the dam and verified supply returned. On seed 41027, two desktop clients joined in reverse order after saving during drainage. Both observed the same disconnected reach, a dry sample downstream and a wet spring. A westward bend pushed the swimmer west. The earlier whole-cell buoyancy checks caught a low floating position, so swimming now samples the visible surface and keeps enough height to exit onto a clear bank.

For migration, compile the prototype at `8b66f23` separately and save the level trench in its Stage C water test after 120 ticks, before digging the drop. Use seed 41027, generator 21. Pass that disposable file as the optional argument to `WaterCheck`. The original sixteen-step assertion passed before migration. The upgraded trench dried after eight steps. An extra source restored the reach and a second reload preserved all 129 edits and generator 21. The current Stage C test moves its drop four cells nearer so it still exercises a supplied waterfall.

## Rendering and performance

[WaterArt](../../prototypes/libgdx/WaterArt.java) draws original 16-pixel frames for still water, deep pools, eight directions at two speeds, falling water and foam. The old shader placed the same moving stripes over every surface, including still ponds. Removing it lets the current control motion. The atlas advances every five game ticks without rebuilding the mesh. Exposed faces and immersion use the same corner heights. The renderer processes up to two dirty water sections per frame, so a large change can take several frames to appear.

From `prototypes/libgdx` after packaging, run the following in PowerShell with JDK 25 on PATH.

```powershell
$cp = 'build/desktop/classes;build/desktop/dependency/*;build/desktop'
javac --release 21 -cp $cp -d build/desktop ../../tests/WaterPreview.java
java --enable-native-access=ALL-UNNAMED -cp $cp WaterPreview build/desktop
```

[WaterPreview](../../tests/WaterPreview.java) creates its own directory. The 800 × 500 RTX 3050 Laptop GPU preview used ten warmup frames and 60 measured frames per scene with GPU completion. The observed p95 was 2.51 ms at the pond, 1.01 underwater, 0.93 at the rapids, 0.90 at night, 8.63 with the dam and 8.90 with nine additional falling streams. Before limiting rebuilds, the dam and falls measured 17.21 and 17.68 ms. Used Java heap samples ranged from 45 to 80 MiB in this preview. A second packaged run recorded 8.85 ms at the dam and 9.37 ms at the falls. These short samples exclude input handling and networking.

A visual self-check covered the pond, underwater bed, whitewater in daylight and darkness, and water spilling around a dam. Pixel checks compare animation phases and east and west travel. Human steering and current balance, long-running floods, repeated dams in the same watershed and full two-player visual review remain open.

## Regression checks

The optional `python check_replay.py --rendered --mesh-order` replay exposed a duplicate mesh invalidation after mining dry terrain. Ordinary edits already refresh the terrain. [Runoff](../../prototypes/libgdx/Runoff.java) now schedules an extra refresh on removal of transient water or a placed source. The delayed replay passed after this change and the dry workbench case checks that an unrelated edit queues no water refresh.

The combined run uses `python check_shared.py --rendered`, `python check_replay.py --rendered`, `python check_home.py` and `python check_playtest.py` from the desktop prototype directory, plus `python scripts/check_docs.py` from the repository root. One simultaneous graphics run failed to load the LWJGL native library. Retrying the shared suite separately passed. The existing JNI and deprecated memory access warnings remain. All scenarios use disposable saves.
