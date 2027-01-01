# Current state

**2027-01-01 · Mining efficiency in review.** The owner approved [PR #173](https://github.com/Vimtoooo/cairloam/pull/173) and opened [ME1](specs/51-mining-efficiency.md). Main at `3aa3e5a` matched `e10daf4`. All 95 documents, offline packaging, rendered shared and replay suites, home and playtest harness passed on main.

**Next step.** On `feature/mining-efficiency`, compare the new timing thresholds with actual solo and hosted play on generator 30. Check changing tools, tier upgrades and shaped blocks using matching protocol 47 builds. Keep backups before saving upgraded tools. [ADR 0028](adr/0028-edges.md) remains proposed. The four [later expansions](roadmap.md#later-expansions) await owner approval.

**2027-01-01 · Mixed farming merged.** The owner approved [PR #172](https://github.com/Vimtoooo/cairloam/pull/172). Main at `be1b530` matched the reviewed tree at `812af7a`. [AH4–AH8](specs/50-agriculture.md#mixed-farming) add Sun maize, Red clover, compost, Copper hens, Belted cows, breeding and Hearth pie. The [save and protocol decision](adr/0027-farms.md) remains proposed. This release used protocol 46.

**Main verification.** Offline packaging, rendered shared and replay suites, home, playtest harness and the link check across 95 documents passed using the [mixed farming procedure](specs/50-agriculture.md#mixed-farming-verification-on-2027-01-01). Disposable solo and hosted saves from `7517b27` retained the pasture timer and inventories. Existing LWJGL JNI and Unsafe warnings remain.

**Farm playtest.** Review the first village route with two players. Compare the 30-second pairing window and one-minute production time with field growth. Check whether players can discover how to make planting stock and keep enough for the next harvest.

**Next crafting fix · 2027-01-01.** The owner requested [WT1 · Wooden tool recipes](roadmap.md#wooden-tool-recipes). Audit the axe and spade copper costs first. Add the wooden sword check with one stick and two planks of any species. The fix is queued separately from [PR #174](https://github.com/Vimtoooo/cairloam/pull/174).

**2026-12-31 · First three stories merged.** The owner opened Agriculture & Husbandry after [PR #170](https://github.com/Vimtoooo/cairloam/pull/170) at `024281f` and approved [PR #171](https://github.com/Vimtoooo/cairloam/pull/171). Main at `7517b27` matched the reviewed tree at `809c485`. All 94 documents, packaging, rendered replay and shared scenarios, home and playtest checks passed on main. This delivered irrigated grain, hill-root feeding and a second Garden stew recipe.

**2026-12-31 · Builder's Expansion and Dynamic World merged.** The owner approved [PR #168](https://github.com/Vimtoooo/cairloam/pull/168) and [PR #169](https://github.com/Vimtoooo/cairloam/pull/169) in order. Main advanced to `de8c9f5` and then `12aa80d`. Each merge matched its reviewed tree, respectively `5252aa8` and `6923747`. All [seven construction stories](specs/48-builders.md) and [six environmental stories](specs/49-dynamic-world.md) are implemented. Use generator 30 and matching protocol 45 desktops and host. The [persistence decision](adr/0026-builders.md) remains proposed. Older programs may reject rewritten saves.

**Builder playtest.** Compare snow movement, waterfall volume and tree timing on two physical machines. Assess storm balance and large builds under real network conditions.

**Field corrections merged.** On 2026-12-30 the owner approved [PR #167](https://github.com/Vimtoooo/cairloam/pull/167). Main at `0c52bed` matched the tree of `fffcb9a`. The [field checks](specs/47-corrections.md) cover lava, local mineral textures, knockback and the generator 30 caves. The [compatibility decision](adr/0025-field-corrections.md) remains proposed.

**Combined wilderness update merged.** The owner approved [PR #166](https://github.com/Vimtoooo/cairloam/pull/166). Main at `d6ed04b` matched the reviewed tree of `dcc5b68`. The [generator 29 route](specs/46-wilds.md) covers [LW4 through LW10](roadmap.md#living-wilderness) and [PT1 through PT7](specs/45-playtest-issues.md). The [original compatibility decision](adr/0024-wilds.md) remains proposed.

**LW2 and LW3 merged.** The owner approved [PR #164](https://github.com/Vimtoooo/cairloam/pull/164). Main at `7824459` matched the reviewed tree of `29852c1`. Use generator 28 and protocol 42 for the [crafting route](specs/44-living-wilderness.md#regional-crafting-route) and [snow line](specs/44-living-wilderness.md#weather-route). Existing saves keep their generator. The [harvest decision](adr/0023-regional-resources.md) remains proposed.

**LW1 merged.** The owner approved [PR #163](https://github.com/Vimtoooo/cairloam/pull/163). Main at `11a4477` matched the reviewed tree of `1a0f571`. Generator 27 and protocol 41 introduced the five biomes. The [generation decision](adr/0022-wilderness.md) remains proposed.

**Merged baseline.** [PR #160](https://github.com/Vimtoooo/cairloam/pull/160) delivered deep caves at `2bb2f74` with the reviewed tree of `d03239c`. [PR #161](https://github.com/Vimtoooo/cairloam/pull/161) delivered [U1 through U7](roadmap.md#underground-expansion) at `8b720ee` with the reviewed tree of `f7aeb80`. That baseline used generator 26 and desktop protocol 40. On seed 7 the first side passage has rails and crystals. The second leads to the seals and Kilnheart.

**Previous deliveries.** The owner approved [river habitats #158](https://github.com/Vimtoooo/cairloam/pull/158) and [mob lighting #159](https://github.com/Vimtoooo/cairloam/pull/159). Main advanced through `edfec83` to `53eb1d1`. [The lighting check](specs/40-living-mobs.md#lighting-during-animation) reproduced the black patches when a breathing torso sampled the floor. Each animal now uses one stable lighting sample.

## What players can do today

- **Raid the ruins.** Follow the [Underground Expansion route](specs/43-underground-expansion.md#play-route) to salvage supplies, mark the way back and recover Heartcoal.
- **Descend into caves.** Follow the [seed 7 route](specs/42-deep-caves.md#play-route) to a lava pool. Make an iron pick before harvesting cobalt. Watch for the crab’s raised claws.
- **Follow the river.** Ducks steer around banks. Wild otters and rippling schools mark feeding water. Excavate a connected pocket, open the map to pin it and check the journal on returning. Sharing a pin leaves sightings personal.
- **Explore and build.** Blank seeds vary the starting landscape. An explicit seed and generator reproduce it. Players can mine, craft tools with sticks, grow crops, build workshops, trade and restore village facilities. See [world variety](specs/36-variety.md) and [settlements](specs/32-frontier.md).
- **Change the water.** A natural outlet now spills without a block edit. A barrier can stop it and removing the barrier restores flow. Ordinary spread tapers over eight blocks. Connected river supply can sustain longer channels. See [water rules](specs/35-water.md) and [outlet recovery](specs/39-natural-flow.md).
- **Travel alone or together.** Players can pilot a skiff, switch seats, fish, salvage wrecks, move freight and link ferry landings. The [expedition guide](specs/38-river-expeditions.md) covers the controls and recovery checks.
- **Read animal behavior.** The [animated roster](specs/40-living-mobs.md) started with 25 skins counting the tame hare coat. The [wilderness additions](specs/46-wilds.md) bring the gallery to 32 skins. The gallery also shows a young hare and a fitted yak. The overhaul changed presentation. The simulation still determines movement, attacks and rewards.

## Verification and open checks

**Main at `12aa80d`.** With JDK 25 in `prototypes/libgdx`, `mvn -o -q package`, `python -u check_replay.py --rendered`, `python -u check_shared.py --rendered`, `python -u check_home.py` and `python check_playtest.py` passed in sequence. The replay agreed with the headless run and checked 32 skins. Two rendered clients recovered both miners and all four edits after live rejoin and reverse-order restart. The existing JNI and Unsafe warnings remain. From the root, `python scripts/check_docs.py` passed for 93 documents.

**Additional disposable checks.** Fill a 64-piece plan with signs at height 56 and print it across an eight-by-eight array of adjacent plots. A ninth column in the selection left the earlier plan intact. At 4,096 pieces the next placement failed without spending the last plank. The plan, signs and inventory survived a solo reload. In a separate loopback world with 4,092 signs, a filled table and a candle, print the two furniture pieces using two planks and a torch. Both seats agreed on 4,096 pieces, two lit candles and one stored item after reversing join order on restart. These checks exercised state recovery. They did not measure frame times or physical network latency.

**2026-12-31.** From `prototypes/libgdx` with JDK 25, `mvn -o -q package`, `python check_home.py`, `python check_playtest.py` and `python -u check_shared.py --rendered` passed. The home run preceded the final audio changes. The final shared run included all 13 stories, the original material sound checks and two rendered clients recovering both miners and four edits after rejoining and restarting. A separate test refused a concurrent writer and preserved the live host's inventory. See the [Windows host restart fix](specs/49-dynamic-world.md#windows-host-restart). The JNI and Unsafe warnings remain. Single-agent review and `python scripts/check_docs.py` from the root passed across 93 documents.

**2026-12-30.** The offline package, rendered replay and rendered shared checks passed with JDK 25. The gallery checked 32 skins. In the [matched channel and ore tests](specs/46-wilds.md#playtest-checks), lava arrived after 60 ticks against 30 for water. Ore fell from 1,154 to 657 of 15,197 sampled floor positions. The extended obstacle test also passed against the packaged classes. See [WildernessCheck](../tests/WildernessCheck.java) for the combined checks.

See [expansion verification](specs/43-underground-expansion.md#verification) and [cave verification](specs/42-deep-caves.md#verification) for commands, measurements and limits. Earlier results remain in [habitat verification](specs/41-river-habitats.md#verification). Run desktop suites sequentially because the replay rebuilds the package used by the shared checks.

**Follow-up.** Compare the recorded single-process measurements with two physical clients and full network traffic. Reuse the [populated camp procedure](benchmarks/stage-f-expedition.md) for comparison. Check night attack cues with audio muted and reduced motion enabled. Keep the [first-time trip](specs/03-ridge-survival.md#first-time-session) separate from automated checks.

**Reproduction route.** On seed 41027 approach (378, 6, -408) without editing the shore. Close and reopen the outlet at (378, 6, -407). Compare the falling water with an enclosed pool, then return after a reload. For a feeding refuge, use the [seed 41027 inlet](specs/41-river-habitats.md#play-route).

The sections below preserve delivery history. Earlier version numbers and review instructions describe their original milestones.

## Recent deliveries

**Verified on 2026-12-28.** The owner approved [natural outlets #155](https://github.com/Vimtoooo/cairloam/pull/155) followed by [living mobs #156](https://github.com/Vimtoooo/cairloam/pull/156). Main reached `40dd1eb` and then `b1cd3f6`. Each merge matched its reviewed tree. That baseline used generator 24 and desktop protocol 37. These merges kept the existing terrain and save formats.

**F80 through F84 merged.** The owner approved [passengers](https://github.com/Vimtoooo/cairloam/pull/150), [fishing](https://github.com/Vimtoooo/cairloam/pull/151), [wrecks](https://github.com/Vimtoooo/cairloam/pull/152), [freight](https://github.com/Vimtoooo/cairloam/pull/153) and [ferries](https://github.com/Vimtoooo/cairloam/pull/154). Main reached `41add1a`. The [play guide](specs/38-river-expeditions.md) covers both seats.

**F79 merged.** The owner approved [PR #149](https://github.com/Vimtoooo/cairloam/pull/149) on 2026-12-28. Main at `ea38e74` has the same tree as reviewed head `174a119`. The docs check, offline package, rendered shared and replay suites, home and playtest checks passed on an isolated archive of the merge. The [original skiff checks](specs/37-skiff.md) describe single-seat behavior before invitations.

**World variety and sticks merged.** The owner approved [PR #148](https://github.com/Vimtoooo/cairloam/pull/148) on 2026-12-28. Main at `6f2410d` matched the reviewed tree at `57d29ae`. Documentation links passed. An initial workspace replay failed during launch. An isolated archive of the merge passed offline packaging, rendered shared and replay suites, home and playtest checks. [The variety checks](specs/36-variety.md) cover generator 23, wildlife and sticks.

**Water and rivers merged.** The owner approved [PR #147](https://github.com/Vimtoooo/cairloam/pull/147) on 2026-12-28. Main at `38a8c97` has the same tree as reviewed head `61e79d2`. The docs check, offline package, rendered shared and replay suites, home and playtest checks passed on the merge. The Windows graphics checks used locally extracted native libraries after a loading failure. [Water verification](specs/35-water.md#simulation-verification) includes the earlier checks. Human assessment of swimmer control and pre-upgrade irrigation remains useful.

**River proposals.** [PR #146](https://github.com/Vimtoooo/cairloam/pull/146) merged at `8b66f23`. [PR #145](https://github.com/Vimtoooo/cairloam/pull/145) recorded the earlier handoff at `913f7a4`. The pre-water game baseline was generator 21 and desktop protocol 29.

**Held mining merged.** [PR #144](https://github.com/Vimtoooo/cairloam/pull/144) passed [post-merge verification](specs/33-play-controls.md#held-mining-follow-up) on main at `0f83c8f`. For the next hands-on check, hold primary through a gap between blocks in a disposable world, then release while looking at the sky. Verify that aiming at another block after releasing leaves it intact.

**Quarry expeditions merged.** The owner approved PRs #138 through #143. All six merged in order and passed [verification on main](specs/34-quarry.md#verification-on-main) at `258d062`. Use generator 21 and matching protocol 29 clients for the [quarry playtest](specs/34-quarry.md#combined-playtest). The owner handles deployment.

**F68–F72 merged.** The owner approved the ordered stack. All five merge commits matched their reviewed trees. The [post-merge suite](specs/33-play-controls.md#verification-on-main) passed on main at `871cacd`. [F68 / #133](https://github.com/Vimtoooo/cairloam/pull/133), [F69 / #134](https://github.com/Vimtoooo/cairloam/pull/134), [F70 / #135](https://github.com/Vimtoooo/cairloam/pull/135), [F71 / #136](https://github.com/Vimtoooo/cairloam/pull/136), [F72 / #137](https://github.com/Vimtoooo/cairloam/pull/137). See the [implementation notes and checks](specs/33-play-controls.md#combined-verification).

## Earlier handoffs

**Stage H approved on 2026-12-22.** [PR #128](https://github.com/Vimtoooo/cairloam/pull/128) merged at `ee15da9` and matched the reviewed tree. The owner approved four separate implementation PRs. [H1 villages](specs/32-frontier.md) uses generator 17 and desktop protocol 21. [H1 PR #129](https://github.com/Vimtoooo/cairloam/pull/129) targets main. H2 uses generator 18 and protocol 22. [H2 PR #130](https://github.com/Vimtoooo/cairloam/pull/130) adds dungeon expeditions. [H3 PR #131](https://github.com/Vimtoooo/cairloam/pull/131) uses generator 19 and protocol 23. The complete H4 build uses generator 20 and matching desktop protocol 25. Existing worlds keep their original generator.

**Verification.** The [combined checks](specs/32-frontier.md#final-verification-on-2026-12-22) passed after addressing terrain depth and lake flow regressions. The graphics runtime still emits a JNI compatibility warning.

**Playtest follow-up on 2026-12-22.** The owner authorized the ordered merge of PRs #129–#132 after updating spawn separation and villager routines. [PR #132](https://github.com/Vimtoooo/cairloam/pull/132) includes the [new checks](specs/32-frontier.md#playtest-follow-up-on-2026-12-22). The [controls, health, drops and tools backlog](specs/33-play-controls.md) is now approved. The [state decision](adr/0016-frontier.md) remains proposed.

**Next playtest.** Follow the [Stage H checks](specs/32-frontier.md) on a disposable seed 41027 world. Look northwest or northeast of camp for a road, find the grower and follow the clue to the east. Assess visibility, navigation, animal handling and encounter timing. The owner handles deployment.

**Stage G merged on 2026-12-22.** The owner requested G2 through G4 on 2026-12-21 and approved merging the [settlement stack](specs/31-settlement.md). [PR #125](https://github.com/Vimtoooo/cairloam/pull/125) merged at `28f5873`, [PR #126](https://github.com/Vimtoooo/cairloam/pull/126) at `16b607f` and [PR #127](https://github.com/Vimtoooo/cairloam/pull/127) at `ab92caf`. Each merge matched its reviewed tree. The offline package, rendered shared, replay and home suites, playtest harness and 64-document link check passed on main. JDK 25 emitted an LWJGL warning about an unsupported JNI version during rendered tests.

**Next review.** Play the [expedition demo](roadmap.md#stage-g-proposal) in a disposable generator 16 world with matching protocol 20 builds. Check herd handling, production balance, large factories and journal credit after reconnecting. The [settlement decision](adr/0015-settlement.md) remains proposed. Keep this playtest independent of [Stage H](roadmap.md#stage-h-proposal).

**Stage G gardens merged on 2026-12-21.** The owner approved F47–F49, running-world growth and the revised [PR #123](https://github.com/Vimtoooo/cairloam/pull/123). Main at `5c1027c` matched the reviewed tree at `5f10cb0`. The offline build, [garden checks](specs/30-stage-g-gardens.md#pr-123-review-fixes-on-2026-12-21), rendered shared, replay and home suites, playtest harness and 62-document check passed on main. A generator 14 solo save retained its recovery cache when reopened in the previous build after saving on main. The [storage decision](adr/0014-garden-state.md) remains proposed.

**Garden playtest.** In a disposable generator 15 world, try finding dew squash, identifying irrigated soil with reminders enabled and cooking a squash bowl. Assess discovery, readability and food balance. Use matching desktop builds with protocol 20 on current main. See the [Stage G roadmap](roadmap.md#stage-g-proposal).

**Stage F closed on 2026-12-21.** The owner completed the [expedition objectives](roadmap.md#stage-f), verified both [bed collision and cabinet naming fixes](specs/25-stage-e.md) and approved closure. [PR #121](https://github.com/Vimtoooo/cairloam/pull/121) merged at `ca650b3`. Main matched the reviewed tree at `2651f14` and all 60 documents passed link checks.

**Merged on 2026-12-21.** [PR #120](https://github.com/Vimtoooo/cairloam/pull/120) merged at `3e43fb7`. The offline build, solo and shared bed and cabinet checks, desktop UI checks, rendered home suite and 60-document check passed on main. Use matching desktop protocol 16 builds. Old saves load, but older readers reject worlds containing labels over 18 characters. Keep a backup before upgrading.

**Merged.** PR #119 merged at `284a28f`, matching `832a861`. The [scripted expedition and populated camp checks](benchmarks/stage-f-expedition.md), launcher harness and 60-document check passed on main.

**Merged on 2026-12-19.** The owner approved [PR #118](https://github.com/Vimtoooo/cairloam/pull/118). Main at `70b7158` matched `8bd3619`. Only two handoff documents changed. All 59 documents passed link checks on main.

**Merged on 2026-12-19.** The owner approved [compass](https://github.com/Vimtoooo/cairloam/pull/114), [ladders](https://github.com/Vimtoooo/cairloam/pull/115), [shield](https://github.com/Vimtoooo/cairloam/pull/116) and [restoration](https://github.com/Vimtoooo/cairloam/pull/117). They merged in order. Main at `5a94f64` matched the reviewed `203f4d8` tree. The offline package, rendered replay, shared and home suites, playtest harness and 59-document link check passed on main. LWJGL reported existing compatibility warnings. See [trail and restoration](specs/29-trail-and-restoration.md#verification-on-2026-12-19).

**Merged on 2026-12-19.** PR #113 merged at `6a5f59b`. Its tree matched `1a502e0` and 57 documents passed checks.

**Merged on 2026-12-19.** The owner approved [journal tracking](https://github.com/Vimtoooo/cairloam/pull/110), [shopping lists](https://github.com/Vimtoooo/cairloam/pull/111) and [cabinet search](https://github.com/Vimtoooo/cairloam/pull/112). They merged in order. Main at `7c1fc51` exactly matched the reviewed `d5ff0c5` tree. The offline package, PlanningCheck, HomeDesktopCheck join, playtest harness and documentation checks passed on main. LWJGL emitted the existing JNI and deprecated API warnings. See [expedition planning](specs/28-expedition-planning.md). Try the three-window shopping list and reopen a named cabinet after a teammate withdraws clay. Use disposable worlds and matching protocol 11 builds.

**Merged on 2026-12-19.** The owner approved [recovery](https://github.com/Vimtoooo/cairloam/pull/107), [danger cues](https://github.com/Vimtoooo/cairloam/pull/108) and [controls](https://github.com/Vimtoooo/cairloam/pull/109). They merged in order. Main at `c28685c` exactly matched `0743953`. Offline package, Stage F, rendered home, playtest harness and docs checks passed on main. See [survival and accessibility](specs/27-survival-accessibility.md) and the [compatibility proposal](adr/0011-recovery.md). Human playtesting was pending at that merge. Older builds cannot read upgraded food-enabled saves.

**Stage E baseline on 2026-12-19.** The owner approved PRs #96 through #105. They merged in dependency order. Fetched main at `6557a47` exactly matches the reviewed Stage E tree at `367055e`. See [Stage E](specs/25-stage-e.md) and the [compatibility notes](adr/0010-stage-e-state.md#draft-implementation). The owner handles deployment.

**Merged Stage D inventory expansion, 2026-12-16.** The owner approved PRs #87 through #93 and all seven merged in dependency order. Main at `2af76e1` matched the tested `e5ba9be` tree exactly. See [inventory actions and evidence](specs/24-inventory-actions.md). Keep matching desktop builds and use disposable worlds for tests. Older builds cannot reopen solo format 18 or shared 0x434D350F. The [storage proposal](adr/0009-inventory-storage.md) remains proposed.

**Merged Stage D.** The owner approved #76 through #86 on 2026-12-16. All eleven merged in order. The fetched main tree at `b8c70d3` exactly matched the reviewed `ad99159` including [live crafting](specs/23-quality-of-life.md#inventory-follow-up).

**Player checks.** With disposable worlds, try moving seven items, storing three and keeping four using the keyboard and the mouse. In a fresh expedition find a window, follow glass to sand, then return to the same search. Evaluate tooltips while resizing and listen to footsteps and rainfall at different channel levels. Observe discoverability with a new player.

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

## Regression checks

1. Playtest the [merged follow-up](specs/26-survival-hud.md). Check that the player can recognize health, hunger and a worn tool with F3 off. Repeat the [Stage E two-player demo](specs/25-stage-e.md#verification-and-handoff) with fresh saves. Keep the [first-time session](specs/03-ridge-survival.md#first-time-session) separate from guided tests.
2. **F37–F39** cover health recovery, damage and hunger cues, then control remapping and HUD sizing. See [acceptance checks](specs/27-survival-accessibility.md).
3. **F40–F42** add one tracked journal objective, a recipe shopping list and a last-seen cabinet index. Test a three-window target with staged glass and a teammate moving supplies.
4. **F43–F46** add a homeward compass, rope ladders, a timed shield and observatory restoration. Test returning from a cistern without F3 and resuming a shared repair after interruption. See [the roadmap](roadmap.md#stage-f) for individual criteria and demo order.

**Optional follow-up.** Extend the [populated camp measurements](benchmarks/stage-f-expedition.md) during continuous travel and longer live sessions. Keep a first-time player's discoveries and accessibility feedback separate from automated results.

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
