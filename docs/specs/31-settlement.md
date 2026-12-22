# Settlement production

The owner approved F50 through F56 on 2026-12-21 in three groups. Use disposable generator 16 worlds and matching builds. Earlier generators retain their catalogs. See the [state proposal](../adr/0015-settlement.md).

## G2 husbandry and automation

**F50-AC1.** Hold grain and use the displayed Hunt binding on a reed hare to tame it. It stops fleeing and follows grain. Feed two tame adults within five blocks. One small hare appears on nearby open soil. Reload to verify identity, maturity and cooldown. A blocked birth, immature animal or repeat feed spends nothing. Tame animals are protected from hunting.

**F51-AC1.** Craft a copper hopper at the bench. Stack a cabinet, hopper and receiving cabinet vertically. Every 60 active ticks move one item down. Fill the first 27 receiving slots and confirm a rejected transfer preserves the source. Manual pages still expand.

**F52-AC1.** Stack a supply cabinet, hopper, furnace, hopper and output cabinet. Mix ore and fuel. Reopen mid-job and compare charges and results. A blocked output stays in the furnace. Leave camp during processing and check the same counts on return.

The JDK 25 offline package, [SettlementCheck](../../tests/SettlementCheck.java), garden tests, `python prototypes/libgdx/check_shared.py` and `python scripts/check_docs.py` passed. The furnace fixture uses two copper ore and one wood, reopens at tick 320 and verifies two bars after clearing a full output page. G2 uses desktop protocol 18 and meadow format 5.
