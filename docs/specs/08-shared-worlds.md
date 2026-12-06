# M4 · Share the meadow seam

The owner opened Phase 3 on 2026-12-05. The first M4 slice gives two local console clients a shared view of the two amber blocks across the meadow chunk boundary. The host owns the seeded terrain and keeps separate packs for its two connections. See the [proposed host decision](../adr/0002-shared-host.md).

- **M4.1-AC1.** Launch the host and join from two clients. Both see west and east amber and two empty packs. Have both mine west at once. Both see air to the west, amber to the east and one total amber in the winning player's pack.
- **M4.1-AC2.** Have the losing player repeat the same intent number against east, then send a new intent against east. The retry preserves the eastern block. The new intent awards the second player one amber. Looking from either client returns the same two empty cells and one amber per pack.

## Play the slice

From the repository root, launch each command in its own Windows terminal. Wait for the host to print its port before joining. Open the client command twice.

```bat
prototypes\libgdx\play.cmd --host
prototypes\libgdx\play.cmd --join
```

Both commands default to port 41027 and accept an explicit port as their last argument. Type `west` or `east` to mine and `look` to refresh the view. Each response shows the two cells and the amber count for both players. Type `quit` to leave. The host finishes when both admitted clients leave. Starting a new host creates a fresh world.

## Evidence on 2026-12-05

After packaging the desktop client, run `python prototypes/libgdx/check_shared.py` with JDK 21 or newer. The [integration check](../../prototypes/libgdx/check_shared.py) passed both criteria using a real host on an ephemeral loopback port. It synchronized two requests for the first block, reused the losing client's sequence number on the untouched block and verified both inventories after a fresh request. A second host exercised two packaged console clients through the desktop launcher entry point. The single-player headless replay and interrupted-save checks passed as well.

This slice covers two fixed mining targets with bare hands. The next M4 slice is to join through the graphical client and see the host's terrain edit during play. Player movement and equipped tools will require per-player simulation state. M5 covers reconnect and recovery.
