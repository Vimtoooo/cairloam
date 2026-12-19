# Trail and restoration

The owner approved four ordered drafts on 2026-12-19. See the [roadmap](../roadmap.md#stage-f-proposal) and [compatibility proposal](../adr/0013-trail-state.md). Run [TrailCheck](../../tests/TrailCheck.java) via python prototypes/libgdx/check_shared.py on disposable worlds. The full playable review remains open.

## F43 Homeward compass

**F43-AC1.** Craft a compass at a bench. Hold it with details off and choose Compass in Pause to follow a bed, pin or recovery cache. TrailCheck passed a simulated walk across a region boundary on a raised path, a long bearing distance, broken bed, private pin and emptied cache. Walk home across a region boundary with F3 off to assess readability.

## F44 Trail equipment

**F44-AC1.** Craft three rungs, attach beside a solid wall and right-click the lowest rung with another to extend. Jump climbs, crouch descends and idle holds. Remove bottom first. TrailCheck passed placement across x15 to x16, missing support, blocked anchor removal, a shared mid-climb reload, occupancy and exactly-once recovery. Try two live climbers at a cistern during review.

## F45 Active defense

**F45-AC1.** Craft an alder shield. Tap Guard (V by default) facing the rush within 18 ticks of contact. A successful block shoves the attacker away and spends one of eight uses. The bar refills over 72 ticks from activation. TrailCheck passed a warned Stoneback contact, cooldown reload, late, early and rear misses, hunger and lightning. Rules saves advance to 22 and shared 0x434D3513 for food-enabled worlds. Try the timing at different frame rates.

## F46 Landmark restoration

**F46-AC1.** Visit a ridge observatory and press Restore observatory (B by default) nearby with a glazed tile, cobalt bar and glass. A turning star appears above the ridge. Place the star spindle at camp. Pause > Bearings lists routes from restored ridges to your other visited sites. TrailCheck interrupted publication, rejoined B first twice and confirmed one debit, one decoration, a private marker and intact player and cache blocks.

## Verification on 2026-12-19

The offline desktop package and TrailCheck passed across the combined stack. Additional cases included top dismount, controlled descent, protection of a lower rung on an occupied ladder, a full pack rejecting repair without spending materials and a solo save retaining the placed spindle.

These checks passed on disposable fixtures during development.

- `python prototypes/libgdx/check_replay.py --rendered`
- `python prototypes/libgdx/check_shared.py --rendered`
- `python prototypes/libgdx/check_home.py` including pin selection and the visited-only Bearings page
- `python prototypes/libgdx/check_playtest.py` for the playtest harness
- `python scripts/check_docs.py`

The rendered runs reported existing LWJGL compatibility warnings. The full camp to cistern and ridge route still needs human review, including shield timing, ladder handling and compass readability. Record frame times, memory, save growth and network traffic with a populated camp during that review.
