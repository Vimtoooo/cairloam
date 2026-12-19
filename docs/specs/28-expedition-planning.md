# Stage F · Plan an expedition

On 2026-12-19 the owner approved three separate changes. The aids belong to each open player session and clear on leaving it. Existing journal achievements remain persistent. No save, generator or protocol changes.

## F40 · One goal

- F40-AC1. Pause, open Field journal > Homestead and track Collect a furnace product. Follow View recipe to the furnace pattern. No items are staged or spent. Take the first furnace product and verify that the hint clears only for that player.
- F40-AC2. Track another incomplete goal to replace the first or use Stop tracking. Show only pins on personally surveyed ground. Opening a pin centers the map without creating, sharing or modifying pins. Do not look up unseen sites.

The offline package, [planning checks](../../tests/PlanningCheck.java) and [rendered home scenario](../../tests/HomeDesktopCheck.java) passed. The latter uses the pause menu to select, preview and dismiss. The focused test simulates journal credit and independent seats. Reproduce with the [desktop suite](25-stage-e.md#verification-and-handoff). Human discovery remains open.

## F41 · Shopping list

- F41-AC1. With an empty pointer, right-click the Window recipe, then increase the target twice. With one real glass staged and an empty pack expect six planks and two glass missing. Two sand can supply the glass at a campfire or a furnace with one log or two planks. One carried sand reduces the sand deficit to one. Esc returns to the pack without spending anything.
- F41-AC2. Quantities of 1 through 999 describe additional output. Round up to complete batches. Five slabs require two batches, four stone and yield eight. Ignore previews and pointer stacks. Show cold furnace fuel separately so building planks are never implicitly reserved for fuel. Read the current pack and grid every frame.

The focused check and [rendered pack replay](../../tests/PackDesktopCheck.java) passed for the staged window scenario. The original slab test incorrectly expected eight stone. The catalog specifies two per batch. Equipment actions with no material output keep their existing controls.
