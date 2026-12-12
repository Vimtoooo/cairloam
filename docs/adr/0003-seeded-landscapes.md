# 0003 · Reproducible seeded landscapes

Proposed on 2026-12-12. The owner requested matching new worlds for identical seeds and stronger natural differences across seeds.

## Decision

New solo and hosted worlds both select generator 4. Each column is a pure function of its absolute coordinates and the signed seed. Separately salted lattice samples control moisture, relief, crags, minerals, route elevation and hollow rock layers. The height blends toward a walkable meadow and ridge approach so the flint, amber and ridgeglass teaching route stays playable. Those landmarks intentionally recur. One bounded cache per world stores recent columns. Eviction only costs another calculation.

## Alternatives and consequences

A single random sequence would make outcomes depend on which chunks each client visited first. Saving all generated cells would increase file size and make fresh worlds harder to reproduce. The [landscape checks](../specs/02-exploration.md#seeded-landscapes) instead compare independent generation orders and rendered views.

Edits and inventories stay in each save. Reading the generator from the locked save header before reconstructing terrain protects old builds and underground edits from moving when new worlds change. Existing shared worlds use versions 2 or 3. Existing solo ridge worlds use version 2. The original first trip stays on version 1.

Revisit before changing any generator-4 sampling rule. A change that moves existing natural blocks needs a new generator version. Reassess resource balance after playtesting the extra wild deposits.
