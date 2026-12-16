# Play the Java/libGDX first trip

On Windows, double-click [play.cmd](play.cmd), or run this command in PowerShell from the Cairloam repository root.

```powershell
.\prototypes\libgdx\play.cmd
```

The launcher builds and opens a 1280 Ã— 720 window. It requires Maven on PATH and a JDK 21 or newer. Set `JAVA_HOME` to your JDK if needed. The first build needs internet access for Maven Central.

Leave the seed blank to generate a random seed when you create a named world. Press **Esc** during play to see its seed. Reopening a world keeps that number. For a repeatable landscape, enter the same signed integer when creating fresh solo or multiplayer worlds. Try 41027 and 41028 for contrasting grasslands and rocky peaks. Start a new world to use the new generator. Older saves keep their terrain and edits.

Choose Singleplayer and create or continue a world. You spawn facing east. Walk forward to the two amber tiles beside the level strip near x = 0. Aim at each tile and hold left mouse to mine it. Press C to turn the two ore into one block. Aim at the floor of either mined hole and right-click to place the block.

To mine stone, follow **Pale flint** on the top line. Turn until the compass beside your coordinates matches the direction on that line, then walk forward. Look down for the cream-colored surface block at X 14 or 16, Z 1. Hold left mouse on it and press **U** to make a pick from one flint. The pick equips automatically. In the meadow, dig through three layers of soil to reach stone.

| Action | Control |
|---|---|
| Walk, look, jump | WASD, mouse, Space |
| Sprint forward, crouch | Left Ctrl + forward, Left Shift |
| Open or close inventory | E, or Esc to close. Use 1-9 outside the pack to equip a belt slot. The world keeps running. Close the pack and press Esc to pause solo play. |
| Cycle material, pick matching owned block | Mouse wheel, middle click |
| Select building material | 1–9 select the corresponding belt slot. Hover a slot and press 1-9 to swap with that belt slot. |
| Mine, craft, place | Left click, C, right click |
| Drop one, drop stack, collect at feet | Q, Left Ctrl + Q, F |
| Open box, transfer all or half | Right-click box, then left- or right-click the source stack. Crouch to place against a box. |
| Open workbench, switch tools | Right-click the placed bench, T to switch between the flint pick and shale chisel |
| Save, release mouse | F5, Esc |
| Capture the mouse again | Click the window |

Closing the window saves the world under `%LOCALAPPDATA%\Cairloam`. With no arguments the launcher opens the [home screen](../../docs/specs/10-home-screen.md). The solo picker includes existing first-trip and ridge saves. Launch with `--seed INTEGER` to open a specific exploration world. Repeat that command to resume it. Follow the meadow east to x = 102 and jump up the ledges to the shale ridge.

To verify exploration on Windows, package with the Maven command below and run `python prototypes/libgdx/benchmark_frames.py build/ridge-capture --ridge --memory --adapter "RTX 3050"` from the repository root. Choose a fresh output directory each time. The runner verifies two round trips and records raw frame intervals and peak working set for each process. See the [M2 criteria and results](../../docs/specs/02-exploration.md).

## Pack and workbench

The belt holds nine stacks and the reserve holds 27. Each stack holds up to 32 items. Mining fills matching stacks before empty slots. A full pack can block a harvest. Walk onto a loose pile or press F to collect what fits.

Press E for the 2×2 hand pattern. Place a workbench and right-click its face for the 3×3 bench pattern. Left-click to lift or place a stack in a crafting cell. Right-click to place one or lift half. To make a bench, lift four soil and right-click once in each hand cell. You can also search by name or ingredient and select a recipe icon to preview its pattern. Click the separate result slot to spend one unit from each occupied cell and carry the output. Click a pack slot to store it. Equipment changes apply directly. Close the panel to return unused materials. The [recipe table](../../docs/specs/09-field-pack.md) gives the layouts and gathering routes.

## Verify the trip

For the M3 survival playtest, launch with `--seed` and a previously unused integer. Ask a new player to bring home ridgeglass and let them follow the HUD. To check the mechanics separately, run the headless suite below and the packaged ridge runner above. Old M2 worlds acquire survival state when next saved. Both generators retain their terrain. Format 6 saves the ordered pack and active belt slot. Formats 1 through 5 migrate on load, with excess stock placed in a recoverable pile. See the [workbench trip](../../docs/specs/07-craft-and-harvest.md). See the [M3 acceptance criteria](../../docs/specs/03-ridge-survival.md).

From the repository root, run `python prototypes/libgdx/check_replay.py` with a JDK 21 or newer on PATH. Use `--jdk "path/to/jdk"` to select a JDK. The first run downloads libGDX core 1.13.1 from Maven Central into the ignored build directory and checks its pinned SHA-256. Each run compiles the simulation sources and creates temporary saves.

The simulation reads the [shared fixture](../../tests/fixtures/m1-trip.json), walks its level strip at a fixed 60 updates per simulated second, and applies mining, crafting and placement intents directly to the world. The replay records observed coordinates and inventory. A second JVM opens the save, checks both edited cells and the player position, and records the final inventory for the [shared checker](../../scripts/check_trip.py).

A separate JVM commits a baseline, mines one resource, flushes the replacement file and halts before the atomic move. The recovery JVM must see the original resource and empty inventory. This exercises process interruption on the local filesystem.

Add `--rendered` to run the Windows launcher twice with a disposable save. The client streams a radius of four chunk columns, builds exposed unit faces synchronously, and picks cells along the camera ray. The checker compares both replay reports after restart.

On Windows with JDK 25.0.5.1 and an RTX 3050 Laptop GPU (driver 621.01), both replays reached five stops and agreed on six coordinates, eight inventory checkpoints and the final position. Both restored the placed block and empty second cell. The ordinary launcher also created a save on window close.

## Measure frame intervals

From the repository root, package the current sources and choose a fresh output directory.

```powershell
mvn -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/benchmark_frames.py prototypes/libgdx/build/frame-capture
```

The runner starts a fresh JVM for each trip, measures successive render callback starts with a monotonic clock, and verifies each save in another JVM. It retains nanosecond samples in frame order and writes the renderer and driver to each run log. Check those across all runs before comparing results. The first trip warms filesystem and driver caches. JVM startup and the final save and restart are outside the interval series. The first interval includes initial chunk construction. Replay advances one fixed simulation step per route frame with VSync enabled. See the [RTX 3050 measurements](../../docs/benchmarks/libgdx-rtx3050.md).

On Windows, add `--memory` to the benchmark command to write the client process's peak working set in bytes to each run directory. The trip and reopen each have their own memory report.

Add `--profile` to collect route movement and collision timings and the time from each accepted mine or placement to a confirmed terrain pixel change. This run adds framebuffer readbacks. Use a separate capture directory for the ordinary frame-pacing benchmark. See the [comparison method](../../docs/benchmarks/first-trip-comparison.md#movement-ticks-and-visible-edits).

## Two-player shared meadow

Use Multiplayer to host a named shared meadow or join the local host. Enter a signed integer seed or leave it blank for a random world. Use the same build in both windows. To host a specific save file from the command line, use the [Windows host, leave, rejoin and restart commands](../../docs/specs/08-shared-worlds.md#m5--reconnect-and-recover). The two named seats share terrain and keep separate packs. For a disposable session, launch `play.cmd --host` and open `play.cmd --join-world` twice.

Press **E** in either window, choose **Field bench** (four soil) or **Amber masonry** (two amber), then click the result slot and place the item on your belt. Shift-click between reserve and belt. Close the pack and right-click a nearby face to place the bench. Either miner can right-click the bench to use a larger grid and unlock the storage box recipe. Crouch to place against it instead. The world keeps running while the pack is open. Ingredients and results stay with the player who crafts.

At the bench, choose **Storage box** and click the result slot to spend two soil and one masonry. Put the box on your belt. Place the box and right-click it. Both players can open it at once. Click to lift or place. Right-click to lift half rounded up or place one. Shift-click for quick transfer. Tab focuses a slot, Enter moves, Space splits and Esc returns a held stack. Only what fits moves into your pack. Empty the box before breaking it. Back up older shared saves before testing if you want to reopen them in an earlier build.

### Explore together

New worlds span 1,024 by 1,024 blocks. Your heading and position appear in the upper left. The compass directions to your partner and the current destination update as you move. Head east toward increasing X. Hold **Left Ctrl + W** to sprint and **Space** to jump uphill. One miner can build at camp while the other explores.

1. Mine pale flint at **X 14 or 16, Z 1**. Press **U** or make a flint pick in the field pack. Each pick belongs to its maker.
2. Look for blue ridgeglass at **X 102, Z 2**. Watch the grazer. The deposit is shared, so one miner can bring the glass home while the other prepares a bench.
3. Return to the meadow near **X 0, Z 0**. At the bench, craft a trail marker with one ridgeglass and one masonry. Use two amber or three shale to make masonry. Place the marker to identify camp.

To reproduce the expedition in Windows Command Prompt, start the host from the repository root in one terminal. Use a new save path for a fresh trip.

```bat
prototypes\libgdx\play.cmd --host 41027 "%TEMP%\cairloam-expedition.save" -3
```

In two more terminals run `prototypes\libgdx\play.cmd --join-world 41027 A` and `prototypes\libgdx\play.cmd --join-world 41027 B`. Leave with **Alt+F4** and repeat the same join command to return. Stop the host with **Ctrl+C**. Reopen with `prototypes\libgdx\play.cmd --host 41027 "%TEMP%\cairloam-expedition.save"` and join in either order. The saved seed is authoritative. Previous worlds keep their smaller borders and original flint source.
