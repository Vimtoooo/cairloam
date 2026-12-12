# Current state

**Active story.** [Multiplayer exploration](specs/08-shared-worlds.md#multiplayer-exploration) is implemented for review on 2026-12-12. New local worlds use a signed seed, expanded borders and two flint seams. Players can navigate to each other, make personal picks and build a trail marker at a shared bench.

- **Evidence.** Two packaged clients explored seed -3. The scout and builder loaded different terrain, saw each other's edits, reopened B first and marked camp. Home-screen and solo regressions passed.
- **Next step.** Review the [two-player expedition](../prototypes/libgdx/README.md#explore-together) with a disposable save. Prior shared worlds keep their original generator and upgrade file format on write. [ADR 0002](adr/0002-shared-host.md) remains proposed. The owner handles merge.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.
