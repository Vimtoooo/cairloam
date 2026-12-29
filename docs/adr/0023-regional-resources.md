# 0023 · Regional harvests

Proposed 2026-12-29 for [LW2](../specs/44-living-wilderness.md#lw2-ac1). Reserve generator 28 and protocol 42 for the larger material catalog. Older versions retain their original drops, storage bounds and recipe availability. Upgrading generator 27 in place could make an existing expedition unreadable by its original client.

Resolve natural logs by biome at harvest so ordinary wood collision, fire and axe behavior stay consistent. Use the existing block edit to retire a plant and its substrate atomically. A separate plant inventory on the map would need its own persistence and synchronization. This choice means gathering a flower disturbs the soil. Revisit for renewable plant cultivation or independently placeable wild logs.

Use the existing hand grid for both standard planks and decorative panels. The owner requested regional resources. The yields and color choices are implementation decisions.
