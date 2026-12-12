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

Both commands default to port 41027 and accept an explicit port as their last argument. Type `west` or `east` to mine and `look` to refresh the view. Each response shows the two cells and the amber count for both players. Type `quit` to leave. The original M4 host finished when both clients left. The current host keeps listening until stopped. Without a save path it creates a fresh world.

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

The host simulates motion and collision at 60 ticks per second. It checks a mining request against the first solid block within five blocks of the player's eyes and the cell the player saw. Both conditions must agree. The host applies bare-hand harvesting rules, credits the initiating player's pack and sends the edit to each graphical client. These sessions support two players on one computer.

### Rendered verification

Package the desktop client, then run `python prototypes/libgdx/check_shared.py --rendered`. On 2026-12-05 the [two-window check](../../tests/SharedDesktopCheck.java) rendered the intact amber in both JVMs before delivering either click. It sampled pixels again after the race, checked both pack counts, mined east from the losing client, observed movement from the other window and verified peer departure. The same command passed the console race and reused-intent counterexample. Inputs were scripted.

`python prototypes/libgdx/check_replay.py --mesh-order` also passed the existing rendered boundary, inventory, bench, headless replay and interrupted-save regressions after sharing the ray traversal between the host and desktop.

## M5 · Reconnect and recover

Use one PowerShell terminal per process, starting at the repository root. This example uses a disposable save under the Windows temporary directory. Wait for the port announcement before joining.

```powershell
.\prototypes\libgdx\play.cmd --host 41027 "$env:TEMP\cairloam-m5-meadow.save"
```

Open the two graphical players in separate terminals. Press 1 through 9 to select a belt slot.

```powershell
.\prototypes\libgdx\play.cmd --join-world 41027 A
.\prototypes\libgdx\play.cmd --join-world 41027 B
```

To leave as A, focus A's window and press **Alt+F4**. B can keep playing. To rejoin, run the A command again. For the console client use `.\prototypes\libgdx\play.cmd --join 41027 A` and type `quit` to leave. Each seat can have one active connection. A saved host requires an explicit seat.

To reopen the session, close the two client windows and press **Ctrl+C** in the host terminal. If Windows asks whether to terminate the batch job, enter **Y**. Repeat the host command with the same save path, then run the B and A commands in either order. Mining, placement and belt changes commit before the response. Movement checkpoints once per second of active simulation and on departure. Force-stopping the host can rewind movement to its last checkpoint.

| Criterion | Setup, action and observable result |
|---|---|
| M5-AC1 | With distinct packs, A leaves after moving. B mines more soil. A returns with the recorded pose, ordered pack and belt. The new client receives the complete edit history, including B's latest cell. |
| M5-AC2 | Restart with two saved miners. B joins first, followed by A. Compare each client's position, all 18 material and quantity pairs, belt and four edited cells to its recorded state. |
| M5-AC3 | A sends a mine. B observes the award while A's response is unread. Drop A's connection and retry on return. Both clients see one award. Reusing the sequence against the intact neighboring cell preserves it. |
| M5-AC4 | Halt the host after flushing a staged mine and before publication. Reopen the committed path and observe intact terrain and empty packs. Commit the mine, kill the process and reopen again. Both seats see the removed block and one award. |

The [packaged check](../../prototypes/libgdx/check_shared.py) drives the socket and crash cases. Its `--rendered` option runs the [two-window scenario](../../tests/SharedDesktopCheck.java). The [proposed host decision](../adr/0002-shared-host.md) describes the identity and commit choices.

On 2026-12-06, `python prototypes/libgdx/check_shared.py --rendered` passed all four M5 criteria on Windows with JDK 25 and disposable saves. The interruption fixture exited with code 73 after flushing the replacement. The previous commit reopened successfully. After publication a forcibly stopped host restored the new commit and rejected a replay against the other block. The graphical check compared all 18 slots and both selected belts against observations recorded before restart. `python prototypes/libgdx/check_replay.py --mesh-order` passed the single-player regressions. These runs used scripted input and process interruption on the local filesystem.

## Shared placement

- **SP-AC1.** Two miners holding blocks right-click the same visible face before either sees the edit. Exactly one block occupies the adjacent cell, one selected stack loses one item and both clients see the winning material.
- **SP-AC2.** Attempt placement in either miner's body, with an empty belt slot, or against a stale face. Terrain and both packs stay unchanged.
- **SP-AC3.** Lose a placement response, reclaim the seat, then replay the intent against another valid face. Only the first placement and debit survive. Restart and join in reverse order to recover the same cells and packs.
- **SP-AC4.** Reopen an M5 mining-only save and continue playing. Earlier removals retain their meaning. New saves store each change's resulting material, including air, so a cell may be mined and rebuilt repeatedly.

To try it, open two windows through Multiplayer. Click to capture the mouse, mine soil with the left button, press the number of its belt slot (1-9), and right-click the face of a nearby block. The soil appears in the adjacent cell for both miners. Leave the session in the second window and rejoin the same seat to see the build again. Use the same client build in both windows.

On 2026-12-12, `python prototypes/libgdx/check_shared.py --rendered` passed SP-AC1 through SP-AC4 on Windows with disposable saves. Two graphical clients saw soil placed above amber and the observer rejoined with the same block visible. Socket checks raced two placements, rejected invalid faces and occupied destinations, and recovered a mined and rebuilt block. Replaying a lost response against a second reachable cell left the pack unchanged. A fresh intent succeeded there after restart. The M5 interruption check still uses a mining edit. These checks use scripted input.

Keep a copy of an older save if you plan to return to the previous build. The next shared checkpoint upgrades the file and the previous build cannot read it.

## Shared crafting

- **SC-AC1.** Mine four soil as A and two amber as B. Open the field pack with E. The square of four soil makes one field bench and two adjacent amber make one masonry. A shortage, unmatched pattern or lack of room preserves all slots.
- **SC-AC2.** A places the bench. Either player can right-click it and craft using their own pack in the larger grid. Remove it before a pending craft reaches the host or aim at another block. The host rejects the stale request and preserves both packs.
- **SC-AC3.** Disconnect after sending a craft without reading the reply. Rejoin with enough ingredients for another craft. Retry the same intent, then restart and reconnect B first. Both packs, the placed bench and the single debit agree. A fresh intent can spend the remaining ingredients.

The shared catalog uses the existing field bench and amber masonry patterns. Storage and ridge equipment remain outside this slice. The [proposed host decision](../adr/0002-shared-host.md) covers the shared checkpoint and per-seat intent counter.

On 2026-12-12, `python prototypes/libgdx/check_shared.py --rendered` passed SC-AC1 through SC-AC3 with disposable Windows sessions. A made a bench through E and placed it. B used it to craft masonry and returned to the hand grid when A removed it. Socket checks preserved all 18 full stacks on rejection, refused a storage pattern even with enough materials and accepted a supported pattern at the same bench. A lost reply and repeated belt swap caused no duplicate change. Both packs and the bench survived a forced restart with B first.

`python prototypes/libgdx/check_home.py` and `python prototypes/libgdx/check_replay.py --mesh-order` passed. Input was scripted. The interruption during publication still uses a mining action. The crafting recovery case stops the host after a committed craft.

## Shared storage

- **SS-AC1.** At a placed workbench, craft a storage box from two soil and one masonry. Place it and have both miners open it. A deposits half of seven soil. Both see four stored and A keeps three. B can withdraw into B's own pack.
- **SS-AC2.** Both miners request the same remaining stack at once. Exactly one receives it. A full pack leaves the box unchanged and a nearly full pack takes only what fits. Reject stale or unreachable targets and never break a nonempty box.
- **SS-AC3.** Lose a transfer response, reconnect and retry. Restart with B first. Recover the same contents and ordered packs without a second transfer. Interrupt a transfer before publication and recover the previous complete state.
- **SS-AC4.** Empty the box and break it while the other miner is looking inside. The view closes and the breaker gets one empty box. An old request cannot affect a replacement at the same coordinates.

The [shared crafting](#shared-crafting) catalog now includes the workbench storage pattern. [Solo storage](06-gather-and-store.md) keeps its spill and pickup behavior.

On 2026-12-12, `python prototypes/libgdx/check_shared.py --rendered` passed SS-AC1 through SS-AC4 on Windows. The [graphical check](../../tests/SharedDesktopCheck.java) started with a bench, nine soil and one masonry in a disposable session. A made and placed the box. B watched four soil arrive, took them and broke the empty box. A returned to the field pack with three soil. Socket tests rejected a changed source count and a replaced box. A forced halt after flushing four stored soil left seven in the committed pack and zero in the committed box. The published transfer later reopened with three carried and four stored.

A separate disposable check started two boxes with seven and nine soil, withdrew half from the first, killed the host and recovered three and nine respectively. `python prototypes/libgdx/check_home.py`, `python prototypes/libgdx/check_replay.py --mesh-order` and `python scripts/check_docs.py` passed. Graphical input was scripted. Use the [same build on both clients](../../prototypes/libgdx/README.md#two-player-shared-meadow) and keep a copy before upgrading older saves. The [proposed host decision](../adr/0002-shared-host.md) describes the format change.

## Multiplayer exploration

- **ME-AC1.** Create a shared world with a signed seed. Reject malformed input. Join both seats, reopen with B first and verify the same seed and generator. New worlds span x and z from -512 through 511. Existing shared saves retain their generator, boundaries and edits.
- **ME-AC2.** A leaves camp while B stays behind. Stream the occupied terrain independently. Gather flint and make a personal pick, then mine ridgeglass east of the meadow. A missing pick leaves the deposit intact. B sees A's edit and A sees B's camp edit across the unloaded distance.
- **ME-AC3.** Restart while the miners are far apart. Recover their positions, separate tools, packs and edits. Return to camp, use the workbench and mark the camp with ridgeglass. Keep both miners on one grazer patrol clock.

The [solo exploration checks](02-exploration.md) describe the column budget and safe edge. The [shared host proposal](../adr/0002-shared-host.md) covers saved identity and snapshots.

On 2026-12-12, `python prototypes/libgdx/check_shared.py --rendered` passed the [seed and border checks](../../tests/SharedExplorationCheck.java) and [two-window trip](../../tests/SharedDesktopCheck.java) on Windows. A sprinted and jumped east on seed -3. B built a bench after A passed X 82. Their distant meshes left the loaded set while remote edits remained available. A failed to harvest ridgeglass bare-handed, made a pick with U and obtained one unit. After B joined first on restart, A returned to the bench and made and placed the marker. Both players saw it.

`python prototypes/libgdx/check_home.py` rejected an invalid seed and reopened -9123 through the menu. `python prototypes/libgdx/check_replay.py --mesh-order` passed solo regressions. Separate socket checks compared patrol phases on staggered joins and verified that a conflicting seed failed without modifying the committed file. Input was scripted. Human navigation and discovery remain unverified. See the [Windows commands](../../prototypes/libgdx/README.md#explore-together).

## Player characters

- **PC-AC1.** Two graphical clients see the other seat as an articulated miner with its own colors and a Player A or Player B nameplate. The first-person camera stays unobstructed. Disconnect and rejoin to recover the same identity.
- **PC-AC2.** Turn, walk, crouch, jump and mine. The observer sees facing, alternating limbs, a low stance, an airborne pose and a single arm swing for an accepted edit. Replaying or rejecting a mine adds no gesture.
- **PC-AC3.** Hide the label behind terrain, outside the camera and beyond reading distance. On departure remove the character and label together. Character animation never changes collision or saved progress.

On 2026-12-12 the [two-window check](../../tests/SharedDesktopCheck.java) read the nameplate stripe from the framebuffer, turned away, inserted a blocking cell in the observer's test world and watched the other miner crouch, walk, jump, mine and leave. The [socket check](../../prototypes/libgdx/check_shared.py) verified yaw and pitch and confirmed that replaying and rejecting a mine leave the swing counter unchanged. A 640 by 480 capture revealed a control hint overlapping the nameplate. A second capture confirmed the revised spacing.

The camera remains first-person. The other miner wears teal for A or rust for B. A dark label with matching trim follows the head within 32 blocks. Animation uses transient pose data and local elapsed time. The host still controls movement, collision and edits.
