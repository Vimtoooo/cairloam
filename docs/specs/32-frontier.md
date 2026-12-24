# Stage H expeditions

The owner approved all four [groups](../roadmap.md#stage-h-proposal) on 2026-12-22. Use matching desktops and disposable worlds. [State proposal](../adr/0016-frontier.md).

## H1 villages

**F57-AC1.** In a new world walk north or south from camp to a broken road. Follow the raised crossing to a farm and a workshop. Compare layouts across seeds and reload after a building edit. Old generators retain their terrain.

**F58-AC1.** Aim at a resident and press the displayed Hunt key. Inspect the offer before trading. Observe a resident at work by day and inside at night. Two seats attempt the last purchase. Only one payment and reward survive rejoining.

**F59-AC1.** Deliver two grain to the grower and a copper bar to the smith. The shared reputation improves rewards. A full pack or missing ingredient leaves stock and supplies unchanged. Stock replenishes after one active day.

The offline package and [FrontierCheck](../../tests/FrontierCheck.java) passed on JDK 25 alongside SettlementCheck and StageGCheck. The fixture checks seed variation, road heights, capacity, nightly return, restocking, edit persistence and last-stock contention through two desktop clients across host restart. Run via `python prototypes/libgdx/check_shared.py`. Residents switch between fixed home and work positions at dusk and dawn. They do not route around new walls.
