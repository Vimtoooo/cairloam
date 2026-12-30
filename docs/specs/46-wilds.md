# Living Wilderness and playtest changes

On 2026-12-30 the owner requested [LW4 through LW10](../roadmap.md#living-wilderness) and [PT1 through PT7](45-playtest-issues.md) together with automated checks. Start a new generator 29 world on seed 7. Both desktops and the host need protocol 43. See the [proposed compatibility decision](../adr/0024-wilds.md) before saving over an older world.

## Field route and acceptance

- LW4-AC1. Near the [biome landmarks](44-living-wilderness.md#play-route), watch a bear forage and a wolf lift its muzzle at night among pines. Approach a deer to make it flee and follow a fox through short dashes in flowering meadows. Watch frogs hop in swamps and eagles circle mountains. Separate the players and return together. One host population serves both players. Pets stay separate.
- LW5-AC1. Search the sites below. Mine a supply box for a gold bar and two torches. A full bag must leave the box intact. Two players competing for the box should receive only one reward between them, including after reopening.
- LW6-AC1. Open the map above ground, inside a cave and below Y -30. Page Down cycles the three layers. Pin and rename the entrance and an underground stop. A shared pin retains its layer but the recipient's surrounding terrain stays hidden. Return with seat B first.
- LW7-AC1. Stay outside in the snowy mountains or in the desert from 10:00 to 17:00. The HUD warns before the first damage at 45 seconds. Cover protects from both. Wear a vest or stand within four blocks of a campfire for cold, or wear a cap for heat. The meter recedes in safety.
- LW8-AC1. Approach the pine shrine, dodge the Briar Elder's marked lane and counter during recovery. Reopen after a hit and finish the fight. Recover one Heartcoal and two starsteel bars. At a bench arrange Heartcoal, a bar and a stick vertically for a Cinder blade. With local threats off the shrine opens without a fight. Reloading must preserve a claimed chest.
- LW9-AC1. Each season lasts three simulation days. Save just before winter and compare with uninterrupted play. Watch the foliage change, pine rain turn to snow, crops slow and animals shorten their strides. Check that placed blocks stay intact.
- LW10-AC1. Cross into a meadow or swamp after 17:00 for fireflies. Compare desert dust and leaf fall beneath trees. Listen for changes in wind, rustling and calls. Muting ambience leaves warning effects available. Reduced motion and disabled particles suppress new drifting effects.

| Seed 7 site | Cache X, Y, Z |
|---|---|
| Watchtower | -483, 10, 182 |
| Cabin | -478, 9, -153 |
| Buried temple | -417, 18, -97 |
| Overgrown hamlet | -410, 9, -435 |
| Pine shrine | -427, 18, -293 |

## Playtest checks

The [original reports](45-playtest-issues.md) retain the owner's observations. The following implementation choices are open to playtesting.

- PT1-AC1. Hold jump through surfacing once. Release to sink slowly and rearm. Dive to descend faster. [MaterialAudioCheck](../../tests/MaterialAudioCheck.java) also checks a blocked and a clear bank.
- PT2-AC1. [WildernessCheck](../../tests/WildernessCheck.java) releases the two fluids separately along a five-cell channel with a turn and a drop. Water arrived after 30 ticks and lava after 60, including a lava reload after tick 19. Closing and reopening the channel interrupted and restored flow. [DeepCheck](../../tests/DeepCheck.java) checks cooling, contact, upper springs and legacy pressure.
- PT3-AC1. Traverse the ramp both ways. Compare four layouts with varying bends, terraces, extra chambers, side shelves and seal order. DeepCheck also generates regions in reverse order. [UnderCheck](../../tests/UnderCheck.java) exercises the supply, vault and guardian routes.
- PT4-AC1. Compare both ore rules on identical generator 29 path floor coordinates. Count one sample per step below ground, excluding the protected bottom. A gap sample is the tenth or later consecutive ore-free step. Reset at region boundaries. This isolates the ore change and excludes walls, ceilings and structure overlays.

| Seed | Floor samples | Previous ore | New ore | Previous gap samples | New gap samples |
|---|---:|---:|---:|---:|---:|
| 7 | 5,033 | 405 | 236 | 2,419 | 3,126 |
| 41027 | 4,958 | 363 | 205 | 2,367 | 3,138 |
| 8191 | 5,206 | 386 | 216 | 2,534 | 3,293 |

- PT5-AC1. Observe two goats for 899 ticks. Require independent pauses and multiple headings. Compare hares, pond swimmers and pasture movement separately from purposeful pursuits and fixed patrols.
- PT6-AC1. Walk a goat up and down a step and repeat beneath a low ceiling. Check intermediate body positions for collisions. Hares use a separate hop trajectory. A led yak uses the same gravity as free walkers. A separate three-block drop checks continuous positions, landing and a tall wall for goats, stonebacks, crabs and prowlers.
- PT7-AC1. Compare a damaging hit, shield block, miss and repeated strike during recovery. Check the hop peak, landing, direction and fading tint. [ControlsCheck](../../tests/ControlsCheck.java) covers disabled and enabled PvP and both views. Environmental hits do not trigger attacker recoil. [ExpeditionCheck](../../tests/ExpeditionCheck.java) waits for the hit hop to land before testing a deliberate jump over the beetle and a crouch beneath the moth. The original immediate jump attempted to jump while airborne.

## Verification procedure

From `prototypes/libgdx` with JDK 25, run `mvn -o package`, then `python check_replay.py --rendered` and `python check_shared.py --rendered` sequentially. The shared suite includes WildernessCheck. Run `python check_home.py` and `python check_playtest.py` in that directory and `python scripts/check_docs.py` at the repository root.

**2026-12-30.** The package, rendered replay, rendered shared suite, home checks, observer isolation checks and link validation passed. Repeating the expanded WildernessCheck against the packaged classes covered the ledge, wall and low roof. Both desktops restored a single hamlet reward after seat B connected first. The [gallery](../../tests/MobDesktopCheck.java) checked 32 distinct skins. Existing LWJGL JNI and deprecated Unsafe warnings remain.

These checks use disposable worlds, direct positioning and local sockets. They do not measure a blind walk from camp, every species on every obstacle, physical network latency, ambient sound quality or perceived balance.
