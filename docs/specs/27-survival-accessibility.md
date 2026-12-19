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

## F39 · Keyboard and survival display

- F39-AC1. Open Settings > Controls > Keyboard bindings. Select Eat, press J and cancel, then repeat and swap. Restart and confirm the guide and prompts follow the keys. Reset Controls without changing Interface. Esc cancels capture. A shared action such as a belt slot may require swapping assignments in both gameplay and inventory. Show all affected actions before confirmation.
- F39-AC2. Exercise movement, hotbar, eating, journal and details in both modes. Check the pack and map shortcuts separately. The same key may have different actions in separate contexts. Keep menu, text and mouse controls fixed.
- F39-AC3. Type gameplay keys while searching, naming a cabinet and editing a pin. No world action should fire. Reopen a different desktop profile and expect its own layout. Malformed preferences recover independently.
- F39-AC4. Change Interface > Survival icon size between 100%, 125% and 150%. Independently toggle Numeric health and Numeric food. Check full, partial and empty states with worn equipment at 768 × 576 and 1280 × 720. Defaults retain the original size and hide numbers.

Local preferences store changed `key.<action>` codes plus `iconSize`, `healthNumber` and `foodNumber`. Controls reset clears bindings. No keys are sent to the host.

## Verification on 2026-12-19

Put JDK 25 bin first on PATH to let the shared harness stop its host directly. Use the [package and suite commands](25-stage-e.md#verification-and-handoff). The initial rendered check caught a half-pixel shift from rounding icon origins. Preserving the belt origin fixed it. [Pixel checks](../../tests/PixelCheck.java) sample nine icon centers and both numeric regions in every size and numeric combination. [Menu checks](../../tests/HomeDesktopCheck.java) exercise capture, cancel and swap. [Shared checks](../../tests/StageFCheck.java) include a B-first recovery one tick before healing, sleep and every binding round trip.

Two runs of the [expedition benchmark](../benchmarks/expedition-stability.md) on the RTX 3050 Laptop GPU measured grove, rain and swim p95 intervals of 7.12/7.11/7.11 and 7.11/7.16/7.11 ms. Worst frames were 8.38 and 8.18 ms. Peak working sets were 356.2 and 350.4 MiB, above the earlier 335.7 and 329.1 MiB. Intervening features and short VSync-limited runs prevent attributing that difference to Stage F.

For a direct comparison compile the simulation and save classes from `dc4376d` and the candidate against the same desktop dependencies. Construct seed 41027, generator 14 from the first-trip fixture. Save once solo, then as two identical shared seats with no edits. File lengths changed from 12,861 to 12,863 bytes solo and from 12,853 to 12,857 shared. In separate JVMs run six batches of 12,000 stationary player steps, restoring two hearts, five food and zero hunger ticks every 1,200 steps. Excluding the first batch, baseline times ranged from 266 to 378 ns per step and candidate times from 277 to 631 ns. This short sample excludes world simulation and is too variable to isolate a cost.

The solo replay exercises rebound Eat, Journal, Details, hotbar and Map actions. Typing in recipe search, cabinet and map naming leaves the active panel intact. Human balance, accessibility, a full physical-key sweep in both modes and the combined ridge playtest remain open. The review was a single-agent self-check.

The offline package, rendered solo replay, rendered shared suite, home, playtest harness and Markdown checks passed. A subsequent visual check found overlapping low-food, tool and hit messages. The final package moves the hit cue above the crosshair. The wide pixel test now samples its arrow alongside the warnings and passed after the move. Visual inspection confirmed the three messages remain separate at 150%. The complete suites preceded that final positioning adjustment.
