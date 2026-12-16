# 0009 Ordered inventory and storage

Proposed 2026-12-15. The owner chose 27 reserve slots, nine belt slots, stacks of 32 and expandable 27-slot chest pages.

## Context and choice

[Stage D](../specs/23-quality-of-life.md) requires exact slot order and conservation through disconnects. Aggregate item counts cannot express split stacks. A client-only pointer can duplicate an item after a lost acknowledgement. Keep the host authoritative and persist per-seat held items with the inventory. Use sparse chest pages to avoid allocating millions of stacks from legacy totals.

## Compatibility and risks

Solo 14 and shared 0x434D350B add the wider pack. Solo 15 and shared 0x434D350C persist the pointer. Solo 16 and shared 0x434D350D add ordered chests. Desktop handshake 6 includes shortcut intent. The compact test protocol uses 2. Decode the historical width before normalizing generator layouts. Only publish upgrades with the existing atomic save operation. Older binaries cannot reopen upgraded worlds. Use matching clients and hosts. A stale container or seat must never authorize a move. Revisit if stack limits change, save costs become material or more than two seats share a world. See the linked specification for migration checks.

## 2026-12-16 crafting amendment

The owner requested real stack placement in hand and bench cells. Keeping a client-only drawing would allow a disconnect to lose or duplicate items. Store nine bounded cell tokens per player. The host checks the current pattern, station, recipe and pointer before spending ingredients. On recovery, return the pointer and then each cell to the pack. Retain anything that does not fit. The result is derived from the current pattern, so it is never serialized as an extra item.

Solo 17 and shared 0x434D350E add these cells. Older worlds open with an empty grid. Desktop handshake 7 carries the current cells with the pointer. Previous desktop builds must be upgraded together.

## 2026-12-16 protected positions amendment

Proposed. The owner chose per-world, per-seat protection and device-wide recipe pins. Use a validated 36-bit mask in solo format 18 and shared 0x434D350F. Earlier saves default to zero. Position flags survive manual swaps. A device-only mask could silently apply to another seat. Desktop protocol 8 carries locks in each full pack snapshot. Keep the compact protocol separate. Older builds cannot open upgraded saves. Revisit the mask if pack capacity exceeds 64.
