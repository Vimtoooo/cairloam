# B3 · Gather and store

- **B3-AC1.** Q drops one selected unit at the player's feet. Ctrl+Q drops the stack. Loose materials settle on support and persist across restart. Stand on a pile and press F to collect it once.
- **B3-AC2.** Craft a storage box from one masonry in the pack, select slot 7 and place it. Right-click the box to open it. Click either inventory to transfer a stack in that direction, or right-click to transfer half, rounded up.
- **B3-AC3.** Store half a stack, close and reopen the game, then break the box. Recover the empty box and collect its spilled contents. Repeating the break or collection cannot duplicate items. Older saves open with their prior inventories and edits.

## Verification on 2026-11-30

Run `python prototypes/libgdx/check_replay.py --mesh-order` from the project root. The [storage check](../../tests/StorageCheck.java) opened a synthetic B2 save, split seven soil into four stored and three loose, reopened the save in a fresh world model, withdrew half, and recovered all seven soil and one empty box. Collection from a different cell and replayed actions left the counts intact.

The [desktop check](../../tests/PackDesktopCheck.java) passed on the RTX 3050 Laptop GPU. Scripted inputs crafted a box, placed it, opened the side-by-side inventories, deposited and withdrew soil, then dropped and collected it. The storage screen was visually inspected at 1280 × 720. The suite also passed the earlier movement, block, survival and interrupted-save checks. Physical mouse and keyboard feel remains a playtest item.
