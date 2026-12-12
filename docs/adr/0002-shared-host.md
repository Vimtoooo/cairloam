# ADR 0002 · Shared-world authority

**Proposed, 2026-12-05.** The owner approved starting Phase 3. The prototype uses a single authoritative host. The production transport and hosting model remain open.

Two clients can target the same cell before either sees the other's action. Independent client awards would require reconciliation of terrain and inventories. The prototype instead applies the existing mining rule on the host and credits the initiating connection's pack while holding the same lock. Each connection has its own increasing intent number. Clients read a snapshot produced during that operation. Network reads and writes occur outside the lock.

The [M4 race and retry checks](../specs/08-shared-worlds.md) exercise this choice on loopback. A fixed two-player, in-memory session makes competing actions reproducible. Losing a connection consumes that session's player slot. Host interruption discards the world. Revisit identity and persistence for M5, and revisit snapshots and serialization cost when graphical clients stream a larger world. An alternative is a simulation tick queue that orders player input alongside movement and creature updates.

The completed M4 prototype also accepts graphical input. The host ticks each player's movement on the same clock, resolves mining using that player's pose and sends current player state plus newly mined cells. The [rendered race](../specs/08-shared-worlds.md#rendered-verification) verifies the shared edit and per-player credit. The edit history lasts for the session and grows with the number of removed cells. M5 will need a recovery baseline and durable player identity.

## M5 implementation proposal · 2026-12-06

The two local players choose fixed seats A and B. The save owns those seats and their intent counters. Each new connection starts its terrain cursor at zero and obtains its seat's last processed intent before issuing another. Departure releases the connection and freezes its miner. Duplicate seat claims fail. Disposable sessions also allow first-free admission. Explicit seats make reverse-order recovery predictable with no client-side files. Anyone on the same machine can select an offline seat. An opaque reconnect credential would support untrusted players but would need credential storage and a lost-credential policy. Revisit before network hosting.

A dedicated versioned shared file contains seed and generator version, the ordered list of mined cells, and both miners' poses, motion, survival state, belt selections, ordered bags and intent counters. Two single-player files could commit different halves of the same mining award. The host instead serializes the whole session under its simulation lock, flushes a sibling staging file, then atomically replaces the committed file. Recovery reads only the committed path. A file lock excludes concurrent writers. A write failure stops simulation and further awards until restart. The local filesystem must support atomic replacement.

Full snapshots and synchronous flushes keep recovery simple at the cost of pausing both miners during a write. Mining attempts and changed belt selections commit before acknowledgment. A periodic checkpoint bounds movement loss, and closing a client checkpoints its final pose. An edit journal with periodic snapshots would reduce growing write costs while adding replay and compaction rules. Revisit if larger worlds make save pauses visible. Status remains proposed pending owner review.

## Shared placement proposal (2026-12-12)

A mined cell can now be rebuilt and mined again. Each [shared edit](../specs/08-shared-worlds.md#shared-placement) records the resulting material, with zero for air. This preserves the existing revision cursor across repeated edits. A compact map of final cells would need a separate way to update clients that already saw earlier revisions. Revisit compaction if joining or saving slows down.

The host checks the requested face against its own ray and protects both bodies, including an offline miner's frozen position. This reserves space while a player is away so they can safely rejoin. The same commit records the edit, belt debit and intent. Earlier mining-only saves load as removals and upgrade on write. Older builds cannot reopen upgraded saves. The host disconnects legacy graphical clients that would misread a placement as a removal.

## Shared crafting proposal (2026-12-12)

The [shared crafting grid](../specs/08-shared-worlds.md#shared-crafting) is a local preview. Only taking a result submits a pattern. Sending four or nine material bytes lets the host match a recipe without trusting client costs or depending on catalog order. Using the bench requires a matching ray hit on the host at commit time. A miner can lose access while choosing a pattern, so the client waits for acknowledgment before announcing success.

There is no shared bench inventory or reservation. Two miners can use the same bench without locking it because each spends from a personal pack. Revisit the transaction rules before adding shared storage or recipes that draw from multiple owners.

## Shared storage proposal (2026-12-12)

The two host simulations share one inventory map keyed by box cell. Each [shared storage](../specs/08-shared-worlds.md#shared-storage) request carries a source slot or material, its observed quantity and a whole or half choice. The host checks the player's view, terrain edits since that view and the source quantity before moving items under the simulation lock. Both players can browse the box. If the other miner changes a stack first, the request leaves it untouched and the next snapshot refreshes the counts. An exclusive lock would block the second miner and require cleanup when the first disconnects.

Only the open box travels in a client snapshot. Shared format 0x434D3503 saves every box with the terrain, both packs and intent counters. Older mining and placement saves load and upgrade at the next checkpoint. Older builds cannot read that checkpoint. The loader rejects a missing inventory, an extra inventory without a box, duplicate locations and negative counts.

A shared box must be empty to break. Solo boxes spill items, but shared sessions have no persistent piles or pickup action. Revisit this restriction when both are available. Revisit full snapshot writes if large stockpiles cause visible pauses.

## Multiplayer exploration proposal (2026-12-12)

The host supplies the seed and generator during admission, before the client builds terrain or applies edits. Generator 3 uses 64 by 64 columns of 16 blocks, a second flint seam and the ridge height function. Generator 2 keeps the original borders and single seam so earlier worlds retain their terrain. A conflicting seed fails before the host writes the world. Graphical clients must negotiate exploration to enter generator 3. The local console protocol still supports the original seam demo.

Each client generates its own nearby meshes while receiving all committed edits, including distant changes. Sending generated chunks would allow different generator implementations at the cost of more traffic. The current choice requires matching builds and retains the cost of replaying a long edit history. Revisit if join times grow or players need remote hosting.

The [expedition](../specs/08-shared-worlds.md#multiplayer-exploration) uses one grazer clock while either seat is present. Only active players move and take damage. Pick ownership belongs to the seat. Format 0x434D3504 stores it beside the pack so a restart cannot spend flint without granting the tool. Older shared files start without picks and upgrade at the next checkpoint. Previous builds cannot read the new format.

## Expedition time

Proposed on 2026-12-12. The host advances one world clock whenever at least one player is present. Store its tick once in shared format 0x434D3506 with the terrain and both packs. Clients requesting the clock capability receive that tick in each snapshot. Each frame costs four extra bytes. Local wall clocks would allow drift across machines and advance an empty world. Per-player clocks could disagree on reconnect. Older sessions start in the morning. Older builds cannot load the upgraded save.

The [day and night checks](../specs/02-exploration.md#day-and-night) cover late arrival, idling and recovery. Revisit the idle rule before adding offline production, weather or scheduled encounters.
