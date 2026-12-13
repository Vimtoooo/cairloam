# Current state

**Next step - review the [seven texture stages](specs/12-pixel-art.md).** Test the complete stack on `codex/living-world`. The owner handles merges. Merge from the last stage back to the first so each feature reaches its parent before that parent merges. PR #40 targets main.

**Rendering.** The atlas, scene lighting, face art, pack, first-person models, skins and particles are presentation changes. The existing world and inventory rules still apply. The [verification notes](specs/12-pixel-art.md#verification-on-2026-12-13) cover reproducible checks and remaining human review.

PRs #35 through #39 were merged into their respective bases. The first texture branch carries the complete expedition tree into the stack.

**Compatibility.** New expeditions use generator 8. Use matching client and host builds. Earlier builds cannot open the new solo format 11 or shared format 0x434D3508.

PR #34 merged [dropped ridgeglass guidance](specs/03-ridge-survival.md#dropped-ridgeglass). The owner closed the recovery cycle on 2026-12-13.

## Settings

PR #33 merged [settings recovery](specs/10-home-screen.md#settings-recovery). HOME-AC10 passed with disposable preferences.

## World picker

PR #32 merged [world picker recovery](specs/10-home-screen.md#world-picker-recovery). HOME-AC8 and HOME-AC9 passed with disposable worlds. Healthy worlds remain accessible when a listing or Continue fails.

## World seeds

PR #31 merged [world seed guidance](specs/10-home-screen.md#world-seeds). HOME-AC6 and HOME-AC7 passed with a fresh solo process and a two-seat host restart.

## Field pack

PR #30 merged [ingredient previews](specs/09-field-pack.md#ingredient-preview) for hand and workbench crafting. Human readability and recipe balance remain open.

## Flint guidance

PR #29 merged the [nearest-seam guide](specs/03-ridge-survival.md#flint-guidance) for solo and shared expeditions. The independent M3.4 session still needs a first-time player. Give that player only the goal in the [session instructions](specs/03-ridge-survival.md#first-time-session).

## Lighting performance

PR #28 merged the [benchmark](specs/02-exploration.md#corner-edit-measurements) and shared scan. The two runs measured p95 edit times of 5.17–5.41 ms after sharing one terrain scan across adjacent meshes. LT-AC6 and LT-AC7 cover repeated edits and partially loaded neighbors. The owner handles merges.

## Torchlight

[Torches and sky exposure](specs/02-exploration.md#torchlight) merged in PR #27. The [lighting decision](adr/0004-block-light.md) remains proposed.

- **Try it.** In a disposable expedition, open the pack and choose Torch. One amber above one soil makes one torch. Place it beside a wall, close the roof and mine it again. Assess whether the unlit floor is readable and the recipe affordable.
- **Evidence.** LT-AC1 through LT-AC5 cover solo recovery, shared retries and B-first restart, sky exposure, a blocked source, chunk reload and both midnight views. The [comparison](specs/02-exploration.md#torchlight) records the pixels and commands. Human visibility and recipe balance still need playtesting.
- **Compatibility.** Use matching desktop and host builds. Older saves upgrade on write to solo format 10 or shared format 0x434D3507. Earlier builds cannot reopen upgraded saves.

## Day and night

PR #25 merged into the stone branch after PR #24 reached main. PR #26 brought it to main. The clock starts at 09:00. One day takes 12 minutes of simulation. The shared host keeps time while either seat is connected.

- **Evidence.** Midnight rollover, older saves, a late join, an idle host and B-first restart passed. Rendered checks sampled the sun, dusk, stars, moon and ground shading.

## Underground terrain

[Stone and foundation](specs/04-block-interactions.md#stone-and-foundation) merged in PR #24. PR #24 introduced generator 5. Old worlds keep their terrain.

- **Evidence.** A meadow shaft yielded 19 stone. The rendered floor and wall differed. Two seats agreed on one stone harvest after a retry and reverse-order restart.
- **Playtest.** Review the depth and pick requirement in a fresh world.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.

## Seeded world generation

**Seeded landscapes.** Merged in PR #23. The original solo and shared worlds used [generator 4](specs/02-exploration.md#seeded-landscapes). Earlier saves keep their generator. The [generation decision](adr/0003-seeded-landscapes.md) is proposed.

**Generator 4 evidence.** Two fresh worlds with seed 41027 and one with 41028 were compared southeast of the meadow. The automated comparison matched all 360,000 pixels for the first pair. Changing the seed changed 294,014 pixels. The owner handles merges.
