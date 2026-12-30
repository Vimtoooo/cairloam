# Gameplay playtest reports

On 2026-12-29 the owner reported five areas of concern and requested documentation only. All seven entries below are open. The symptoms come from playtesting. No cause has been confirmed and no fix has been attempted. Minecraft is a reference for swimming and hit response. The checks below are proposals for a future implementation pass.

## PT1 · Swimming and the surface jump

The owner wants finer control of vertical motion. Hold Space to ascend. At the top of a water source, a held Space should produce one jump out of the water. With neither Space nor Shift held, the player should slowly sink. Shift should still allow a deliberate dive.

**PT1-AC1.** In a deep, still pool, hold Space from the bottom through surfacing and landing. Count one jump. Keep holding to check for repeated bouncing, then release and press again. Start a second attempt already at the surface. A low ceiling must stop the rise without clipping. Check that neutral descent is slower than diving and that climbing onto a clear bank still works.

**Proposed interpretation.** Release and press again to rearm the jump. The [earlier swimming checks](16-waterways.md) describe floating and staying wet during a long hold. Revisit those expectations when this change is authorized.

## PT2 · Lava spread

The owner reports that lava does not spread through available space as water does. It should follow open paths, including drops and turns, at roughly half the speed of water.

**PT2-AC1.** Release water and lava separately into identical dry channels with a bend, a ledge and a sealed side branch. Compare simulation ticks to reach the same markers within their shared reach. Lava should take about twice as long. Neither fluid may cross the sealed wall. Open the branch, block it again and reopen it. Check rerouting, [cooling and contact damage](42-deep-caves.md) and recovery after saving mid-flow. Measure travel time separately from [water spread distance](35-water.md).

## PT3 · Cave and structure variety

The owner keeps seeing the same cave architecture and landscape. Vary tunnel routes, chamber shapes, elevations, branches and the placement and layouts of [underground structures](43-underground-expansion.md).

**PT3-AC1.** Compare multiple regions on seeds 7 and 41027 and fresh random seeds. Sketch the branches, vertical changes and sites. A repeated layout with only a new position, rotation or surface color fails. Check that entrances remain usable, required progression stays reachable and returning players retain their edits and collected loot.

**Proposed interpretation.** Vary newly generated regions and seeds. Keep an explicit seed and generator reproducible across traversal order, reload and both clients, consistent with [seeded worlds](36-variety.md). Preserve existing saves.

## PT4 · Ore abundance

The owner reports that ores appear throughout nearly every part of a cave. Make exposed deposits less frequent and leave longer stretches of ordinary rock.

**PT4-AC1.** Before tuning, record exposed ore faces per 100 visible rock faces, gaps between deposits and ore types by depth on matched routes. Compare several seeds after tuning. Check that exposure falls and clear stretches increase without blocking the [tool progression](42-deep-caves.md). No numerical reduction target has been chosen.

## PT5 · Predictable roaming

Passive mobs often repeat a path and finish in the same place. Review roaming for every mob type. During free movement, vary direction and travel time, pause, then choose a new direction.

**PT5-AC1.** Observe several individuals of each mobile type across repeated idle periods. Record headings, pauses, turns and endpoints. Look for repeated loops and synchronized reversals. Separate free roaming from purposeful returns to a home, patrol, owner or target. Check that both players see the same movements after splitting up and rejoining.

**Future analysis.** Compare the [full roster](40-living-mobs.md) across open ground, obstacles, water and flight. Determine whether repeated paths arise from destination selection, timing or failed movement before choosing a remedy.

## PT6 · Ground movement and collision

The owner sees walking mobs snap between block heights. Every ground-moving mob should visibly jump up a climbable block, fall smoothly under gravity and keep its body clear of solid terrain throughout the motion.

**PT6-AC1.** Follow each walking type up and down a one-block step, off a ledge and around a corner. Check intermediate positions, landing and foot contact from both clients. Repeat under a low ceiling and against a wall too high to climb. Reject instant height changes, hovering, passage through blocks and a smooth-looking pose that hides a teleport in simulation.

## PT7 · Visible hit response and knockback

When another entity deals damage, the victim should briefly turn red with a smooth fade, recoil lightly away from the attacker and hop up to 0.4 block. This covers players and mobs, including player-versus-player combat when enabled.

**PT7-AC1.** Check player-to-mob, mob-to-player, permitted player-to-player and supported mob-to-mob hits. Inspect both views and the local player's feedback. On flat ground measure the peak rise above the starting height. Verify one response per damaging hit, a return to normal color and a smooth landing. Repeat beside a wall and beneath a low roof. A miss, blocked damage or disabled PvP must not trigger the response. Distinguish attacker hits from environmental damage.
