# Current state

**Active story.** [Player characters](specs/08-shared-worlds.md#player-characters) are implemented for review on 2026-12-12. The local camera stays first-person. The other seat has an articulated miner, visible actions and a nameplate.

- **Evidence.** Two packaged clients verified nameplate pixels, occlusion, poses and departure. Rejected and retried actions produced no additional swings. Menu and solo regressions passed.
- **Next step.** Review both seats at close range and while exploring. The owner handles merge. Character poses are transient and the save format is unchanged. [ADR 0002](adr/0002-shared-host.md) remains proposed.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.
