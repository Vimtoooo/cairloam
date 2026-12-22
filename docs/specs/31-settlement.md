# Settlement production

The owner approved F50 through F56 on 2026-12-21 in three groups. Use disposable generator 16 worlds and matching builds. Earlier generators retain their catalogs. See the [state proposal](../adr/0015-settlement.md).

## G2 husbandry and automation

**F50-AC1.** Hold grain and use the displayed Hunt binding on a reed hare to tame it. It stops fleeing and follows grain. Feed two tame adults within five blocks. One small hare appears on nearby open soil. Reload to verify identity, maturity and cooldown. A blocked birth, immature animal or repeat feed spends nothing. Tame animals are protected from hunting.

**F51-AC1.** Craft a copper hopper at the bench. Stack a cabinet, hopper and receiving cabinet vertically. Every 60 active ticks move one item down. Fill the first 27 receiving slots and confirm a rejected transfer preserves the source. Manual pages still expand.

**F52-AC1.** Stack a supply cabinet, hopper, furnace, hopper and output cabinet. Mix ore and fuel. Reopen mid-job and compare charges and results. A blocked output stays in the furnace. Leave camp during processing and check the same counts on return.

The JDK 25 offline package, [SettlementCheck](../../tests/SettlementCheck.java), garden tests, `python prototypes/libgdx/check_shared.py` and `python scripts/check_docs.py` passed. The furnace fixture uses two copper ore and one wood, reopens at tick 320 and verifies two bars after clearing a full output page. G2 uses desktop protocol 18 and meadow format 5.

## G3 sorting and mechanical power

**F53-AC1.** Place ore and harvest filters against opposite sides of a mixed input cabinet. Place separate outputs directly below each filter. Sort copper and cobalt ore apart from grain, beans, roots and squash. Only one adjacent source is allowed. A full or missing output leaves its category at the source.

**F54-AC1.** Place a wind drive beside a stone mill at the same level, with open sky above the drive. Cover it or remove it. Check the power prompt and paused work. Restore power to continue.

**F55-AC1.** Stack an input cabinet, mill and output cabinet. Spend one stone for two sand after 300 powered ticks. Restart without power. Block output, then clear it and collect exactly one batch. Prevent mining a mill with an unfinished batch.

G3 passed the offline package, SettlementCheck, StageGCheck and the shared suite without rendering. The mill resumed from 127 ticks, waited for space across another save and delivered two sand once. Meadow format 6 reads format 5 with no active jobs. Use matching desktop protocol 19.

## G4 settlement objectives

**F56-AC1.** In the field journal, track Settlement. Deliver two smelted bars through a hopper and three stone mill batches to reach Trade post. Both players share deliveries in either order. Keep a result blocked and verify no credit until the output fits. Move it again between cabinets and reconnect both seats. Expect one credit per original delivery. Tracking is local and clears on completion.

## Stack verification

The offline JDK 25 package and `python prototypes/libgdx/check_replay.py --rendered` passed on all three branches after adding Workshop to the standalone compiler source list. On G4, `python prototypes/libgdx/check_shared.py --rendered`, `python prototypes/libgdx/check_home.py`, `python prototypes/libgdx/check_playtest.py` and `python scripts/check_docs.py` passed. The shared suite runs SettlementCheck and StageGCheck. The two-seat fixture passed one bar through two hoppers and both seats saw one credit across two host launches. The home test tracked and cleared Settlement. All five machines required a bench and survived save and reload. Use matching protocol 20 builds. Meadow format 7 starts older settlements at zero credit.

The automated fixtures use disposable worlds. Production balance, herd handling in natural terrain and large factory performance still need playtesting.
