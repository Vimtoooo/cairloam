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

## F7 construction

- F7-AC1. Mine sand from a riverbed and fire it at a campfire. At a workbench use glass and planks for windows, planks for doors, wood and planks for fences and stone for stairs and slabs.
- F7-AC2. Place a two-cell door across from a slab on the chunk boundary. Right click either door half with room to swing. Mine either half for one door. Aim at a ceiling for an upper slab. Place another on the same slab to combine and recover both when mined.
- F7-AC3. Face uphill to place stairs. Check half-step movement, window light and targeting through empty portions. Connected rails obstruct hares. Water passes fences and open doors. Slabs and stairs seal their cell.
- F7-AC4. Reopen from seat B first. Verify the door, canal and latest strike agree for both seats.

StageCCheck passed paired removal, saved hinge, slab recovery, rail connection, orientation and glass crafting. A loopback host and two clients passed the reverse join check.

## F8 navigation

On 2026-12-14 the owner selected private exploration and explicit waypoint sharing.

- F8-AC1. Explore with one seat. Open M and pan with arrows. Use plus or minus to zoom and Home to recenter. Only surveyed regions show terrain and landmarks. Check north, facing and position.
- F8-AC2. Center the cursor on known ground. Add, rename, recolor, track and delete a waypoint. A tracked pin shows direction and horizontal distance. Reopen and check the survey and pins.
- F8-AC3. Share one pin with B. The host copies the name, color and coordinates. The recipient keeps an independent copy. Other pins and terrain remain private. Rejoin with B first.

StageCCheck passed solo waypoint lifecycle, unknown terrain rejection, private pins, explicit sharing without terrain and reverse-order recovery.

## Verification on 2026-12-15

Use a fresh directory for each draft. Generator 11 changed between drafts. Use matching builds for host and guest. Generator 10 retains its original catalog and simulation.

After packaging with JDK 25 and `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package`, the following checks passed.

- `python prototypes/libgdx/check_shared.py --rendered` exercised two windows, recovery, storage and editing. The Stage C loopback test also compared a live door, water, the strike event and personal pins after restart.
- `python prototypes/libgdx/check_home.py` passed after updating the marker journey to cycle through the third construction page. Both standard and alternate recipes passed.
- `python prototypes/libgdx/check_replay.py --mesh-order` passed headless and desktop route agreement. `python prototypes/libgdx/check_playtest.py` verified the disposable observer workflow.
- The final [pixel check](../../tests/PixelCheck.java) captured the map after the label pass. [StageCCheck](../../tests/StageCCheck.java) also verified a dry seventeenth cell, automatic stair climbing and generator 10 recovery in a focused rerun.

The two audio-enabled RTX 3050 expedition runs recorded grove, rain and swim p95 times of 7.09, 7.08 and 7.06 ms, then 7.11, 7.11 and 7.07 ms. Peak working sets were 348.1 and 349.1 MiB, compared with 343.0 MiB at the [Stage B peak](21-survival.md). These short runs do not cover large channels, dense construction, network throughput or extended sessions. Human review of sound, storm balance, underwater clarity and controls remains open.
