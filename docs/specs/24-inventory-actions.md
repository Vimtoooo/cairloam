# Stage D inventory actions

Approved on 2026-12-16 following [live crafting](23-quality-of-life.md#inventory-follow-up). See the [storage proposal](../adr/0009-inventory-storage.md). Keep the simulation running and suppress shortcuts during text input.

- **F20-AC1.** Hover or focus a player position and press L, or enable Lock slots and click. The padlock stays on the position after a manual swap. Empty slots and belt slots work too. Reload and reconnect in reverse order. Another seat keeps its own locks. Old saves start unlocked.
- **F21-AC1.** Sort a mixed reserve twice. Consolidate to 32 in category and name order, fuller first, gaps last. Preserve locked positions, the belt and all counts. A held stack prevents sorting.
- **F22-AC1.** Double-left-click within 300 ms to fill the pointer from smallest matching stacks first in the same inventory. Include remote pages of that chest. Skip locked slots and crafting. A single click still lifts immediately.
- **F23-AC1.** With seven held, drag across three slots. Preview then release for 2 each with 1 left, or right-drag for 1 each with 4 left. Ignore repeats, full or incompatible slots and results. Escape cancels before commit.
- **F24-AC1.** Deposit matching unlocked reserve items into an open chest across all pages, partial stacks first. Preserve unrelated items, belt and locks. An empty chest takes nothing.
- **F25-AC1.** Star one of two alternate recipes and reopen another world on this device. Only the pinned variant leads the list. Combine favorites with other filters. Retain unsupported pins.
- **F26-AC1.** Use U on sand, inspect glass, follow its uses to a window and go back twice. Restore search and selection without consuming staged materials. Include supported recipes even at another station.

## Controls and compatibility

Use L on a hovered or focused position. Click Lock slots to toggle multi-slot editing. Sort affects only the reserve. Collect from either the pack including its belt or the entire open chest. Explicit placements can fill a locked position. Pick up a stack before starting a distribution. The host checks the expected pointer, destination tokens and chest identity before applying the gesture.

The gold star pins one recipe. Use U on an item or right-click a supply to list consumers. Select a recipe and click Uses to follow the output. Back restores each previous view. This preview temporarily hides staged ingredients and disables transfers. The existing ingredient click still lists sources and uses. Recipe pins use the desktop settings file and identify patterns by their numeric input rows, station class and output. Changing that identity requires migrating any affected pins.

## Verification on 2026-12-16

Run at the repository root with JDK 21 or later directly on PATH. On Windows pass the JDK directory with `--jdk` to both replay scripts if the Java launcher leaves a host running after termination.

```text
mvn -o -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/check_replay.py --rendered
python prototypes/libgdx/check_shared.py --rendered
python prototypes/libgdx/check_home.py
python prototypes/libgdx/check_playtest.py
python scripts/check_docs.py
```

- FieldBagCheck exercised 100 seeded sorts, fixed positions, collection across sparse pages, adjacent partial stacks, integer saturation and upgrades. StageBCheck serialized a mixed bag and chest gesture, rejected a stale target and verified retry and crafting placement.
- PackDesktopCheck verified button input, click timing, left and right previews, Escape cancellation, chest uses and deposit, sorting around a lock and reading a pinned variant from disposable preferences. PixelCheck followed sand to glass to window, excluded the source and preserved staged soil and search history.
- The shared fixture repeated a lock intent and restarted with seat B first. Desktop checks covered manual crafting and shared box transfers. The home suite also exercised guest cooking. A same-frame press and release now uses the supplied click coordinates so a later cursor position cannot redirect it.
- Single-agent review with disposable worlds. The JDK 25 desktop backend emitted a JNI warning. Check the 300 ms window, drag feel and discoverability with players. The rendered two-client scenarios do not exercise every new gesture under network delay.
