# 0009 Ordered inventory and storage

Proposed 2026-12-15. The owner chose 27 reserve slots, nine belt slots, stacks of 32 and expandable 27-slot chest pages.

## Context and choice

[Stage D](../specs/23-quality-of-life.md) requires exact slot order and conservation through disconnects. Aggregate item counts cannot express split stacks. A client-only pointer can duplicate an item after a lost acknowledgement. Keep the host authoritative and persist per-seat held items with the inventory. Use sparse chest pages to avoid allocating millions of stacks from legacy totals.

## Compatibility and risks

Solo 14 and shared 0x434D350B add the wider pack. Solo 15 and shared 0x434D350C persist the pointer. Solo 16 and shared 0x434D350D add ordered chests. Desktop handshake 6 includes shortcut intent. The compact test protocol uses 2. Decode the historical width before normalizing generator layouts. Only publish upgrades with the existing atomic save operation. Older binaries cannot reopen upgraded worlds. Use matching clients and hosts. A stale container or seat must never authorize a move. Revisit if stack limits change, save costs become material or more than two seats share a world. See the linked specification for migration checks.
