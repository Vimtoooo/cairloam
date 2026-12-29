# Natural water outlets

Owner request on 2026-12-28. Retain [the water rules](35-water.md) and existing terrain. A natural pool must spill into an open lower cell just like poured water. Only connected river supply sustains an extended channel.

- **W-AC11.** On generator 24 seed 41027, approach (378, 6, -408) without editing the shore. Water must enter (378, 6, -407) and descend. Check a cascade on the exposed edge and a still enclosed lake. A sealed outlet cannot pass water.
- **W-AC12.** Place and remove a barrier at the lip, save, reload away from the site and return. Restore the cascade without a new bucket or a terrain rewrite. Check discovery from the second player's position alone. Preserve dam drainage, renewable sources and the eight-step limit.

## Implementation and checks

[Runoff](../../prototypes/libgdx/Runoff.java) previously seeded the simulation from edits, placed sources and dam changes. An untouched natural outlet could remain dry indefinitely. Scan 16-block regions around both players once, retain only open source edges and feed them through the existing downhill and lateral solver. Recover remote sources from saved flow parents. Recheck restored air even when it no longer has an edit record. A drop into a lower pool stops at its surface. The lip uses the cascade material and the landing uses foam.

[WaterCheck](../../tests/WaterCheck.java) failed on the untouched spill before the change. The regression and StageCCheck passed after it. Run the shared and rendered checks from the [baseline procedure](35-water.md#regression-checks). Existing saves and protocol 37 keep their format.
