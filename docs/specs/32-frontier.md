# Stage H expeditions

The owner approved all four [groups](../roadmap.md#stage-h-proposal) on 2026-12-22. Use matching desktops and disposable worlds. [State proposal](../adr/0016-frontier.md).

## H1 villages

**F57-AC1.** In a new world walk north or south from camp to a broken road. Follow the raised crossing to a farm and a workshop. Compare layouts across seeds and reload after a building edit. Old generators retain their terrain.

**F58-AC1.** Aim at a resident and press the displayed Hunt key. Inspect the offer before trading. Observe a resident at work by day and inside at night. Two seats attempt the last purchase. Only one payment and reward survive rejoining.

**F59-AC1.** Deliver two grain to the grower and a copper bar to the smith. The shared reputation improves rewards. A full pack or missing ingredient leaves stock and supplies unchanged. Stock replenishes after one active day.

The offline package and [FrontierCheck](../../tests/FrontierCheck.java) passed on JDK 25 alongside SettlementCheck and StageGCheck. The fixture checks seed variation, road heights, capacity, nightly return, restocking, edit persistence and last-stock contention through two desktop clients across host restart. Run via `python prototypes/libgdx/check_shared.py`. Residents switch between fixed home and work positions at dusk and dawn. They do not route around new walls.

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
