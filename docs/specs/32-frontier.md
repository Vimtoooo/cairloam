# Stage H expeditions

The owner approved all four [groups](../roadmap.md#stage-h-proposal) on 2026-12-22. Use matching desktops and disposable worlds. [State proposal](../adr/0016-frontier.md).

## H1 villages

**F57-AC1.** In a new world walk north or south from camp to a broken road. Follow the raised crossing to a farm and a workshop. Compare layouts across seeds and reload after a building edit. Old generators retain their terrain.

**F58-AC1.** Aim at a resident and press the displayed Hunt key. Inspect the offer before trading. Observe a resident at work by day and inside at night. Two seats attempt the last purchase. Only one payment and reward survive rejoining.

**F59-AC1.** Deliver two grain to the grower and a copper bar to the smith. The shared reputation improves rewards. A full pack or missing ingredient leaves stock and supplies unchanged. Stock replenishes after one active day.

The offline package and [FrontierCheck](../../tests/FrontierCheck.java) passed on JDK 25 alongside SettlementCheck and StageGCheck. The fixture checks seed variation, road heights, capacity, nightly return, restocking, edit persistence and last-stock contention through two desktop clients across host restart. Run via `python prototypes/libgdx/check_shared.py`. The original position switches were replaced by the walking routines in F58-AC2.

## H2 underground expeditions

**F60-AC1.** Follow the grower clue east from either village. Descend the lit stair, explore a side chamber and operate the sluice to drain the north vault. Check the southern quarry for cobalt. Return by the stair with threats disabled.

**F61-AC1.** Craft a sword, spear and shortbow at the bench. Aim at a warned threat and use Hunt. Check reach, walls, ammunition and a stale attack. A miss never consumes flint.

**F62-AC1.** Attempt a flooded pickup and a full-pack pickup. Drain the vault, recover the pump part and bring it to a village dye works. Reopen after each step. Pay once, restore one pump and receive glazed tiles. Repeated interaction must preserve inventory.

The offline package, FrontierCheck and shared suite passed. Tests exercised stair clearance, water removal, saved claims, capacity rejection, repair, all three weapon recipes, obstructed and out-of-range attacks and ammunition. Version 18 and protocol 22 add one dungeon per village. The shortbow resolves the aimed shot immediately. H3 supplies the cloth recipe.

## H3 peaceful species

**F63-AC1.** At the north village find the ram and yak, visit the west fishing pool and watch the lantern finch circle the vault stair at dusk. Place a flower by squash to bring a bee. Observe pollination and harvest honey. Check that moving the flower stops the bonus.

**F64-AC1.** Use Hunt with shears on the ram. Reopen before regrowth and verify no second fleece. Weave a rug and unlock a patterned banner at the repaired dye works. Fit panniers, load a stack, lead the yak with grain and crouch to recover the stack after rejoining. A full pack leaves cargo intact.

JDK 25 offline build, FrontierCheck and rendered replay passed on generator 19 and protocol 23. The original landscape depth check caught overcut hillsides. H1 now grades approaches, H2 covers descending stairs and H3 follows local elevation for the pool. Both directions passed on all seven replay seeds. The solo test checks regrowth, crafting, fishing, packed cargo and a blocked unload. Both shared seats retain cargo and repaired vault state across a host restart. The first orchard flower in coordinate order attracts the single bee. Lead the yak on dry ground with one-block steps. Cross-region navigation and player balance remain playtest items.

## H4 hostile species

**F65-AC1.** Face each hostile species. Confirm a warning precedes damage, the counter in the journal works and attacking a guarded sentinel cannot consume ammunition. Avoid the rush and strike during recovery.

**F66-AC1.** Check cave, woodland, water, dungeon and night highland spawning. Limit nearby encounters and exclude starter areas, lit positions and bed respawns. Reopen during a warning. Two players must see the same target and resolve a single attack. Disable threats and check retirement.

**F67-AC1.** Observe a creature at close range with an unobstructed view. Read its entry under Field journal, Field guide. The other seat must discover it independently. Preserve entries after reconnect. Use readable text with sound and motion effects turned down.

## Combined checks

Use generator 20 and desktop protocol 25 for the updated routines. Hunt defaults to H. Equip the relevant item, aim at a resident, creature, sluice, cache or pump and press the binding. The northern village leads to the flooded vault and the southern one to the quarry. The entrance is 21 blocks east of the village center. Take the stairs, check both side galleries and bring the rotor to the northern pump. Craft a banner at a bench after the repair. Local threats can be disabled. Ashwings require roaming threats and darkness.

[FrontierCheck](../../tests/FrontierCheck.java) exercises the aimed repair route under Peaceful rules, catches stale trades and shots, checks the five defenses against attacks without a counter and reopens during warnings. The loaded yak crossed a region boundary on a prepared level path. Two crouching clients attempted the same withdrawal after restarting and only one received the cargo. A field guide entry stayed private. All five peaceful observations survived reopening. Generators 16 through 20 round-tripped. On seed 41027 the solo fixture grew from 17,113 to 17,241 bytes with four simultaneous threats.

The existing Stage C water fixture exposed road fill in a lake. The revised H1 foundations and spans preserve the water sources. The regression test compares the affected cells with generator 16. The original sixteen-step channel, fall, dam and recovery checks passed unchanged.

[PixelCheck](../../tests/PixelCheck.java) renders a staged lineup of all five threats in the village with audio disabled and reduced motion selected. This deliberately exceeds the four-actor simulation cap for visual coverage. The 20-frame sample measures CPU submission only. It is not a sustained frame-rate benchmark.

Open playtest questions include how readily players locate a village, difficulty of leading the yak over unprepared ground, trade balance and combat readability. The first version uses two settlements, mirrored passages, one active flower and one yak. The finch uses a pitched sample. Test extended play on target hardware before changing density.

### Final verification on 2026-12-22

The JDK 25 offline package, focused FrontierCheck and StageCCheck, `python prototypes/libgdx/check_shared.py --rendered`, `python prototypes/libgdx/check_replay.py --rendered`, `python prototypes/libgdx/check_home.py`, `python prototypes/libgdx/check_playtest.py` and `python scripts/check_docs.py` passed on the combined implementation. Reran FrontierCheck separately after extending the aimed repair and field guide tests. The home suite recorded 0.329 ms mean scene submission in the staged sample. LWJGL warned about the JDK's JNI version. The home suite deliberately tests invalid textures and denied saves. No installed worlds were used.

## Playtest follow-up on 2026-12-22

**F66-AC2.** Keep a ten-block horizontal safety radius around every connected player. The report described enemies appearing too close, so ten is interpreted as the inner boundary. Measure from the final block center after rounding. Accept exactly ten blocks and allow candidates out to the configured terrain radius (four 16-block chunks). The host owns spawning. No new local graphics setting is needed. Do not move existing creatures away when a player approaches. Keep biome, light, bed, starter-area and population checks. A blocked site waits for another attempt. Test both seats, a disconnected seat, negative positions, vault rooms and the exact boundaries.

**F58-AC2.** Give each grower and smith a stable identity, a visible walk between home, market, workplace and meeting point, and a return home at night. Respect new walls and removed floors. Reopening or changing seats preserves the routine. Residents never attack. Aim to see the current task, trade cost and stock. Check a working grower tends an immature crop and a working smith replenishes an offer. Work cannot create instant repeated rewards or consume player inventory. Keep completed trades and shared trust across restarts.

For F66-AC2 the host measures the chosen cell center against both players before adding an encounter, stoneback or prowler. Prowlers retain their stronger distance check. Village residents, passive animals, existing threats and fixed patrols keep their own movement. Search the actual dungeon gallery so a distant sentinel can appear ahead of the player. No valid site means no spawn on that attempt.

Growers and smiths work from 06–08, 11–13 and 15–17, meet at 13 and 18 and otherwise visit market stalls until 19. Both return home after dark. They take 24 active ticks per step on the level village footprint. A blocked route waits and retries. Growers speed the ten farm plots and replant one vacant soil tile. Smiths restore one missing offer at an intact bench. Each can complete one job per active day. These additions preserve existing trades, trust and the original daily stock reset.

The offline build, FrontierCheck, shared and replay suites and rendered PixelCheck passed before merge. The follow-up tests check center distances, a peer blocking a dungeon spawn, stock, planting, both growth clocks, a mid-walk restart, a blocked doorway and recovery, old ledgers and invalid resident positions. Format 9 adds 52 bytes for four residents. The seed 41027 save now measures 17,165 bytes and 17,293 with four threats.
