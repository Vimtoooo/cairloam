# F79 shallow-water skiff

Following the [river expedition proposal](../roadmap.md#river-expeditions-proposal), start with one seat. Keep passenger travel, fishing and freight for later review.

- **F79-AC1.** Craft a five-plank U at a bench. Aim at open water and use to launch. A shallow edge, a neighboring hull, a low roof or a bank intersecting the hull must leave the item in hand. Use the hull to board. Release movement to drift, paddle against the flow, and crouch to land on a clear adjacent bank.
- **F79-AC2.** Block the landing and crouch. Stay aboard with feedback. Clear the obstruction and retry. Crouch and use an empty hull to recover one skiff. A full pack or a repeated request cannot remove or duplicate the hull.
- **F79-AC3.** Reopen while afloat, then recover and reopen again. Keep one skiff across both actions. Have two shared players target one empty hull. Only one can steer. Reconnect and retain the same seat.

## Rules and scope

Use five planks in a U at a bench, with three across the bottom and one above each end. Choose the skiff on the belt. Stand to launch. Aim at the hull and use to board. Movement follows camera heading. Releasing movement lets the current carry the occupied boat. Empty boats stay moored. A grounded boat releases its rider and remains collectible. Crouch and use to recover, then stand again to relaunch.

The [proposed hull record](../adr/0018-skiffs.md) uses one persistent pilot per boat. Generators 10 and later support hulls through meadow saves. Older files without the extension remain readable. Both peers use protocol 32. Leave generator 23 and the [water rules](35-water.md) unchanged.

## Route survey and verification

[SkiffCheck](../../tests/SkiffCheck.java) samples the first river from spring to lake in two disposable generator 23 worlds. Each row counts clear hull centers, changes in the river's Z direction, drops and sections where a center or near-bank sample has an exit. A sample is a local clearance check. It does not certify an uninterrupted journey. The separate lake near X 15 and Z -32 had launch clearance in both worlds.

| Seed | Drift test X, Y, Z | Clear centers | Turns | Drops | Exit samples | Example dry landing X, Y, Z |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| 41027 | -414, 30, -175 | 195 | 33 | 24 | 42 | -412.5, 32, -177.5 |
| 7 | -200, 15, -219 | 210 | 28 | 9 | 143 | -199.5, 17, -221.5 |

From `prototypes/libgdx`, run `mvn -o -q -ntp package`, `python check_shared.py --rendered`, `python check_replay.py --rendered`, `python check_home.py` and `python check_playtest.py`. The package, shared, rendered replay, home and playtest checks passed. The standalone replay compilation now includes both Skiff and its Bucket targeting dependency. The final grounding change passed a new package build, SkiffCheck, WaterCheck and the desktop launch and boarding scenario.

- F79-AC1 passed downstream drift and upstream input on both rivers. A roof and a bank both blocked launch without spending the item. Four blocks took 39 simulation ticks by boat, 49 on foot and 86 swimming. The walking comparison used dry level ground. The return stopped at the pier. [Desktop input](../../tests/PackDesktopCheck.java) launched and boarded using the default Use binding and captured the hull.
- F79-AC2 kept the rider aboard at a walled landing and allowed exit after clearing it. A full pack rejected recovery. A repeated use while crouched left exactly one skiff in the pack.
- F79-AC3 preserved the rider after a solo reload. Two clients submitted claims based on the same empty boat. The second claim failed and the original pilot remained after the second player connected first on restart.

A new player's ability to find the controls unaided, steering comfort through sustained rapids and a full downstream playthrough remain unverified. Test these before committing to passengers.
