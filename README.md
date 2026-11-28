# Cairloam

Cairloam is a single-player voxel game in development. Its first playable trip takes you across a chunk boundary in a seeded world to mine two ore blocks, craft a building block and place it. When you return, your block, inventory and position are restored. The Java/libGDX and Godot prototypes implement the same trip while the project evaluates its production stack.

## Play on Windows

For the Java/libGDX prototype, install a JDK 21 or newer and put Maven on your PATH. The first build needs internet access to download dependencies. From the repository root, run this command in PowerShell.

```powershell
.\prototypes\libgdx\play.cmd
```

1. You spawn facing east. Walk forward with **W** until you see the two amber blocks beside the level strip near **x = 0**. Use **WASD** to move, the **mouse** to look and **Space** to jump.
2. Aim at each amber block and **left-click** to mine it. With two ore in your inventory, press **C** to craft one block. Aim at the floor of either mined hole and **right-click** to place it.
3. Close the window, then run the launcher again to revisit your block. The Java prototype saves to `%LOCALAPPDATA%\Cairloam\first-trip.save` on close. **F5** also saves during play.

To play the Godot prototype, open [project.godot](prototypes/godot/project.godot) in Godot 4.5.1 and press **F5** in the editor.

## Verify the trip

With Python and the JDK on your PATH, run `python prototypes/libgdx/check_replay.py` from the repository root. The replay uses temporary saves to check coordinates, inventory, restored edits and recovery after an interrupted save. For rendered checks and candidate-specific instructions, see the [Java/libGDX guide](prototypes/libgdx/README.md) and [Godot guide](prototypes/godot/README.md).

## Project notes

- [Product brief](docs/prd.md) and [development roadmap](docs/roadmap.md)
- [Current project state](docs/state.md) and [working rules](AGENTS.md)
- [Minecraft research](docs/minecraft-java-26.3.md) and [Cairloam design](docs/cairloam-design.md)
- [Proposed stack decision](docs/adr/0001-stack.md) and [evaluation protocol](docs/milestone-one-research.md)

Run `python scripts/check_docs.py` from the repository root to check the documentation links.
