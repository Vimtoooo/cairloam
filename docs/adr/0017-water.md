# 0017 · Water supply and surface height

Proposed implementation for the [approved water rules](../specs/35-water.md), 2026-12-28.

[Timed runoff](../specs/22-world-expansion.md) treated each river cell as a source. That would defeat dams. Making every flow finite would defeat renewable pools. Track placed sources, river connectivity and transient runoff separately. Derive immersion, mesh heights and motion from the same cells. Save transient changes independently of the terrain generator. The host owns transfers and clients receive water state with inventory.

Revisit if large floods exceed frame budgets, old saves change terrain or a rejoin diverges. Compare two clients at a dam and retain pre-upgrade fixtures.
