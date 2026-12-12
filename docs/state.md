# Current state

**Active story.** [Stone and foundation](specs/04-block-interactions.md#stone-and-foundation) are in review on 2026-12-12. PRs #22 and #23 merged. Fresh solo and shared expeditions use generator 5. Old worlds keep their terrain.

- **Evidence.** A meadow shaft yielded 19 stone. The rendered floor and wall differed. Two seats agreed on one stone harvest after a retry and reverse-order restart.
- **Next step.** Review the depth and pick requirement in a fresh world. The owner handles merge.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.

## Seeded world generation

**Seeded landscapes.** Implemented for review on 2026-12-12. PR #21 has merged. Fresh solo and shared worlds use [generator 4](specs/02-exploration.md#seeded-landscapes). Earlier saves keep their generator. The [generation decision](adr/0003-seeded-landscapes.md) is proposed.

**Review step.** Create two fresh worlds with seed 41027 and one with 41028. Compare the view southeast of the meadow. The automated comparison matched all 360,000 pixels for the first pair. Changing the seed changed 294,014 pixels. The owner handles merges.
