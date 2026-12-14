# Cairloam

Cairloam is a voxel game in development with a Java/libGDX desktop client. Explore a seeded meadow, mine two amber ore blocks, craft and place a building block, then head east to a shale ridge. The world restores your edits, inventory and position when you return.

## Play on Windows

For the Java/libGDX prototype, install a JDK 21 or newer and put Maven on your PATH. The first build needs internet access to download dependencies. From the repository root, run this command in PowerShell.

```powershell
.\prototypes\libgdx\play.cmd
```

1. Choose **Singleplayer**, **Create world**, enter a name, then select **Create and play**. You spawn facing east. Walk forward with **W** until you see the two amber blocks beside the level strip near **x = 0**. Use **WASD** to move, the **mouse** to look and **Space** to jump.
2. Aim at each amber block and **hold the left mouse button** to mine it. With two ore in your inventory, press **C** to craft one block. Aim at the floor of either mined hole and **right-click** to place it.
3. Continue east to **x = 102** to reach the shale ridge. Press **Esc**, choose **Save and return to title**, then use **Singleplayer → Continue** to resume. **F5** also saves during play.

Use `.\prototypes\libgdx\play.cmd --seed 41027` to select an exploration world. Each signed 32-bit integer seed has its own save. The title screen also lists existing first-trip and seed saves. For two local players, use the [multiplayer menu guide](docs/specs/10-home-screen.md).

Keep aiming until the block breaks. Select its material with **1-9** in the inventory bar, then right-click a nearby face to build. Soil, amber, masonry and flint can be gathered by hand. Shale and ridgeglass need the flint pick. The lowest layer is solid foundation.

In a seeded exploration world, follow the HUD to make a flint pick and bring ridgeglass home. Back at camp, choose **Trail marker** at the workbench and stack ridgeglass over masonry to make a blue-capped cairn. A grazer patrols the ridge deposit. Contact costs health, and losing your last health point returns you to the meadow with your pack.

In new expeditions, gather two alder leaf blocks and press **G** to eat greens. Empty food costs health. Rain slows outdoor sprinting. At the lake near X 16, Z -32, hold **Space** to surface and climb out or **Shift** to dive.

Hold **Left Ctrl + W** to sprint or **Left Shift** to crouch and approach a ledge. Press **E** to pause and open your inventory, inspect the eighteen slots or lay out a crafting pattern. Each stack holds up to 32. Right-click a carry slot to swap it with the active belt slot. Use the mouse wheel to cycle hotbar slots or middle-click an owned material in the world to select it.

At a placed workbench, shape two soil and one masonry into a storage box. Select its belt slot and place it. Right-click the box to open it. Click a stack to move it all or right-click to move half. **Q** drops one selected item, **Left Ctrl + Q** drops the stack, and **F** collects a pile at your feet.

To play the Godot prototype, open [project.godot](prototypes/godot/project.godot) in Godot 4.5.1 and press **F5** in the editor.

In a seeded Java world, craft a workbench from four soil in the pack. Select the belt slot that holds it, place it and right-click it. Two shale make a chisel for the purple veinstone at **x = 104–107, z = 2**. Press **T** to switch between chisel and pick. One shale restores all four chisel uses at the bench.

## Verify the trip

With Python and the JDK on your PATH, run `python prototypes/libgdx/check_replay.py` from the repository root. The replay uses temporary saves to check coordinates, inventory, restored edits and recovery after an interrupted save. For rendered checks and candidate-specific instructions, see the [Java/libGDX guide](prototypes/libgdx/README.md) and [Godot guide](prototypes/godot/README.md).

## Project notes

- [Product brief](docs/prd.md) and [development roadmap](docs/roadmap.md)
- [Current project state](docs/state.md) and [working rules](AGENTS.md)
- [Minecraft research](docs/minecraft-java-26.3.md) and [Cairloam design](docs/cairloam-design.md)
- [Accepted stack decision](docs/adr/0001-stack.md) and [evaluation protocol](docs/milestone-one-research.md)

Run `python scripts/check_docs.py` from the repository root to check the documentation links.
