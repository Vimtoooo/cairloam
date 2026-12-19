# Trail and restoration

The owner approved four ordered drafts on 2026-12-19. See the [roadmap](../roadmap.md#stage-f-proposal) and [compatibility proposal](../adr/0013-trail-state.md). Run [TrailCheck](../../tests/TrailCheck.java) via python prototypes/libgdx/check_shared.py on disposable worlds. The full playable review remains open.

## F43 Homeward compass

**F43-AC1.** Craft a compass at a bench. Hold it with details off and choose Compass in Pause to follow a bed, pin or recovery cache. TrailCheck passed a simulated walk across a region boundary on a raised path, a long bearing distance, broken bed, private pin and emptied cache. Walk home across a region boundary with F3 off to assess readability.

## F44 Trail equipment

**F44-AC1.** Craft three rungs, attach beside a solid wall and right-click the lowest rung with another to extend. Jump climbs, crouch descends and idle holds. Remove bottom first. TrailCheck passed placement across x15 to x16, missing support, blocked anchor removal, a shared mid-climb reload, occupancy and exactly-once recovery. Try two live climbers at a cistern during review.
