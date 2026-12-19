# Stage F · Survival and accessibility

On 2026-12-19 the owner approved F37 through F39 in separate PRs, all gameplay keyboard actions, and free healing at any food level with Hunger Off. See the [state proposal](../adr/0011-recovery.md).

## F37 · Recovery

- F37-AC1. Injure a player to two hearts at five food. A plus appears beside the hearts. At 1,199 active steps nothing changes. At 1,200 expect three hearts and four food. Full health stops recovery.
- F37-AC2. Take damage just before healing and count again from the next step. Absorption preserves progress. Respawn clears it.
- F37-AC3. Resolve normal food drain first. Dropping below five clears progress. Eating back to five starts a fresh interval. Slow keeps the full recovery speed. Off ignores the threshold and cost.
- F37-AC4. Pause solo, skip to morning and disconnect a seat. Only simulated player steps count. Interrupt publication, reopen and reconnect B first. Verify each seat resumes its own committed interval.

Run the offline package and [desktop suites](25-stage-e.md#verification-and-handoff) with disposable worlds. [StageFCheck](../../tests/StageFCheck.java) runs in the shared suite. The original build failed the one-heart check. The focused checks passed after implementation. The legacy pick fixture removes the two new bytes when constructing a format 12 save. Human readability and tuning remain open.
