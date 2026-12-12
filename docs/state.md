# Current state

**Proposed next task — torches and dynamic block lighting.** Confirm scope with the owner before implementation. Compare a meadow, a shaft and an enclosed room at dusk and midnight. The current scene tint darkens enclosed spaces too. Start with the [day and night checks](specs/02-exploration.md#day-and-night), `ExpeditionSky.java` and `TripTerrain.java` under `prototypes/libgdx/`.

**Suggested acceptance check.** Place a torch near a chunk boundary at night. Verify that nearby faces brighten, solid walls block light and removing the torch restores darkness. Check both players, chunk reload and save recovery. Keep the independent playtests below open.

## Day and night

PR #25 merged into the stone branch after PR #24 reached main. This follow-up carries the same tested implementation to main. The clock starts at 09:00. One day takes 12 minutes of simulation. The shared host keeps time while either seat is connected.

- **Evidence.** Midnight rollover, older saves, a late join, an idle host and B-first restart passed. Rendered checks sampled the sun, dusk, stars, moon and ground shading.

## Underground terrain

[Stone and foundation](specs/04-block-interactions.md#stone-and-foundation) merged in PR #24. Fresh solo and shared expeditions use generator 5. Old worlds keep their terrain.

- **Evidence.** A meadow shaft yielded 19 stone. The rendered floor and wall differed. Two seats agreed on one stone harvest after a retry and reverse-order restart.
- **Playtest.** Review the depth and pick requirement in a fresh world.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.

## Seeded world generation

**Seeded landscapes.** Merged in PR #23. The original solo and shared worlds used [generator 4](specs/02-exploration.md#seeded-landscapes). Earlier saves keep their generator. The [generation decision](adr/0003-seeded-landscapes.md) is proposed.

**Generator 4 evidence.** Two fresh worlds with seed 41027 and one with 41028 were compared southeast of the meadow. The automated comparison matched all 360,000 pixels for the first pair. Changing the seed changed 294,014 pixels. The owner handles merges.
