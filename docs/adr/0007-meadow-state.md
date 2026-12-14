# 0007 · Shared meadow resources

**Proposed on 2026-12-14.** The owner approved Stage B survival. This storage choice isolates the new resources in generator 10 expeditions. Existing worlds retain their terrain and rules. Retrofitting wild plants could conflict with earlier builds.

Keep a bounded meadow state keyed by soil cells. Advance its clock once per active world tick. The host owns the state for both seats and publishes it with snapshots. Save the versioned payload in the same atomic file as edits and inventories. Replaying an old request cannot grant another harvest. Reconstructing from wall time would advance paused games. Per-seat clocks would make growth depend on player count.

Use matching desktop builds. Old clients cannot read the new world generation. Review snapshot size and incremental updates if the 256-patch cap or two-seat limit changes. [Survival checks](../specs/21-survival.md) cover recovery.
