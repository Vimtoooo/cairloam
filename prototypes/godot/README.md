# Cairloam first trip

Open [project.godot](project.godot) in Godot 4.5.1 and press F6 with [trip.tscn](trip.tscn) open, or press F5 from the editor to run the project. Walk east from spawn along the level strip to the two amber blocks near x = 0. Mine both, craft once, and place the result. Closing the game saves the trip. The next launch restores it.

| Action | Control |
|---|---|
| Walk, look, jump | WASD, mouse, Space |
| Mine, craft, place | Left click, C, right click |
| Save, release mouse | F5 in the game, Esc |

From the repository root, run `python prototypes/godot/check_replay.py <godot-console-executable>`. Add `--rendered` to exercise the graphics driver. Each replay uses a disposable save, walks the five fixture stops under gravity, aims at the two resources, places the crafted block, and verifies the committed state in a new process.

Godot 4.5.1 passed six coordinate cases and eight inventory checkpoints in headless and rendered runs. The rendered run used OpenGL Compatibility on the RTX 3050 Laptop GPU (driver 621.01). Both modes ended at the same player position. Mesh generation is synchronous. Fixed-step replay verifies behavior; release-build frame times, Iris Xe performance, and process interruption during a save remain to be measured.
