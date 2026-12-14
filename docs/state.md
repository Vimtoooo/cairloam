# Current state

**Merged on 2026-12-13.** [Material sounds](specs/13-material-sounds.md), [ambience](specs/14-ambience.md), [continuous mining](specs/15-progressive-mining.md), [waterways](specs/16-waterways.md), [rain](specs/17-rain.md) and [food](specs/18-food.md) reached main in PRs #48 through #54. The merged tree at `d9a2fa6` matches the tested feature branch at `9e71a50`. Next, playtest a disposable generator 9 expedition for sound quality, movement feel and hunger balance.

**Merge permission.** On 2026-12-13 the owner authorized the remaining gameplay merges. For future work, [ask after development and verification](../AGENTS.md#delivery-loop) and wait for explicit approval of the PR or stack. Deployment stays with the owner.

**Post-merge checks.** On `d9a2fa6`, the JDK 25 offline package, rendered shared sessions, mesh replay and home-screen checks passed using the [documented commands](specs/18-food.md#verification-on-2026-12-13). Human listening and balance observations remain open.

## Recommended order

1. **Material sounds.** Make walking, mining and placing sound distinct on soil, stone and alder wood. Start with the checks below.
2. **Environmental ambience.** Add wind, rustling leaves and nighttime creature calls. Check transitions at dusk, dawn and when returning to the title.
3. **Progressive mining.** Show cracks as mining advances. Cancel without a drop when the target changes. Both players should see one completed break and one reward.
4. **Water and swimming.** Introduce rivers and lakes, swimming and safe exits. Check shorelines across chunk boundaries and preserve existing worlds.
5. **Weather.** Add rain and atmospheric changes. Keep weather consistent for both players and check shelter and indoor sound.
6. **Food and hunger.** Define food sources, hunger and replenishment. Playtest the first expedition and verify persistence before tuning costs.

## Audio verification

See the [roadmap](roadmap.md), [movement rules](specs/05-player-actions.md), [block interactions](specs/04-block-interactions.md) and [shared world checks](specs/08-shared-worlds.md). Use disposable worlds. The [audio specification](specs/13-material-sounds.md) includes nearby footsteps.

- **AUD1-AC1.** Walk and sprint across soil, stone and wood. Footsteps follow the surface and actual grounded distance. Standing still, pushing against a wall and jumping through the air produce no steps.
- **AUD1-AC2.** Mine and place each material. Each successful edit produces one matching sound. A missed swing, blocked placement, duplicate request or replay of saved edits produces none.
- **AUD1-AC3.** Have two nearby players mine the same block. Each listener hears one break. Rejoining is silent until a new action. A client without an audio device can still play.

**Entry points.** [HomeDesktop](../prototypes/libgdx/HomeDesktop.java), [TripDesktop](../prototypes/libgdx/TripDesktop.java) and [SharedDesktop](../prototypes/libgdx/SharedDesktop.java) now enable gameplay audio. Check the normal launcher as well as direct launches. Trace grounded movement in [TripWorld](../prototypes/libgdx/TripWorld.java), solo edits in `targetBlock` and incoming shared edits in `exchange`. The existing debris effect shows how to skip initial edit history.

**Verification.** Test event counts with audio disabled, then listen in a disposable solo world and a two-client session. Existing desktop fixtures disable audio and cannot establish sound quality. Package with `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package` using JDK 25 and cached dependencies. Run `python prototypes/libgdx/check_home.py`, `python prototypes/libgdx/check_shared.py --rendered` and `python scripts/check_docs.py`. The [complete verification record](specs/18-food.md#verification-on-2026-12-13) includes the audio-enabled desktop smoke test.

## Verified baseline

PR #47 merged into main at `0c4848f`. Its tree matches `a8dd859`, including [all seven texture stages](specs/12-pixel-art.md) and [sprint-jump smoothing](specs/12-pixel-art.md#sprint-jump-motion). ART6-AC2 measured a drop from 10 pixels to one pixel of peak movement per frame for a held block. The pick also peaked at one pixel with batched position updates.

The [first-time ridgeglass session](specs/03-ridge-survival.md#first-time-session) still needs a new player. Give only the stated goal. Ask about motion comfort after the discovery task.

**Compatibility.** New expeditions use generator 9. Use matching client and host builds. Older generators retain their terrain. Generator 9 saves upgrade on write to solo format 12 or shared format 0x434D3509. Earlier builds cannot reopen those saves. See the [proposed state decision](adr/0005-expedition-state.md).

PR #34 merged [dropped ridgeglass guidance](specs/03-ridge-survival.md#dropped-ridgeglass). The owner closed the recovery cycle on 2026-12-13.

## Settings

PR #33 merged [settings recovery](specs/10-home-screen.md#settings-recovery). HOME-AC10 passed with disposable preferences.

## World picker

PR #32 merged [world picker recovery](specs/10-home-screen.md#world-picker-recovery). HOME-AC8 and HOME-AC9 passed with disposable worlds. Healthy worlds remain accessible when a listing or Continue fails.

## World seeds

PR #31 merged [world seed guidance](specs/10-home-screen.md#world-seeds). HOME-AC6 and HOME-AC7 passed with a fresh solo process and a two-seat host restart.

## Field pack

PR #30 merged [ingredient previews](specs/09-field-pack.md#ingredient-preview) for hand and workbench crafting. Human readability and recipe balance remain open.

## Flint guidance

PR #29 merged the [nearest-seam guide](specs/03-ridge-survival.md#flint-guidance) for solo and shared expeditions. The independent M3.4 session still needs a first-time player. Give that player only the goal in the [session instructions](specs/03-ridge-survival.md#first-time-session).

## Lighting performance

PR #28 merged the [benchmark](specs/02-exploration.md#corner-edit-measurements) and shared scan. The two runs measured p95 edit times of 5.17–5.41 ms after sharing one terrain scan across adjacent meshes. LT-AC6 and LT-AC7 cover repeated edits and partially loaded neighbors.

## Torchlight

[Torches and sky exposure](specs/02-exploration.md#torchlight) merged in PR #27. The [lighting decision](adr/0004-block-light.md) remains proposed.

- **Try it.** In a disposable expedition, open the pack and choose Torch. One amber above one soil makes one torch. Place it beside a wall, close the roof and mine it again. Assess whether the unlit floor is readable and the recipe affordable.
- **Evidence.** LT-AC1 through LT-AC5 cover solo recovery, shared retries and B-first restart, sky exposure, a blocked source, chunk reload and both midnight views. The [comparison](specs/02-exploration.md#torchlight) records the pixels and commands. Human visibility and recipe balance still need playtesting.
- **Compatibility.** Use matching desktop and host builds. Older saves upgrade on write to solo format 10 or shared format 0x434D3507. Earlier builds cannot reopen upgraded saves.

## Day and night

PR #25 merged into the stone branch after PR #24 reached main. PR #26 brought it to main. The clock starts at 09:00. One day takes 12 minutes of simulation. The shared host keeps time while either seat is connected.

- **Evidence.** Midnight rollover, older saves, a late join, an idle host and B-first restart passed. Rendered checks sampled the sun, dusk, stars, moon and ground shading.

## Underground terrain

[Stone and foundation](specs/04-block-interactions.md#stone-and-foundation) merged in PR #24. PR #24 introduced generator 5. Old worlds keep their terrain.

- **Evidence.** A meadow shaft yielded 19 stone. The rendered floor and wall differed. Two seats agreed on one stone harvest after a retry and reverse-order restart.
- **Playtest.** Review the depth and pick requirement in a fresh world.
- **Independent playtests.** The isolated first-time [ridgeglass session](specs/03-ridge-survival.md) is prepared for later. [Field pack usability](specs/09-field-pack.md), bench balance and physical control feel still need human observations.

## Seeded world generation

**Seeded landscapes.** Merged in PR #23. The original solo and shared worlds used [generator 4](specs/02-exploration.md#seeded-landscapes). Earlier saves keep their generator. The [generation decision](adr/0003-seeded-landscapes.md) is proposed.

**Generator 4 evidence.** Two fresh worlds with seed 41027 and one with 41028 were compared southeast of the meadow. The automated comparison matched all 360,000 pixels for the first pair. Changing the seed changed 294,014 pixels.
