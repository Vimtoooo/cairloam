# ADR 0002 · Shared-world authority

**Proposed, 2026-12-05.** The owner approved starting Phase 3. The prototype uses a single authoritative host. The production transport and hosting model remain open.

Two clients can target the same cell before either sees the other's action. Independent client awards would require reconciliation of terrain and inventories. The prototype instead applies the existing mining rule on the host and credits the initiating connection's pack while holding the same lock. Each connection has its own increasing intent number. Clients read a snapshot produced during that operation. Network reads and writes occur outside the lock.

The [M4 race and retry checks](../specs/08-shared-worlds.md) exercise this choice on loopback. A fixed two-player, in-memory session makes competing actions reproducible. Losing a connection consumes that session's player slot. Host interruption discards the world. Revisit identity and persistence for M5, and revisit snapshots and serialization cost when graphical clients stream a larger world. An alternative is a simulation tick queue that orders player input alongside movement and creature updates.

The completed M4 prototype also accepts graphical input. The host ticks each player's movement on the same clock, resolves mining using that player's pose and sends current player state plus newly mined cells. The [rendered race](../specs/08-shared-worlds.md#rendered-verification) verifies the shared edit and per-player credit. The edit history lasts for the session and grows with the number of removed cells. M5 will need a recovery baseline and durable player identity.
