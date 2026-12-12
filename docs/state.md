# Current state

**Active story.** [Shared placement](specs/08-shared-worlds.md#shared-placement) is implemented for review on 2026-12-12. Both graphical clients can build from the belt. The host checks the face, the selected material and both miners' positions before committing a placement.

- **Evidence.** SP-AC1 through SP-AC4 passed with disposable worlds. The packaged Windows checks covered two windows, contention, rejected actions, a lost response, live rejoin, B-first restart and migration from mining-only saves. Home-screen and solo replay checks also passed.
- **Next step.** Review placement with two clients from the same build. The owner handles merge. [ADR 0002](adr/0002-shared-host.md) remains proposed. Shared crafting and storage are separate follow-ups.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.
