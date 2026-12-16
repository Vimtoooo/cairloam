# Stage D inventory actions

Approved on 2026-12-16 following [live crafting](23-quality-of-life.md#inventory-follow-up). See the [storage proposal](../adr/0009-inventory-storage.md). Keep the simulation running and suppress shortcuts during text input.

- **F20-AC1.** Hover or focus a player position and press L, or enable Lock slots and click. The padlock stays on the position after a manual swap. Empty slots and belt slots work too. Reload and reconnect in reverse order. Another seat keeps its own locks. Old saves start unlocked.
- **F21-AC1.** Sort a mixed reserve twice. Consolidate to 32 in category and name order, fuller first, gaps last. Preserve locked positions, the belt and all counts. A held stack prevents sorting.
- **F22-AC1.** Double-left-click within 300 ms to fill the pointer from smallest matching stacks first in the same inventory. Include remote pages of that chest. Skip locked slots and crafting. A single click still lifts immediately.
- **F23-AC1.** With seven held, drag across three slots. Preview then release for 2 each with 1 left, or right-drag for 1 each with 4 left. Ignore repeats, full or incompatible slots and results. Escape cancels before commit.
- **F24-AC1.** Deposit matching unlocked reserve items into an open chest across all pages, partial stacks first. Preserve unrelated items, belt and locks. An empty chest takes nothing.
- **F25-AC1.** Star one of two alternate recipes and reopen another world on this device. Only the pinned variant leads the list. Combine favorites with other filters. Retain unsupported pins.
- **F26-AC1.** Use U on sand, inspect glass, follow its uses to a window and go back twice. Restore search and selection without consuming staged materials. Include supported recipes even at another station.
