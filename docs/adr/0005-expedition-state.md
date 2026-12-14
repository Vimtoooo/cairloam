# 0005 · Reconstructible expedition effects and personal survival state

**Proposed on 2026-12-13.** The owner selected nearby footsteps, continuous mining, flowing water, weather that affects play and starvation damage. The storage and timing choices below remain proposals.

## Context and decision

A reconnect must restore a player's condition without replaying old sounds or finishing abandoned holds. The host resolves movement, meals and mining. Desktop clients consume stride counters and confirmed edits. The latest stride is enough after a delayed poll. Mining contact expires after 300 ms. The matching desktop builds use the high capability bit for extended snapshots including food in generator 9. The console and earlier frame layouts remain available for existing fixtures.

Reconstruct [water](../specs/16-waterways.md) and [rain](../specs/17-rain.md) from generator 9, the seed, clock and edits. Save each player's [food and partial timer](../specs/18-food.md) with their pack. Solo format 12 and shared format 0x434D3509 append three bytes per player. Generator 9 saves from before this change start full and upgrade on write. Generators 1 through 8 retain their prior terrain and survival rules.

## Alternatives, risks and revisit conditions

A persistent fluid grid could support delayed flooding and reservoirs at the cost of another recovery path. Current channels settle immediately within six cells. Revisit for pumps, long channels or finite sources. Independent audiovisual clocks risk drift between seats. Revisit the extended snapshot layout before supporting mixed builds or more seats. Long stalls can interrupt holds and skip strides. [Session tests](../../tests/FoodCheck.java) verify per-seat meals, competing breaks and recovery.
