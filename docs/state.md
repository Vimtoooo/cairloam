# Current state

**Next step — owner review of [torchlight](specs/02-exploration.md#torchlight).** The owner approved torches and sky exposure on 2026-12-12. Review the feature branch `codex/torch-lighting` and [ADR 0004](adr/0004-block-light.md), which remains proposed. The owner handles the merge.

- **Try it.** In a disposable expedition, open the pack and choose Torch. One amber above one soil makes one torch. Place it beside a wall, close the roof and mine it again. Assess whether the unlit floor is readable and the recipe affordable.
- **Evidence.** LT-AC1 through LT-AC5 cover solo recovery, shared retries and B-first restart, sky exposure, a blocked source, chunk reload and both midnight views. The [comparison](specs/02-exploration.md#torchlight) records the pixels and commands. Sustained edit performance and human visibility remain unmeasured.
- **Compatibility.** Use matching desktop and host builds. Older saves upgrade on write to solo format 10 or shared format 0x434D3507. Earlier builds cannot reopen upgraded saves.

## Day and night

PR #25 merged into the stone branch after PR #24 reached main. PR #26 brought it to main. The clock starts at 09:00. One day takes 12 minutes of simulation. The shared host keeps time while either seat is connected.

- **Evidence.** Midnight rollover, older saves, a late join, an idle host and B-first restart passed. Rendered checks sampled the sun, dusk, stars, moon and ground shading.

## Underground terrain

[Stone and foundation](specs/04-block-interactions.md#stone-and-foundation) merged in PR #24. Fresh solo and shared expeditions use generator 5. Old worlds keep their terrain.

- **Evidence.** A meadow shaft yielded 19 stone. The rendered floor and wall differed. Two seats agreed on one stone harvest after a retry and reverse-order restart.
- **Playtest.** Review the depth and pick requirement in a fresh world.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.

## Seeded world generation

**Seeded landscapes.** Merged in PR #23. The original solo and shared worlds used [generator 4](specs/02-exploration.md#seeded-landscapes). Earlier saves keep their generator. The [generation decision](adr/0003-seeded-landscapes.md) is proposed.

**Generator 4 evidence.** Two fresh worlds with seed 41027 and one with 41028 were compared southeast of the meadow. The automated comparison matched all 360,000 pixels for the first pair. Changing the seed changed 294,014 pixels. The owner handles merges.
