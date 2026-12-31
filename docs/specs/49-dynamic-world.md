# Dynamic World

On 2026-12-30 the owner requested all six changes together with the [Builder's Expansion](48-builders.md). Use a disposable generator 30 expedition. The [simulation and save decision](../adr/0026-builders.md) describes the compatibility limits.

## Acceptance

- **D2-AC2.** Print an ordinary sand block over empty space and compare it with a placed sand block. Both fall after four ticks. A shaped sand arch stays in place.
- **D3-AC2.** During the seed 7 storm put two players eight blocks apart. Each sees accumulation at their feet and the overlap gains just one layer per pulse. Swap seats and repeat.
- **D6-AC2.** At half effects volume a cave echo should still be 32 percent of its direct step at tick nine. Mute before a second echo arrives and hear nothing.

- **D1-AC1 · Fire.** Enable wildfires. Put leaves beside an underground lava source and watch fire reach adjacent foliage. Place a campfire next to a natural trunk. Rain, snow or neighboring water extinguishes flames. Disabling wildfires prevents ignition. Keep the [existing protection](22-world-expansion.md) for replaced wood, storage and buildings. The spread limit remains two neighboring steps and 24 simultaneous fires.
- **D2-AC1 · Gravity.** Support sand, hammer gravel and loose rock on a raised platform. Remove support and save during descent. Each moves one block every four ticks. After reload it must stop above solid ground, preserve its material and avoid both players.
- **D3-AC1 · Snow.** Visit seed 7 around (84, 34, 254) at midwinter during a precipitation front. Exposed ground receives up to four layers and slows travel. A roof keeps the ground below clear. Check the same layers after reload. Warmer weather removes them over successive pulses.
- **D4-AC1 · Cooling.** Water reaching a lava source yields basalt. Water meeting flowing lava in the same cell yields ridgeglass. Pouring water down on the flow yields stone. Check that cooling clears both fluids from the solid and does not trap a player.
- **D5-AC1 · Timber.** On seed 7, chop the pine at (-32, 14, 310). The remaining natural trunk tips away from the cutter. Save partway through the fall. On reload the logs settle on supports without overwriting walls. Cutting a player-built column must leave its other blocks intact.
- **D6-AC1 · Sound.** Compare soil, stone and wood footsteps. Underground impacts create a quieter reflection nine ticks later. Vertical water within 32 blocks adds a layer of rushing water to the existing rain sample. Nearby leaves raise the rustle level. Walk away and check attenuation. Mute ambience and effects separately.

[DynamicCheck](../../tests/DynamicCheck.java) covers D1 through D6, including a paired client restart for gravity and trees. [WeatherCheck](../../tests/WeatherCheck.java), [DeepCheck](../../tests/DeepCheck.java) and [MaterialAudioCheck](../../tests/MaterialAudioCheck.java) retain the earlier weather, cooling and sound checks. Run `python check_shared.py --rendered` from `prototypes/libgdx`.

## Follow-up on 2026-12-31

[DynamicCheck](../../tests/DynamicCheck.java) reproduced three failures before the fixes. A copied sand block floated while its original fell. The second player missed snow when the first was eight blocks away. At half effects volume the echo received the volume adjustment twice.

The packaged check passed with ordinary sand copies falling, shaped arches fixed, both snow footprints covered once and a two-layer step at 88 percent speed. It also checked neighboring water extinguishing fire, cooling waiting for the second player to leave a lava source, timber settling against masonry, pine footsteps and a muted pending echo. Regional construction materials use the existing soil, wood and stone recordings. The mixer applies current playback volume once to each reflection.

The first shared rerun caught an unintended amber mining sound in [MaterialAudioCheck](../../tests/MaterialAudioCheck.java). The added material mappings now apply only to footsteps. The original silent amber edit check passed unchanged.

## Windows host restart

**D2-AC3.** Start the packaged host on a temporary world, mine one cell, close the host and immediately reopen the same file. The seat must recover cursor 1, an empty mined cell and one drop. A second live host must still respect the world lock.

On 2026-12-31 the [shared harness](../../prototypes/libgdx/check_shared.py) stopped the Windows Java launcher but left its child JVM holding the file. A restart failed with “Close the active world first.” On Windows the harness now looks up the active JDK and starts its binaries directly. An explicit `--jdk` takes precedence. The focused mine and restart check and the explicit override check passed without changing the game's locking rules or the harness timeouts.

## Verification on 2026-12-30

Use JDK 25 in `prototypes/libgdx`. The offline package (`mvn -o -q package`), `python check_replay.py --rendered`, `python check_home.py` and `python check_playtest.py` passed. [BuilderCheck](../../tests/BuilderCheck.java) and [DynamicCheck](../../tests/DynamicCheck.java) exercised all 13 behaviors. Two loopback clients recovered a paid banner, fallen timber and settled sand after a host restart. The wide HUD capture showed the selected material, label, controls and nine example fixtures.

Earlier graphical runs encountered a settings process exit, a missing distant marker in one frame, a restart timeout and a native library load failure. The home checks passed on repeat with the original pixel threshold. Shared graphical clients now have separate temporary directories to avoid concurrent extraction into one file. The cause of the intermittent exits and missing marker was not established.

The final `python -u check_shared.py --rendered` run passed with separate temporary directories. The last scenario restored both miners and all four terrain edits after a live rejoin and a reverse-order restart. The pixel thresholds and timeouts stayed unchanged.

The self-review used disposable worlds. Physical network play, perceived sound quality, storm balance and large construction workloads remain unverified. The existing native-access and deprecated Unsafe warnings remain.
