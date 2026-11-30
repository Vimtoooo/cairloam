# Current state

**Phase:** Exploration and survival. The owner opened Phase 2 on 2026-11-29 after merging the [M1 first trip](specs/01-first-trip.md).

- **Active milestone:** M2 is implemented on the Java/libGDX Windows client and ready for owner review. The [specification and GPU captures](specs/02-exploration.md) cover streaming, daylight, terrain, seeds, border collision and saved edits.
- **Verification:** Two packaged trips reached the shale ridge and returned on the dedicated RTX 3050. The M1 headless, rendered boundary-edit, restart and interrupted-save checks also passed. The [M1 stack decision](adr/0001-stack.md) and [baseline](benchmarks/m12-stack-review.md) remain available for comparison.
- **Next step:** Review the M2 PR and play the route with seed 41027. M3 is the next [roadmap milestone](roadmap.md), covering health, a creature, a tool upgrade and a resource that rewards exploration.
