# Stage G gardens and cooking

The owner approved F47–F49 on 2026-12-21. The goal is to prepare a working settlement, travel and return to useful supplies. Later automation and settlement features remain proposals. Crops advance on the shared running-world clock, including outside the loaded area. Solo pause and an empty host stop that clock.

## F47 farming and crop growth

**F47-AC1.** In a new garden world, gather squash seeds from wild plants near the meadow. Select a seed and right-click clear soil. The seed is spent once. Squash shows seedling, growing and ripe stages over 9,000 dry ticks. Existing grain, beans and roots retain their rates.

**F47-AC2.** Leave the garden while the world runs, save and reopen mid-growth, then harvest two squash and one seed. Early or full-pack harvests preserve the plant. A second claim cannot collect the same yield.

## F48 soil hydration and irrigation

**F48-AC1.** Aim at a planted garden crop with reminders enabled. The crosshair shows irrigated or dry soil and growing or ripe status. Connect same-level water through up to four horizontal soil steps. Watered garden crops consume three half-ticks per tick and dry crops consume two.

**F48-AC2.** Dam or drain a channel across a section boundary. The indicator and growth rate change with the water. Dry crops continue growing. Reload during growth and verify the remaining half-ticks survive. Water access is cached until terrain or flowing water changes.

## Verification

Run the offline package and shared checks with disposable worlds. [StageGCheck](../../tests/StageGCheck.java) covers crop growth, irrigation and recovery.
