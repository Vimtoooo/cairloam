# Current state

**Phase:** Shared worlds. The owner opened Phase 3 on 2026-12-05.

- **Active story:** M4 is in progress. Two loopback console clients can mine the meadow seam through a shared host. [M4.1 acceptance checks and launch commands](specs/08-shared-worlds.md).
- **Evidence:** The packaged host awarded one amber in a two-client race. A reused intent left the second block intact. A fresh intent credited the other player and both clients saw matching state. The headless single-player regressions passed.
- **Decision:** The [host authority ADR](adr/0002-shared-host.md) is proposed. This prototype keeps the session in memory.
- **Next step:** Connect the graphical client to the host and verify an edit is visible to the second player. Reconnect and interruption recovery belong to M5.
- **Phase 2 follow-up:** First-time ridgeglass discovery, workbench balance and physical control feel await human observations. The [terrain comparison](specs/02-exploration.md) is complete.
