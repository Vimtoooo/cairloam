# Stage D quality of life

The [roadmap](../roadmap.md#stage-d-quality-of-life) defines the acceptance IDs. The owner confirmed all ten features and storage dimensions on 2026-12-15. See the [inventory decision](../adr/0009-inventory-storage.md).

## F16 Larger inventory

- **F16-AC1.** Resize an open pack and visit both stations and a chest. Keep three nine-wide rows above the same belt. Check counts, selection and hit targets.
- **F16-AC2.** Open older ordered saves with 18 stacks. The next 18 slots must be empty. Compare order, belt and condition after saving and joining B first. Reject incompatible inventory handshakes.
- **F16-AC3.** Fill slot 36 and attempt an unaffordable output or harvest. Preserve inputs, wear and terrain. Load aggregate stock larger than capacity and recover exactly the excess at the player's feet.

Run the replay and shared scripts under prototypes/libgdx after packaging. FieldBagCheck covers capacity and overflow. StrataCheck removes the new slots before deriving old formats. Shared fixtures keep their original byte width.

F16 replay and packaged shared suites passed, including restart, interrupted publication and legacy pack expansion. Inspected captures at 768 by 576 and 1280 by 720.

## F17 Held stacks

- **F17-AC1.** Lift seven, split four, place one and merge. Only a release over a different real slot completes a drag.
- **F17-AC2.** Use real stacks in hand and station cells. See the [updated checks](#inventory-follow-up).
- **F17-AC3.** Interrupt a move. Return remaining items once, preserving any excess in the seat checkpoint (solo 15, shared 0x434D350C).

Replay and shared checks passed, including direct odd-split and repeated cancellation assertions. Rendered drag and click release passed. OS focus changes need manual verification.

## F18 Ordered chest pages

- **F18-AC1.** Open a chest and rearrange slots across both grids. Page changes retain the pointer. Save and reload the exact order.
- **F18-AC2.** Convert 865 soil and seven amber using compressed slot runs. Round-trip a split and swap. Reject inconsistent totals. Loose piles retain their old encoding.
- **F18-AC3.** Race for one stack and retry against a replacement. Require the original identity, observed slot, reach and fresh seat intent. Solo 16 and shared 0x434D350D persist order.

Replay and shared suites passed on disposable worlds. The staged publication check accounts for the new chest trailer.

## F10 Recipe browser

- **F10-AC1.** Use the wheel or arrows to inspect the sorted recipe grid. Distinguish tool maintenance with a plus and preserve alternate recipes by identity.
- **F10-AC2.** Select a window or glass at the hand grid. Show costs and the station requirement with an empty pattern. PixelCheck asserts that browsing spends nothing.
- **F10-AC3.** At the right station take a valid preview once. TrailMarkerDesktopCheck selects by recipe identity. The desktop package compiled.

## F11 Instant item names

- **F11-AC1.** Resolve the hovered icon during the current draw and clear on empty space or close. Show amounts, missing ingredients and equipped tool condition.
- **F11-AC2.** Tab through visible targets. Place the label above the target or below near the top. PixelCheck asserts the first focused stack label.

## F12 Recipe discovery

- **F12-AC1.** Filter by ingredient, recipe or group. Select an ingredient to see its sources (+) and uses (-). Follow glass to sand. Back restores the prior pattern, scroll and filters.
- **F12-AC2.** Clear a failed query with x. While typing, suppress movement and inventory shortcuts. Rebuild ready recipes from live bag contents. PixelCheck covers history and no-match behavior.

## F19 Quick transfers

- **F19-AC1.** Shift-click to fill matching stacks before empty slots. A numbered shortcut swaps with the corresponding belt slot. Suppress both during search.
- **F19-AC2.** Use Tab, Enter, Space and Esc to transfer seven, keep four and store three. FieldBagCheck passed matching-first and reverse transfers. Human learnability remains open.

## F13 World details and rename

- **F13-AC1.** Use Manage on a local world and change only its display name. Reopen Continue and verify its folder and progress with a second same-name world present.
- **F13-AC2.** Reject blank input, active locks, changed metadata and unmanaged folders. Keep the original metadata on write errors. HomeDesktopCheck exercises duplicate names and Continue.

## F14 Recoverable deletion

- **F14-AC1.** Confirm name, mode and seed with Cancel focused. Move an inactive managed directory to the corresponding trash group. Reopen Recently deleted and restore without replacing an existing path. Continue clears only for the affected world.
- **F14-AC2.** Simulate a failed move, a lock, a wrong mode and a collision. Verify unchanged save bytes in solo and hosted tests. Refuse links and unexpected folders. An interrupted atomic rename leaves the directory on one side. If interrupted before rename, reopen by name to recreate Continue.

Windows initially denied moving a directory with an open lock inside. A separate management lock now coordinates session opening and folder changes. No permanent deletion is offered.

## F15 Volume controls

- **F15-AC1.** Open Audio from the title or either pause menu. Drag master, effects and ambience in one-point increments. Left and right adjust by ten. Mute and unmute restore the prior nonzero level during the visit.
- **F15-AC2.** Check live gains, muted channels, reset, write failure and reopening with the existing preference keys. HomeDesktopCheck exercises the sliders with audio disabled and HomeSharedCheck compares independent player settings. A human mix assessment remains open.

## Integrated verification

From the repository root, use a JDK 21 or newer and the desktop build dependencies. All checks use disposable worlds. The last draft includes the cross-feature regression fixtures and this handoff.

```powershell
mvn -o -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/check_replay.py --rendered
python prototypes/libgdx/check_shared.py --rendered
python prototypes/libgdx/check_home.py
python prototypes/libgdx/check_playtest.py
python scripts/check_docs.py
```

- Replay passed the format 13 full-pack upgrade, interrupted held-stack publication, 865-soil chest conversion, drag release, Esc cancellation and manual crafting. Headless and desktop checkpoints agreed.
- Shared checks rejected an obsolete peer. A lifted seven, placed three and disconnected. The next connection received four. Retrying and restarting B first preserved the split. Both windows also crafted, placed, emptied and recovered a box.
- The home suite passed direct launches, search history, marker recipes, duplicate names, interrupted moves, locked worlds, restore collisions and both seat orders. Restored solo and hosted saves matched byte for byte. Failed settings writes retained the active values.
- Playtest preparation and local Markdown links passed. This was a single-agent self-check. The graphics backend warned about the JDK 25 JNI version during rendered runs. Verify focus loss, first-time discoverability, continuous resizing, and the subjective audio mix with players. No live saves were used.

## Inventory follow-up

- **F16-AC4.** Open the pack, a box or a station. Keep the scheduler, gravity, encounter and hunger ticks running with neutral movement input. Search and clicks must not steer the player. The explicit pause menu still stops solo play. PackDesktopCheck reproduced the original frozen grazer while W was held.
- **F11-AC3.** Hover a two-soil stack in the pack or box. The tooltip reads Soil. Quantities stay on the slots. Recipe shortages and equipment condition retain their own details.

On 2026-12-16 the owner replaced the original drawing interaction. The desktop regression first reproduced a left-click leaving four soil on the pointer and copying only the material into a cell.

- **F17-AC2a.** Lift four soil, place the stack in a hand cell, right-click to lift two, and distribute one to each remaining cell. Check the exact pointer and cell counts. Repeat using two amber side by side on the bottom row of another player's workbench.
- **F17-AC2b.** A valid pattern displays the result in a separate slot on the right. Click to take it and place it in a chosen destination. A second stack layer remains in the grid. An incompatible or full pointer preserves the inputs. Equipment and maintenance results apply directly because tools are equipped separately. Dim browser guides cannot be lifted as items.
- **F17-AC2c.** Close the pack with unused ingredients, or disconnect with two soil on the pointer and two in the grid. Recover four once. Preserve excess cells in the checkpoint when the pack is full. A rejected craft never awards the other player anything.

**Verification on 2026-12-16.** The packaged desktop build and the rendered replay, rendered shared and home commands above passed. PackDesktopCheck verified live ticks in the pack and box, no W movement, a two-soil tooltip reading Soil, manual crafting and pickup. SharedDesktopCheck used both windows and the bottom row of the bench. The shared script also verified four recovered items after a mid-grid disconnect. FieldBagCheck covered repeated recipes, a full pointer and reopening with a held result and leftover ingredients. Local document links passed. This was a single-agent self-check. The feel of the spacing and controls still needs player feedback.
