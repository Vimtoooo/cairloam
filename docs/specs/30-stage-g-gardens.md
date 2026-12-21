# Stage G gardens and cooking

The owner approved F47–F49 on 2026-12-21. The goal is to prepare a working settlement, travel and return to useful supplies. Later automation and settlement features remain proposals. Crops advance on the shared running-world clock, including outside the loaded area. Solo pause and an empty host stop that clock.

## F47 farming and crop growth

**F47-AC1.** In a new garden world, gather squash seeds from wild plants near the meadow. Select a seed and right-click clear soil. The seed is spent once. Squash shows seedling, growing and ripe stages over 9,000 dry ticks. Existing grain, beans and roots retain their rates.

**F47-AC2.** Leave the garden while the world runs, save and reopen mid-growth, then harvest two squash and one seed. Early or full-pack harvests preserve the plant. A second claim cannot collect the same yield.

## F48 soil hydration and irrigation

**F48-AC1.** Aim at a planted garden crop with reminders enabled. The crosshair shows irrigated or dry soil and growing or ripe status. Connect same-level water through up to four horizontal soil steps. Watered garden crops consume three half-ticks per tick and dry crops consume two.

**F48-AC2.** Dam or drain a channel across a section boundary. The indicator and growth rate change with the water. Dry crops continue growing. Reload during growth and verify the remaining half-ticks survive. Water access is cached until terrain or flowing water changes.

## F49 expanded cooking

**F49-AC1.** At a campfire, discover Squash bowl from squash or marsh bean. Cook one of each into a meal restoring five food, subject to the existing food cap. Keep existing campfire recipes available.

**F49-AC2.** With a full pack and no room for the result, attempt cooking. Both ingredients remain. Check single clicks and batches with staged and unstaged ingredients. A meal on the cursor must still fit in the pack after payment. A missing campfire rejects the action. Repeat with shared clients and verify the host commits each successful exchange once.

**F49-AC3.** Inspect the solo and shared catalogs. Each lists Garden stew and Squash bowl exactly once.

## Verification

Run the offline desktop package and `python prototypes/libgdx/check_shared.py` with disposable worlds. [StageGCheck](../../tests/StageGCheck.java) exercises new and previous generators, irrigation changes, save recovery, full inventories and cooking. The automated checks do not establish discovery or food balance in a live play session.

New garden worlds use generator 15. Existing worlds retain their generator and existing crops. Use matching desktop protocol 17 clients. See the [storage decision](../adr/0014-garden-state.md).

## Verification on 2026-12-21

The offline desktop package and focused crop and irrigation builds passed. The shared suite passed the new garden checks, including a repeated cooking request and a restart with both seats. Replay and home checks passed. The documentation check verified 62 documents.

The desktop checks reported the existing LWJGL JNI and deprecated API warnings. Live garden discovery, indicator readability and food balance still need a player review.

## PR 123 review fixes on 2026-12-21

**F47-AC3.** Save a generator 14 world with an unclaimed recovery cache, reopen and save it in the garden build, then load it with the original build. The original reader at `ca650b3` rejected the expanded cache before the fix and reopened the revised save with one cache. The automated check verifies the 53-entry layout, the last legacy material and the new meal count in a garden cache.

The [garden checks](../../tests/StageGCheck.java) now gather wild seed and run 9,000 dry ticks away from camp with grain alongside and a restart at tick 4,500. They compare the prompt and growth rate across a blocked soil path with fixture water. Two protocol 17 clients claim the same squash and reopen with B first. The [rendered guest check](../../tests/HomeDesktopCheck.java) counts both meal entries and stages squash and bean at a campfire. The older protocol cooking check remains for request replay.

These checks passed from the project root with JDK 25 first on PATH and disposable worlds.

- `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package`
- `python prototypes/libgdx/check_shared.py --rendered`
- `python prototypes/libgdx/check_replay.py --rendered`
- `python prototypes/libgdx/check_home.py`
- `python prototypes/libgdx/check_playtest.py`
- `python scripts/check_docs.py`

The cross-build exercise used a solo fixture. Shared saves use the same recovery cache writer. Human assessment of discovery, cue readability and balance remains open.
