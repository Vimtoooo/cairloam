# Current state

**Active story.** [Player characters](specs/08-shared-worlds.md#player-characters) are implemented for review on 2026-12-12. The local camera stays first-person. The other seat has an articulated miner, visible actions and a nameplate.

- **Evidence.** Two packaged clients verified nameplate pixels, occlusion, poses and departure. Rejected and retried actions produced no additional swings. Menu and solo regressions passed.
- **Next step.** Review both seats at close range and while exploring. The owner handles merge. Character poses are transient and the save format is unchanged. [ADR 0002](adr/0002-shared-host.md) remains proposed.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.

## Seeded world generation

**Seeded landscapes.** Implemented for review on 2026-12-12. PR #21 has merged. Fresh solo and shared worlds use [generator 4](specs/02-exploration.md#seeded-landscapes). Earlier saves keep their generator. The [generation decision](adr/0003-seeded-landscapes.md) is proposed.

**Review step.** Create two fresh worlds with seed 41027 and one with 41028. Compare the view southeast of the meadow. The automated comparison matched all 360,000 pixels for the first pair. Changing the seed changed 294,014 pixels. The owner handles merges.
