# 0026 · Construction and environmental state

Proposed 2026-12-30 for the [Builder's Expansion](../specs/48-builders.md) and [Dynamic World](../specs/49-dynamic-world.md).

## Context and choice

Players need many shapes per material. Allocating an inventory item for each combination would exceed the existing compact material range. Keep the paid material in a per-cell construction record. Use the existing shaped stairs ID to route hit testing, collision and meshing through Pieces. The hammer is available to both seats. The host resolves the ray and validates occupancy and payment. A design stores geometry and labels, excluding contents, so a print cannot duplicate an inventory.

Keep generator 30. Earlier saves have nonnegative piece counts. A complemented count marks the extended construction and simulation records. Use protocol 45 between matching desktops and hosts. Older programs may reject rewritten saves. The shared edit stream carries the ordered removal and placement of moving terrain. The saved piece records carry styles, one shared design, falling cells, snow depth and in-progress tree falls.

## Trade-offs and revisit conditions

Cap a design at 64 pieces inside an eight-block cube, shared construction at 4096 pieces, snow at 2048 cells and simultaneous tree falls at 16. Furniture displays or stores one item. Light propagation remains scalar, while lamps show the selected hue. Footsteps reuse material families. The material menu includes gravel and loose rock as building forms. It adds no new natural ore distribution.

A large shared build can increase snapshot costs. Revisit incremental transfer before raising the limits. Revisit the single design if players need separate libraries, the piece carrier if downstream tools need standalone block IDs, and the lighting model if walls should reflect colored light.
