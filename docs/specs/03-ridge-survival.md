# M3 · Bring ridgeglass home

The owner opened M3 on 2026-11-29. This iteration uses a flint pick, ridgeglass and one ridge grazer as original content for the Phase 2 survival loop.

- **M3.1-AC1.** In a seeded ridge world, follow the HUD to the pale flint at x = 14, z = 1. Mine it and press U to make a pick. Trying U early spends nothing. Repeating the craft grants one pick.
- **M3.1-AC2.** In a fresh expedition mine the first flint and drop it before making the pick. The guide points to the remaining seam. Walk east past it and check that the bearing turns west. Exhaust both seams, recover dropped flint with F and press U. The guide switches to ridgeglass. Never direct players to a missing seam, including in older single-seam worlds.
- **M3.2-AC1.** Reach the blue ridgeglass at x = 102, z = 2. Mining by hand leaves the deposit intact. With the pick, mining awards one ridgeglass and empties the cell. Save and return with the same equipment, health, inventory and edits. Prior M2 saves gain full health and can enter the loop.
- **M3.2-AC2.** In solo play, mine the deposit and drop the only ridgeglass. Show F at the pile and a bearing with X, Y and Z after walking away. Continue the saved world and recover the same pile. The guide returns to the meadow objective on pickup. A full pack calls for a free slot. Never point at an unrelated pile or the empty deposit.
- **M3.3-AC1.** A visible ridge grazer patrols near the deposit. Contact costs one of three health points and starts a 90-tick grace period. Move away to avoid further damage. On the third hit return to the meadow with full health and inventory intact.
- **M3.4-AC1.** Give a first-time player a fresh seed and ask them to bring home ridgeglass. Observe whether they discover the material, make the pick and obtain the mineral using the in-game cues. Record any intervention.

## Verification on 2026-11-29

`python prototypes/libgdx/check_replay.py --mesh-order` passed the survival model checks, M1 interrupted-save recovery and the packaged M1 boundary-edit and restart regressions. The [survival check](../../tests/SurvivalCheck.java) loaded a synthetic pre-M3 ridge save containing an earlier edit and ore, upgraded the player, exercised repeated actions, and reopened a damaged player during the grace period. Retreat prevented further damage. Repeated contact returned the player to solid ground in the meadow with the pick and ridgeglass.

The [packaged route runner](../../prototypes/libgdx/benchmark_frames.py) ran twice with `--ridge --memory --adapter "RTX 3050"` on Windows, JDK 25.0.5.1 and driver 621.01. Both trips collected flint with the camera ray, tried the deposit bare-handed, equipped the pick, mined the same cell and brought ridgeglass home. A framebuffer sample of the grazer's body checked the visible encounter. Reopening the save restored the pick, mineral, edited cell, health and patrol phase.

| Run | Frame intervals | p95 | Maximum | Intervals over 16.67 ms | Peak working set |
|---|---:|---:|---:|---:|---:|
| 1 | 753 | 7.078 ms | 50.433 ms | 1 | 279.7 MiB |
| 2 | 753 | 7.092 ms | 51.393 ms | 1 | 282.0 MiB |

The [raw frame intervals](../benchmarks/m3-survival-frames.csv) cover this route at 1280 × 720 with VSync. M3.4-AC1 awaits a human playtest. Launch with `prototypes\libgdx\play.cmd --seed INTEGER`, choosing an unused seed. Give the player only the goal “Bring ridgeglass home.” Record whether they needed a hint at the flint, the upgrade control or the deposit.

## Dropped ridgeglass

When the solo guide reaches the ridgeglass objective and the deposit is gone, it looks for loose ridgeglass in saved piles. It uses the shortest straight-line distance between block cells. A pile in the same column shows above or below until the player reaches its exact cell. Only then does the guide suggest F. A player with no free slot needs to make room first. With no matching pile, the guide suggests checking boxes or mining placed ridgeglass. It does not inspect boxes or find a walkable route. Hosted guidance is unchanged.

On 2026-12-13 the [marker expedition](../../tests/TrailMarkerDesktopCheck.java) failed with a missing pickup cue before the change. With JDK 25, `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package` and `python -u prototypes/libgdx/check_home.py` passed after the fix. The disposable solo expedition mined ridgeglass through the camera ray and used the drop and collect actions directly. It checked a jump above the pile, a full pack, a closer soil pile, Continue from four blocks away, recovery of one ridgeglass and marker crafting. This checks the objective text and game state. M3.4 still needs a new player.

## Flint guidance

On 2026-12-12, mining the first seam and dropping the flint reproduced a misleading instruction to mine placed flint. The player had placed none. Both expedition displays now use the [same guide](../../prototypes/libgdx/ExpeditionGuide.java). With no flint in the pack, the guide checks the generated seams against current edits and selects the closest remaining one horizontally. Ties favor the original seam. The direction beside the player coordinates shows facing. The objective shows the direction to the target. A player in the same block column sees “here”.

Carrying one flint brings up the U shortcut. After crafting, the solo objective tracks the bearing to ridgeglass. If the seams are exhausted, solo players see pickup and storage advice. Hosted players can check shared boxes or mine placed flint. The flint guide does not search other inventories, boxes or piles for a specific item.

On 2026-12-12 the following checks passed in sequence using disposable worlds.

- `python prototypes/libgdx/check_replay.py --mesh-order` ran the [solo route](../../tests/PackDesktopCheck.java). It used fixed player positions with mouse mining, Q, F and U. The remaining seam changed bearing after the player passed it. Collecting the second drop and crafting advanced the objective to ridgeglass.
- `python prototypes/libgdx/check_home.py` reopened a [generator 2 world](../../tests/HomeDesktopCheck.java). Dropping the only flint showed recovery advice with no second seam.
- `python prototypes/libgdx/check_shared.py --rendered` verified the [two-seat route](../../tests/SharedDesktopCheck.java). A received the pick shortcut and B saw X 16 after joining first on restart.

These checks inspect the objective text and game state. M3.4-AC1 still requires a human observer.

## First-time session

Recruit a player new to Cairloam. Read only the goal printed by the launcher. Observe the first cue followed, flint discovery, pick crafting, mining and the return to the meadow. Record the exact intervention and where it occurred if the player needs help.

Package the desktop client, then run `python prototypes/libgdx/playtest.py m3 prototypes/libgdx/build/m3-session-01` from the repository root. The [launcher](../../prototypes/libgdx/playtest.py) creates a fresh session directory with a disposable seeded world and an observer worksheet. Keep the worksheet out of the player's view. Use a new directory for each participant and record the build revision. Keep individual observations local and summarize outcomes anonymously.

On 2026-11-30 the launcher opened the interactive client, saved the disposable world on close and rejected reuse of the same directory with its save intact. Human observations are pending.

**M3.4-AC2.** The updated worksheet records the packaged JAR fingerprint, food at return, first meal and unintended deaths. The player still hears only “Bring ridgeglass home.” Ask about motion comfort and start guided listening and swimming checks only after recording the unaided outcome. On 2026-12-13, `python prototypes/libgdx/check_playtest.py` passed with a mocked launcher, including refusal to overwrite observer notes. This checks the session setup. M3.4-AC1 and FOOD-AC4 still need an actual participant.
