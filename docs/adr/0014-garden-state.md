# 0014 Garden state

Proposed 2026-12-21 for [Stage G gardens](../specs/30-stage-g-gardens.md). The owner approved the feature group and running-world growth. Storage details remain proposed.

Reuse the meadow clock and remaining half-ticks for squash. The host advances the clock once per active world tick, including unloaded areas. Persisting wall-clock timestamps would require offline-time policy and could produce unexpected growth after a long absence. Advancing only loaded plots would make distant expeditions less useful.

Append item IDs and use generator 15 for wild squash. Meadow format 4 identifies the new patch kinds, while worlds without those kinds continue to write format 3. Keep old generators unchanged. Desktop protocol 17 requires matching clients for the expanded catalog. Back up worlds before upgrading. Older builds cannot open generator 15 worlds.

Recovery caches with only legacy items keep the 53 counts understood by generator 14 readers. Extend the count through the last occupied new material. Writing the full in-memory array would prevent older builds from reopening existing worlds with an unclaimed cache.

Cache irrigation reachability and invalidate it on terrain edits and water changes. A missed invalidation could show an incorrect growth rate. Revisit the cache if water rules or soil connectivity change. The focused checks cover a dam and drainage across a section boundary.
