# Deep caves

Owner approval on 2026-12-29 follows the [roadmap](../roadmap.md#mob-lighting-and-deeper-caves). Use disposable worlds on seeds 41027 and 7.

- D1-AC1. Walk from a dry entrance down a winding ramp, through a narrow section and into a large chamber. Return uphill. Generate in reverse order and compare cells. Foundation is at −64. No cavity or lava can replace the two rock layers above it. Earlier saves keep their terrain.
- D2-AC1. Place a floor torch and one on each wall. Walk a player and a creature through them. Check support removal, save, shared rejoin, daylight under a ledge, a sealed chamber and torch spill across a mesh boundary beyond eight blocks.
- D3-AC1. Mine coal and copper with flint. Progress through iron, gold, cobalt, ruby and starsteel. Reject insufficient tools without a drop or wear. Smelt, craft, equip, fight and reload. Compare stone, dirt and grassy ore faces.
  Coal fuels six batches. Smelt iron, gold and starsteel. Copper picks unlock iron, iron picks unlock cobalt and gold, cobalt picks unlock ruby, and ruby picks unlock starsteel. Shape three bars or gems above two sticks for a pick. Gold surrounds a glass-covered torch in a lantern. Ore filters and carts accept the new minerals.
- D4-AC1. Start and respawn with six hearts. Reload injured without healing. Approach a large deep lava pool and an isolated spring above it, block and reopen a channel, test contact and cooling, then reconnect.
- D5-AC1. Meet a peaceful cave moth and a rock crab below ground. Verify a warning before damage, a retreat, defeat, a peaceful world and shared visibility. No cave spawns in daylight.

## Play route

Use a new world. On seed 7, head from camp to (−12, 12, 70). Follow the descending passage west. On seed 41027, start at (−117, 12, 32) and head east. Jump up each step on the return. Carry food and sticks. Place a torch against a wall to leave the floor open. Remove the torch before breaking its support.

| Material | Where to look | Minimum pick | Use |
|---|---|---|---|
| Coal | −1 to −18 | Flint | Six furnace batches |
| Copper | Y −4 or the meadow seam | Flint | Upgrade a flint pick at a bench |
| Iron | −7 to −30 | Copper | Bars for a pick and mace |
| Gold | −18 to −42 | Iron | Lantern frame |
| Cobalt | Y −11, −16 to −38 or the meadow seam | Iron | Smelt two bars and upgrade the copper pick |
| Ruby | −29 to −52 | Cobalt | Pick and blade |
| Starsteel | −49 to −61 | Ruby | Smelt bars for the fastest pick and strongest blade |

The existing seams at −4 and −11 take priority. Gold lanterns and torches cast light across a 12-block range. Rock crabs raise their claws before rushing. Sidestep, guard or retreat toward light. Cave moths keep flying when local threats are off.

The large pool on seed 7 is near (−108, −54, 64). On seed 41027 look near (−21, −54, 38). A deep spring spreads up to six steps sideways and falls into openings. Most higher springs stay one cell wide. A small fraction spread two steps. Block the spring to drain the pool. Pour water beside lava for a stone crossing. The [terrain decision](../adr/0020-deep-caves.md) covers editing and recovery.

**Item ideas.** The gold lantern gives miners a reusable light block and existing ore carts now carry the new materials. Chalk direction marks and decorative volcanic glass are ideas for later evaluation. Cooling currently forms ordinary stone.

## Verification

Use JDK 25 and run the following sequentially in `prototypes/libgdx` with disposable worlds. The rendered replay packages the desktop client.

- `python check_replay.py --rendered` matched desktop and headless checkpoints. The midnight pool center rendered as `ffc51bff`. The gallery checked 24 distinct skins and 26 poses per frame. The 160 surface edits had a median of 14.81 ms and p95 of 16.42 ms before pixel readback on the test laptop.
- `python check_shared.py --rendered` includes [DeepCheck](../../tests/DeepCheck.java). It compares region masks in reverse order, walks both routes down and back, samples protected layers and tests all five torch mounts, tool gates, gear, lava, enemy behavior and a two-client restart. Both clients recovered the wall mount, cooled stone and cave creatures. The first seat retained four hearts and a worn pick. An existing river fixture now also feeds a long cave. Its settlement check waits up to 1,800 ticks and still asserts the same isolated and connected outcomes.
- `python check_home.py` checked 65 tiles, six hearts and six hunger icons at three sizes, both screen layouts, world recovery and two-window hosting. `python check_playtest.py` checked the disposable playtest setup.

These are automated checks on one machine. Human assessment of cave difficulty, visibility and route finding, and latency across physical clients remain open.
