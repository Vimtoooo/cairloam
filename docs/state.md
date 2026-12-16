# Current state

**Next priority - [Stage D quality of life](roadmap.md#stage-d-quality-of-life).** On 2026-12-15 the owner expanded the crafting plan to include larger player storage, simpler chest and pack layouts, visible whole-stack pickup and stack splitting. Start with F16 when implementation is approved. The proposed 27 reserve slots plus nine hotbar slots and expandable chest pages are open for feedback. This handoff covers planning only.

**First inventory check.** Read the [pack rules](specs/09-field-pack.md), [shared storage checks](specs/08-shared-worlds.md), [FieldBag](../prototypes/libgdx/FieldBag.java), [PlayerPack](../prototypes/libgdx/PlayerPack.java) and [storage tests](../tests/StorageCheck.java). In disposable solo and two-seat worlds, move seven items, store three and keep four. Repeat after disconnecting with items held. Verify quantities and order after restart. Older packs serialize exactly 18 slots and chests store totals by material. Plan the save and host changes before changing capacity.

**Crafting check.** In a disposable generator 11 expedition, open the pack, bench and campfire. Find a window, identify the missing glass and locate the sand recipe. Record the steps and compare them after F10 and F11. Inspect [ItemArt](../prototypes/libgdx/ItemArt.java) and the [recipe catalogs](../prototypes/libgdx/TripWorld.java). Cover solo and hosted play. Keep browsing free of inventory changes.

**Merged - [Stage C world expansion](specs/22-world-expansion.md).** On 2026-12-15 PRs #71 through #74 merged in order. Main at `3ef5002` matched the tested navigation tree `9cad297` exactly. Use matching builds and a fresh world for the full generator 11 feature set. Intermediate drafts used different save layouts. See the [storage proposal](adr/0008-world-expansion.md).

**Merged · [F1 mining depth](specs/20-mining-depth.md).** PR #64 merged into main at `71e3781` on 2026-12-14. Its tree matched the reviewed branch and its gameplay and tests matched `9f19b26`. Read the [condition record](adr/0006-pick-condition.md) before upgrading a world. Older builds cannot reopen upgraded saves.

**Merged - [Stage B survival](specs/21-survival.md).** PRs #65 through #70 merged in order on 2026-12-14. Main at d1b8104 matched the meals tree 432ed02. Food balance and discovery still need player feedback.

**Stage C playtest follow-up.** On 2026-12-15 the desktop, recovery, map privacy and benchmark checks passed. Try a dam and doorway at a chunk edge, then share a pin with a player who has never visited it. Compare shelter, thunder delay and visibility during a storm. Record any stalls with large waterways or builds.

**Merged · [F9 player settings](specs/19-player-settings.md).** PRs #56 through #59 merged on 2026-12-13, including stabilization and F2 audio. Check the pause menus, Controls guide and solo Save now. Listen for channel balance and assess HUD readability and motion comfort. Use the [home checks](../prototypes/libgdx/check_home.py) with disposable directories. The owner authorizes merges after review.

**Expedition stabilization.** Six priorities entered development on 2026-12-13 after PR #55. PR #56 merged. M3.4 and FOOD-AC4 still need player evidence.

**Pending playtest.** Use the [first-time session](specs/03-ridge-survival.md#first-time-session) with a player new to Cairloam. Build first, use a fresh directory and read only “Bring ridgeglass home.” Keep the worksheet private. Record time to leaves, food remaining, hints, deaths and the return outcome. Ask about movement, sound and swimming only after discovery. Summarize anonymously. Use a separate two-player session for nearby sound and mining.

## Stabilization handoff

| Priority | Implemented and checked | Remaining observation |
|---|---|---|
| Audio | [Independent take selection and outdoor fades](specs/13-material-sounds.md#listening-pass) | Compare soil, stone and alder, indoor rain, underwater sound and nearby steps by ear. |
| Mining | [Immediate tool hints and continuous swings](specs/15-progressive-mining.md#feedback-and-release) | Try changing targets and releasing early with physical controls. |
| Water | [Surface control and headroom](specs/16-waterways.md#surface-control) | Judge visibility and river drift. Try the bank at X 16 near Z -22 on seed 41027. |
| Survival | [Starvation countdown and rain feedback](specs/18-food.md#survival-feedback) | Check whether a newcomer can find food before health loss. Preserve costs until observed. |
| M3.4 | [Observer worksheet](../prototypes/libgdx/playtest.py) with build fingerprint and a separate guided follow-up | Recruit a new player. The launcher check cannot establish discovery. |
| Performance | [Six measured runs](benchmarks/expedition-stability.md) including main and candidate | Recheck isolated spikes on a longer route before optimizing. |

**Verification.** JDK 25 offline package, rendered shared sessions, home, mesh replay, headless checks and `python prototypes/libgdx/check_playtest.py` passed. The [reproduction commands](specs/18-food.md#verification-on-2026-12-13) use disposable worlds. No save or protocol change is required. On 2026-12-13 the owner authorized the gameplay stack and required [explicit permission after review](../AGENTS.md#delivery-loop) for each future PR or stack. Deployment stays with the owner.

## Recommended order

Stages A through C are merged. Keep the [earlier playtest checks](roadmap.md#future-feature-proposals) open. The proposed [next PRs](roadmap.md#stage-d-quality-of-life) are ordered by player impact and dependencies.

1. **F16, F17 and F18.** Expand the pack, add pickup and splitting, then reuse the controls in the chest. Preserve all existing items.
2. **F10, F11 and F12.** Add the right-side pixel recipe browser, instant item names and recipe search.
3. **F19.** Add quick transfers, hotbar swaps and accessible controls.
4. **F13 and F14.** Rename and inspect worlds, then add recoverable deletion.
5. **F15.** Improve the existing Settings > Audio controls with sliders and immediate feedback.

Keep each feature in its own draft PR. Record verification and remaining playtest risks, then request explicit merge permission under the [delivery loop](../AGENTS.md#delivery-loop).

## Verified baseline

**Merged on 2026-12-13.** [Material sounds](specs/13-material-sounds.md), [ambience](specs/14-ambience.md), [continuous mining](specs/15-progressive-mining.md), [waterways](specs/16-waterways.md), [rain](specs/17-rain.md) and [food](specs/18-food.md) reached main in PRs #48 through #54. The merged tree at `d9a2fa6` matches the tested feature branch at `9e71a50`.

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
