# Stage F · Survival and accessibility

On 2026-12-19 the owner approved F37 through F39 in separate PRs, all gameplay keyboard actions, and free healing at any food level with Hunger Off. See the [state proposal](../adr/0011-recovery.md).

## F37 · Recovery

- F37-AC1. Injure a player to two hearts at five food. A plus appears beside the hearts. At 1,199 active steps nothing changes. At 1,200 expect three hearts and four food. Full health stops recovery.
- F37-AC2. Take damage just before healing and count again from the next step. Absorption preserves progress. Respawn clears it.
- F37-AC3. Resolve normal food drain first. Dropping below five clears progress. Eating back to five starts a fresh interval. Slow keeps the full recovery speed. Off ignores the threshold and cost.
- F37-AC4. Pause solo, skip to morning and disconnect a seat. Only simulated player steps count. Interrupt publication, reopen and reconnect B first. Verify each seat resumes its own committed interval.

Run the offline package and [desktop suites](25-stage-e.md#verification-and-handoff) with disposable worlds. [StageFCheck](../../tests/StageFCheck.java) runs in the shared suite. The original build failed the one-heart check. The focused checks passed after implementation. The legacy pick fixture removes the two new bytes when constructing a format 12 save. Human readability and tuning remain open.

## F38 · Danger feedback

- F38-AC1. With details hidden, take a prowler hit, block a rush, starve and encounter lightning. Expect a directional arrow, shield, empty fruit and bolt respectively. Blocked hits say Blocked. The static, labeled cues require neither color nor audio.
- F38-AC2. Turn during the 1.5 second cue. A creature bearing follows the camera. A fatal hit still names its source.
- F38-AC3. At two food or fewer inspect the selected food or two-leaf alternative. Verify that the hint clears on eating above two, disabling hints or turning hunger off.
- F38-AC4. Reconnect while a cue is active. The first snapshot establishes a baseline. Duplicate sequences never restart the cue. Test with two seats, Reduced Motion and mute.

The F37 rendered shared suite passed with JDK 25 bin first on PATH. The F38 focused checks verify turning, absorption, a lethal hunger event, greens, a fresh snapshot and replay suppression. Protocol 11 adds four bytes per desktop snapshot at idle. During a cue it adds eleven bytes plus the source name in modified UTF-8 in total. Compact clients keep their layout. Only the latest hit is displayed. Visual comfort needs a player.
