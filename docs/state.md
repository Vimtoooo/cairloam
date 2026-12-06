# Current state

**Phase:** Shared worlds. The owner opened Phase 3 on 2026-12-05.

- **Active story:** M4 implementation is complete for review on PR #13. Two graphical clients share a local simulation and see the other miner move and harvest. See [launch commands and acceptance evidence](specs/08-shared-worlds.md).
- **Evidence:** Both rendered windows saw the same ore disappear in a contested mine. The host awarded one amber, preserved the block behind it and credited the second seam to the other player. The rendered and headless single-player regressions passed.
- **Decision:** The [host authority ADR](adr/0002-shared-host.md) remains proposed. The two-player session is local and in memory.
- **Next step:** Review M4. M5 will add reconnect and interruption recovery for a shared session.
- **Phase 2 follow-up:** First-time ridgeglass discovery, workbench balance and physical control feel await human observations. The [terrain comparison](specs/02-exploration.md) is complete.
