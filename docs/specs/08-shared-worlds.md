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

## M4.2 · Play in two graphical windows

- **M4.2-AC1.** Join the same host from two graphical clients. Aim both at the intact west amber and click in both. Each window automatically shows the exposed terrain. The two packs contain one total amber. A click aimed at a cell removed by the other player leaves the block behind it intact.
- **M4.2-AC2.** The player with an empty pack mines the eastern seam. Each window shows one amber for each player. Move one player with the keyboard. The other client receives that player's changed position while its own position stays fixed. On departure the remaining client sees its peer go offline.

Start the host as above. In two more Windows terminals run this from the repository root:

```bat
prototypes\libgdx\play.cmd --join-world
```

Each miner starts overlooking the same amber seam. Click once to capture the mouse, aim and click again to mine. Use WASD to move, Space to jump, left Ctrl to sprint, left Shift to crouch and Esc to release the mouse. Each window shows its own health and resources, the other miner's avatar and their amber count. A late join receives all edits since the host started. Single-player worlds use their existing launch and save paths.

The host simulates motion and collision at 60 ticks per second. It checks a mining request against the first solid block within five blocks of the player's eyes and the cell the player saw. Both conditions must agree. The host applies bare-hand harvesting rules, credits the initiating player's pack and sends the edit to each graphical client. These sessions support two players on one computer and end when both leave. M5 covers reconnect and recovery.

### Rendered verification

Package the desktop client, then run `python prototypes/libgdx/check_shared.py --rendered`. On 2026-12-05 the [two-window check](../../tests/SharedDesktopCheck.java) rendered the intact amber in both JVMs before delivering either click. It sampled pixels again after the race, checked both pack counts, mined east from the losing client, observed movement from the other window and verified peer departure. The same command passed the console race and reused-intent counterexample. Inputs were scripted.

`python prototypes/libgdx/check_replay.py --mesh-order` also passed the existing rendered boundary, inventory, bench, headless replay and interrupted-save regressions after sharing the ray traversal between the host and desktop.
