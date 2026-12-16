# Stage C world expansion

On 2026-12-14 the owner approved four cumulative draft PRs. Use generator 11 with matching clients. See the [state proposal](../adr/0008-world-expansion.md) and [executable checks](../../tests/StageCCheck.java).

## F5 water

- F5-AC1. Dig from a lake or river across a chunk edge. Water advances one cell every six ticks up to 16 horizontal cells. A drop consumes ticks without consuming horizontal range. A sealed bank stays dry.
- F5-AC2. Close a dam during flow and reopen the save. Both seats should see the same residual water drain and refill after removing the dam. Older worlds keep the [original flow](16-waterways.md).
- F5-AC3. Inspect a stream from above and underwater. Check translucent surfaces, ripples and spray at a landing. Swim, dive and climb ashore.

The offline desktop package and StageCCheck passed the solo waterfall, save, drain and refill scenario. Visual review remains open.

## F6 weather

The owner chose storm damage and fires restricted to natural vegetation on 2026-12-14.

- F6-AC1. Compare two seats at the same clock. Rain, nighttime storms and morning fog follow seed and time. A roof prevents sprint loss and strike damage. Exposed players near impact can lose one heart.
- F6-AC2. Save an active fire. Reopen and check spread up to two neighbors deep, bounded to 24 cells. Ordinary rain and adjacent water put fires out. Heavy storms can leave isolated embers until fuel burns. Replaced wood, crops and storage must survive.
- F6-AC3. Check delayed thunder with ambience muted, fog visibility and flash intensity at zero. Reduced motion disables moving rain and flashes. Settings never prevent damage.

StageCCheck passed exposure, shelter, active fire recovery, wild wood removal, replanted wood protection, rain and crop safety. The [rendered shared regression](../../prototypes/libgdx/check_shared.py) passed on F5 including rejoin and restart.
