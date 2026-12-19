# Stage F · Plan an expedition

On 2026-12-19 the owner approved three separate changes. The aids belong to each open player session and clear on leaving it. Existing journal achievements remain persistent. No save or generator changes. See the [proposed session and page lookup decision](../adr/0012-expedition-planning.md).

## F40 · One goal

- F40-AC1. Pause, open Field journal > Homestead and track Collect a furnace product. Follow View recipe to the furnace pattern. No items are staged or spent. Take the first furnace product and verify that the hint clears only for that player.
- F40-AC2. Track another incomplete goal to replace the first or use Stop tracking. Show only pins on personally surveyed ground. Opening a pin centers the map without creating, sharing or modifying pins. Do not look up unseen sites.

The offline package, [planning checks](../../tests/PlanningCheck.java) and [rendered home scenario](../../tests/HomeDesktopCheck.java) passed. The latter uses the pause menu to select, preview and dismiss. The focused test runs a furnace for 600 ticks, collects its output and stages the glass while checking independent journal credit. Reproduce with the [desktop suite](25-stage-e.md#verification-and-handoff). Human discovery remains open.

## F41 · Shopping list

- F41-AC1. With an empty pointer, right-click the Window recipe, then increase the target twice. With one real glass staged and an empty pack expect six planks and two glass missing. Two sand can supply the glass at a campfire or a furnace with one log or two planks. One carried sand reduces the sand deficit to one. Esc returns to the pack without spending anything.
- F41-AC2. Quantities of 1 through 999 describe additional output. Round up to complete batches. Five slabs require two batches, four stone and yield eight. Ignore previews and pointer stacks. Show cold furnace fuel separately so building planks are never implicitly reserved for fuel. Read the current pack and grid every frame.

The focused check and [rendered pack replay](../../tests/PackDesktopCheck.java) passed for the staged window scenario. The original slab test incorrectly expected eight stone. The catalog specifies two per batch. Equipment actions with no material output keep their existing controls.

## F42 · Find supplies at camp

- F42-AC1. Open a named cabinet with 864 soil and three clay. Close it and use Pause > Camp supplies. Search for clay or the label. Select the last-seen item and reopen the cabinet in person. Show page two with the matching stack highlighted. Have a teammate take all three. The cached quantity stays at three until reopening, then the result disappears. The first player receives nothing.
- F42-AC2. Verify unnamed and unopened cabinets are absent. Clear destination to hide the reminder. A replacement at the same position cannot inherit the prior page selection. A negative page request carrying a move must never withdraw anything.

Use matching protocol 11 desktops. The host interprets negative read-only page requests on a reachable cabinet. Search itself operates on private copies. The [two-client fixture](../../tests/HomeDesktopCheck.java) opens the same cabinet from both seats. [PlanningCheck](../../tests/PlanningCheck.java) verifies stale snapshots and replacement identity.

## Verification on 2026-12-19

Using JDK 25 first on PATH, the offline package, rendered replay, rendered shared and home suites, playtest harness and Markdown checks passed on the combined changes. The focused planning and home checks also passed after adding negative-page transfer rejection and surveyed-pin visibility assertions. The rendered list showed three windows, six missing planks, one staged glass and two missing glass. The shared guest selected clay from the pause menu, opened page two and saw the result disappear on reopening after the other seat took the stack.

Self-check only. LWJGL printed JNI and deprecated API warnings without a test failure. Human discovery, long sessions with many visited cabinets and highly fragmented storage remain unmeasured. No live saves or installed builds were used.
