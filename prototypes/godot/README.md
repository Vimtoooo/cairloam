# Cairloam first trip

Open [project.godot](project.godot) in Godot 4.5.1 and press F6 with [trip.tscn](trip.tscn) open, or press F5 from the editor to run the project. Walk east from spawn along the level strip to the two amber blocks near x = 0. Mine both, craft once, and place the result. Closing the game saves the trip. The next launch restores it.

| Action | Control |
|---|---|
| Walk, look, jump | WASD, mouse, Space |
| Mine, craft, place | Left click, C, right click |
| Save, release mouse | F5 in the game, Esc |

From the repository root, run `python prototypes/godot/check_replay.py <godot-console-executable>`. Add `--rendered` to exercise the graphics driver. Each replay uses a disposable save, walks the five fixture stops under gravity, aims at the two resources, places the crafted block, and verifies the committed state in a new process.

Godot 4.5.1 passed six coordinate cases and eight inventory checkpoints in headless and rendered runs. The rendered run used OpenGL Compatibility on the RTX 3050 Laptop GPU (driver 621.01). Both modes ended at the same player position. Mesh generation is synchronous. The [packaged RTX 3050 measurements](../../docs/benchmarks/first-trip-comparison.md) cover frame intervals. Dedicated graphics is the current [qualification scope](../../docs/adr/0001-stack.md).

## Interrupted-save recovery

On Windows with Godot 4.5.1, the replay command above also passed M1.6-AC2 in a disposable directory. The first process commits a positioned player with an intact resource and empty inventory. A second loads that save, mines the resource, runs the ordinary save writer and terminates itself after closing the flushed temporary file, immediately before rename.

A fresh process reads both files. The committed save must retain the intact resource, zero ore and the original intent counter. The temporary file must contain the empty cell, one ore and the mining intent. Both must restore the saved player position. The checker retries the mine from the committed baseline and saves again. One more restart must restore the mined cell and exactly one ore. As a counterexample, copying the pending file over the committed baseline before recovery caused the checker to exit with status 2. This test covers process termination at this boundary on the local filesystem. Power-loss durability is unverified.

## Measure the packaged first trip

Use the 4.5.1 editor to export the project pack and the matching `windows_release_x86_64.exe` from the official Windows export templates to run it. In PowerShell, from the repository root, set `$editor` and `$release` to those executable paths.

```powershell
$project = (Resolve-Path prototypes/godot).Path
$build = New-Item -ItemType Directory -Force "$project/build"
New-Item -ItemType File -Force "$build/.gdignore" | Out-Null
& $editor --headless --path $project --import
& $editor --headless --path $project --export-pack 'Windows Desktop' "$build/trip.pck"
python prototypes/godot/benchmark_frames.py $release "$build/trip.pck" "$build/frame-capture" --adapter 'RTX 3050'
```

Choose a fresh capture directory each time. The runner discards a warm-up from the comparison, verifies each trip after restart, and retains raw microsecond intervals in each trip report. The adapter argument checks the OpenGL device reported by the driver. Select the desired adapter before launching.

On Windows, add `--memory` to the benchmark command to write the client process's peak working set in bytes to each run directory. The trip and reopen each have their own memory report.

Add `--profile` to collect route movement and collision timings and the time from each accepted mine or placement to a confirmed terrain pixel change. This run adds framebuffer readbacks. Use a separate capture directory for the ordinary frame-pacing benchmark. See the [comparison method](../../docs/benchmarks/first-trip-comparison.md#movement-ticks-and-visible-edits).
