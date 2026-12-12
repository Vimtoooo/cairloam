# 0004 · Derive light from terrain and time

Proposed on 2026-12-12. The owner approved [torchlight and sky exposure](../specs/02-exploration.md#torchlight). This rendering approach remains open for review.

## Decision

Each client rebuilds two light levels from its seeded terrain and committed edits. Direct vertical sky reaches every open cell below it until the first opaque block. Torches and trail markers pass light. Torches emit level eight. Each channel spreads through face neighbors, losing one level per step. The strongest path wins. An open shaft admits daylight at any depth. A bend or doorway attenuates it.

A face samples the adjacent open cell. A mesh reads an eight-cell horizontal border to cover that sample and seven steps of propagation. An edit invalidates every mesh in that reach, including pending builds. Each published mesh retains one byte per interior cell so moving models can sample local light. Eviction releases that data with the mesh.

The shader decodes both levels from opaque vertex alpha. Time changes only the sky contribution. Unlit faces retain 16 percent of their material color for orientation. Players see a steady warm light in a sealed room. The first-trip tutorial keeps its original renderer.

## Alternatives and consequences

The former full-screen tint had no information about roofs or walls. A distance-only glow would cross a sealed wall. Saving or transmitting a light grid would duplicate state and risk stale light after recovery. Deriving light locally assumes matching builds and costs extra terrain reads on edits and streaming.

The [rendered checks](../specs/02-exploration.md#torchlight) cover obstruction, eviction and a source across a column boundary. Revisit the border and update strategy if longer ranges, transparent materials or edit stalls become important. A future translucent mesh needs a separate light attribute.

## Shared edit scan

The [corner benchmark](../specs/02-exploration.md#corner-edit-measurements) on 2026-12-12 found that four neighboring meshes repeated the same terrain queries. For a single edit, compute the bounding rectangle of affected resident meshes and add the same eight-cell border once. Retain material IDs during the scan so face construction can reuse them. At a four-column corner this reduces four 32 by 32 footprints to one 48 by 48 footprint. Each mesh keeps its own interior light bytes. No temporary material grid survives publication.

A rectangular scan may include gaps during partial streaming. Independent rebuild comparisons cover both orientations. Revisit the one-byte material cache before introducing IDs above 255.
