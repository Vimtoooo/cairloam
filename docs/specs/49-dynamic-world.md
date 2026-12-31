# Dynamic World

On 2026-12-30 the owner requested all six changes together with the [Builder's Expansion](48-builders.md). Use a disposable generator 30 expedition. The [simulation and save decision](../adr/0026-builders.md) describes the compatibility limits.

## Acceptance

- **D1-AC1 · Fire.** Enable wildfires. Put leaves beside an underground lava source and watch fire reach adjacent foliage. Place a campfire next to a natural trunk. Rain, snow or neighboring water extinguishes flames. Disabling wildfires prevents ignition. Keep the [existing protection](22-world-expansion.md) for replaced wood, storage and buildings. The spread limit remains two neighboring steps and 24 simultaneous fires.
- **D2-AC1 · Gravity.** Support sand, hammer gravel and loose rock on a raised platform. Remove support and save during descent. Each moves one block every four ticks. After reload it must stop above solid ground, preserve its material and avoid both players.
- **D3-AC1 · Snow.** Visit seed 7 around (84, 34, 254) at midwinter during a precipitation front. Exposed ground receives up to four layers and slows travel. A roof keeps the ground below clear. Check the same layers after reload. Warmer weather removes them over successive pulses.
- **D4-AC1 · Cooling.** Water reaching a lava source yields basalt. Water meeting flowing lava in the same cell yields ridgeglass. Pouring water down on the flow yields stone. Check that cooling clears both fluids from the solid and does not trap a player.
- **D5-AC1 · Timber.** On seed 7, chop the pine at (-32, 14, 310). The remaining natural trunk tips away from the cutter. Save partway through the fall. On reload the logs settle on supports without overwriting walls. Cutting a player-built column must leave its other blocks intact.
- **D6-AC1 · Sound.** Compare soil, stone and wood footsteps. Underground impacts create a quieter reflection nine ticks later. Vertical water within 32 blocks adds a layer of rushing water to the existing rain sample. Nearby leaves raise the rustle level. Walk away and check attenuation. Mute ambience and effects separately.

[DynamicCheck](../../tests/DynamicCheck.java) covers D1 through D6, including a paired client restart for gravity and trees. [WeatherCheck](../../tests/WeatherCheck.java), [DeepCheck](../../tests/DeepCheck.java) and [MaterialAudioCheck](../../tests/MaterialAudioCheck.java) retain the earlier weather, cooling and sound checks. Run `python check_shared.py --rendered` from `prototypes/libgdx`.
