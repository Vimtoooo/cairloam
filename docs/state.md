# Current state

**Phase 3, shared worlds.** M4 and the finite field pack have merged. M5 is implemented for owner review.

- **Acceptance evidence, 2026-12-06.** The [M5 packaged checks](specs/08-shared-worlds.md#m5--reconnect-and-recover) passed live rejoin, reverse-order restart, a lost mining response and interruption before atomic publication. The two-window run compared positions, all ordered slots and belt selections and recovered four terrain edits. Single-player replay, mesh ordering, inventory and save recovery passed.
- **Next step.** Review M5 and the [proposed host decision](adr/0002-shared-host.md). The owner handles merge and phase advancement.
- **Independent playtests.** [Field pack usability](specs/09-field-pack.md), first-time [ridgeglass discovery](specs/03-ridge-survival.md), bench balance and physical control feel still need human observations. Shared placement, crafting and storage remain follow-ups.
