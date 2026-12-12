# Current state

**Active story.** [Shared crafting](specs/08-shared-worlds.md#shared-crafting) is implemented for review on 2026-12-12. Both miners can use the field pack or a placed bench for amber masonry and field benches. The host owns ingredient spending, results and belt swaps. The shared save format is unchanged.

- **Evidence.** The packaged Windows checks covered personal crafting, bench access and removal across two windows, lost replies, rejoin and B-first restart. Home-screen and solo regressions passed. See [SC-AC1 through SC-AC3](specs/08-shared-worlds.md#shared-crafting).
- **Next step.** Review the [two-player controls](../prototypes/libgdx/README.md#two-player-shared-meadow) with both clients on this build. The owner handles merge. [ADR 0002](adr/0002-shared-host.md) remains proposed. Shared storage is a separate follow-up.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.
