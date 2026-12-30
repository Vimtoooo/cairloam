# 0024 · Wilderness simulation and discovery

Proposed 2026-12-30 for [LW4 through LW10 and the playtest reports](../specs/46-wilds.md). The owner requested one combined delivery. Generator, timing and balance choices await review.

Use generator 29 for the new caves, veins, ruins and seasons. Regenerating an older route could strand a player, expose a looted chamber or invalidate a placed block. Use the existing edit log for each cache and a separate range of persistent guardian IDs. Reuse the expedition clock for seasonal progression and store pending lava arrivals with the world so a restart cannot accelerate a spill.

Use desktop protocol 43. The host sends one bounded set of regional animal sightings, as it does for river otters. Computing independent populations on each desktop could duplicate animals when players meet. Sightings reset after a host restart. Pets and wounded guardians keep their existing persistence paths. Revisit if individual wild animals become tameable or carry loot.

Keep depth discoveries and exposure per seat. Map copies include the layer but leave visited cells private. A negative survey byte count flags the extended layout. New builds can read the previous nonnegative count. Mid-motion saves also use previously unused actor flags for velocity, steps and directed hits. Earlier binaries may reject upgraded records even when terrain stays unchanged. Use matching builds and disposable saves for testing. Revisit the encoding before adding more layers or supporting mixed versions.
