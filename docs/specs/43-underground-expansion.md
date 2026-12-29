# Underground Expansion

The owner approved seven features on 2026-12-29. The following implementation choices build on [deep caves](42-deep-caves.md) and [its generation boundary](../adr/0020-deep-caves.md). Test new worlds with seeds 7 and 41027. Load a generator 25 control for compatibility.

| Check | Action and observable result |
|---|---|
| U1 | Follow the first side tunnel. Find timber supports, usable rails and supplies. Salvage them once and return after a restart. |
| U2 | Enter the crystal chamber at midnight. Luminous formations light nearby stone. Collect a crystal with a pick and reinstall it. |
| U3 | Read the ruined seals. Breaking one out of sequence triggers a warning and trap. Solve the sequence to unlock the guarded treasure. |
| U4 | Follow the main ramp to the volcanic chamber. Find basalt and glowing fissures by the pool, with the route and both protected layers intact. |
| U5 | Craft a cap, vest and boots in iron, cobalt, ruby and starsteel. Verify increasing condition, equipping, wear, repair and reload. Reject downgrades without spending supplies. |
| U6 | Wake the guardian, dodge its warned attack and defeat it. Recover one rare core, craft its reward and return after rejoining. Respect disabled local threats. |
| U7 | Craft chalk, mark a floor and wall, walk through a mark and recover it. Both players see the same direction after a restart. Reject unsupported placement. |

## Play route

Create a fresh expedition with generator 26. Both desktop clients need protocol 40. Earlier worlds keep their terrain and recipes. See the [site and save decision](../adr/0021-underground-sites.md) for the persistence rules.

| Landmark (X, Y, Z) | Seed 7 | Seed 41027 |
|---|---|---|
| Entrance | −12, 12, 70 | −117, 12, 32 |
| Timber drift supplies | −55, −18, 60 | −72, −18, 43 |
| Frostlight Cavern | −58, −18, 45 | −75, −18, 58 |
| Hall of Three Seals | −89, −39, 51 | −44, −39, 64 |
| Cinder Basin | −108, −54, 64 | −21, −54, 38 |

Follow the ramp west on seed 7 or east on seed 41027. At the first crystal marker, take the side passage under the timber arches. Mine the striped crate for four torches, two coal and three sticks. Leave enough space for the whole cache. Crouch with an empty hand to salvage a rail or put a box on the track to make a cart. The frost crystals at the end of the drift emit light and can be mined and placed elsewhere. Watch for an occasional hot spring. Return to the main ramp.

At the second marker, count the bars on the seals. Mine them in ascending order. A mistake leaves the puzzle intact and fires a dart when local threats are on. On solving it, step sideways out of Kilnheart’s orange lane or shelter behind a pillar. The guardian fires after 70 ticks, accelerating to 42 ticks at 12 HP or below. Attack during the 110-tick recovery. The guardian has 30 HP. Returning after a retreat preserves the damage dealt.

Mine the gold-bound cache after victory for three gold bars, two rubies and one Heartcoal. With local threats off the puzzle alone unlocks it. At a bench arrange Heartcoal, a starsteel bar and a stick vertically to make a Cinder blade. It deals nine damage with a reach of three blocks. Follow the main ramp farther down to find the basalt columns and glowing emberstone of the Cinder Basin.

## Equipment and navigation

At a bench use three matching materials in a row for a cap. A vest needs two separated shoulder pieces above a full row of three. Boots need two rows with both outer slots filled and the middle empty. Use iron bars, cobalt bars, rubies or starsteel bars. Each recipe equips the new piece and replaces weaker armor in the same slot. Equal and lower grades are rejected before spending ingredients.

| Material | Hits absorbed per piece |
|---|---|
| Copper | 8 |
| Iron | 12 |
| Cobalt | 16 |
| Ruby | 20 |
| Starsteel | 24 |

The existing four-point guard rule stays in effect. Each intact worn piece contributes one point per hit. At four points the vest, cap or boots absorb the hit in that order. Mend a broken equipped piece with one copper bar.

Place shale above marsh clay to craft six chalk arrows by hand. A floor arrow follows your facing. Wall arrows point up when standing or down when crouching. Marks occupy a passable cell. Mine the mark before lifting the supporting block.

## Verification

Use disposable worlds and JDK 25. Run the desktop suites sequentially in `prototypes/libgdx`. The replay packages the desktop client.

- [UnderCheck](../../tests/UnderCheck.java) checks dry access to both branches on both seeds, full-pack rejection, rail recovery, light, crystal reuse, basalt and emberstone, seal order, dart damage, armor and all twelve mark orientations. The combat check aims through the normal attack path, rejects an early strike, sidesteps one blast and takes the next. It also exercises interrupted fights, victory, the peaceful route and forging.
- Two local clients restored the same solved seals, mark direction and wounded guardian while retaining separate armor. A second fixture sent competing mining actions at the cache. Both clients saw air afterward and their combined Heartcoal count remained one across a restart.
- `python check_home.py` covered the 73-tile atlas, both HUD layouts and two-window recovery. `python check_playtest.py` checked the disposable setup. `python check_replay.py --rendered` passed with 25 distinct skins. Across 160 edits, the median through pixel readback was 18.98 ms and the 95th percentile was 21.34 ms on this machine. `python check_shared.py --rendered` passed the cave checks, two-client fixtures and reverse-order restart. The desktop runtime emitted LWJGL warnings about JNI and deprecated Unsafe calls.
- Visual inspection used the seed 7 expedition camera at midnight. The timbered mine, spires, seal numerals, attack lane and pool were visible. Physical network latency, perceived combat difficulty and unassisted discovery still need human playtests.
