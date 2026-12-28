# Everyday controls and combat

**Original proposal, 2026-12-22.** The owner requested fewer dedicated controls, health-bearing mobs, physical drops and selectable tools. The table records the original design. The implementation notes below describe the settings and save migration merged on main. See the [roadmap](../roadmap.md), [current bindings](../../prototypes/libgdx/Bind.java), [inventory rules](26-survival-hud.md) and [frontier interactions](32-frontier.md).

## F68 · Two actions and one hotbar

The player should be able to finish a first expedition knowing movement, primary action, use, pack and the hotbar. Display the active binding and verb for the nearest visible target. Keep keyboard alternatives and existing remapping available.

| Current action | Proposed default | Reason and exceptions |
|---|---|---|
| Mine and H hunt | Left click attacks a creature. Hold to mine a block. | One aim ray chooses the first eligible target. A swing that misses or hits an animal cannot also mine behind it. |
| H trade, feed, shear, fish, use a sluice, load cargo | Right click uses the target with the selected item. | Show the offer or cost up front. Crouch plus use still unloads the yak. Invalid input preserves the stack. |
| G eat, V guard | Hold right click with food or a shield selected. | An edible item takes priority in open air. A shield blocks within its guard window. A full player spends nothing. |
| Place, open, bind bed, B restore | Right click on a block or repair point. | Interact before placing. Crouch to place against a container. Preview the repair cost and require a deliberate use. |
| T cycle tools, U make pick | Equip from slots 1–9 or the wheel. Craft tools from recipes. | The selected item alone supplies its tool benefits. Keep U for ingredient uses inside inventory. |
| F collect, Q drop | Nearby loose items enter available slots. Q drops one, Ctrl+Q a stack. | Keep intentional use for private graves and containers. Reject full-pack pickup without destroying anything. |
| E pack, C craft | E opens inventory and basic crafting together. Use a bench for the larger grid. | Keep recipe search, pinned ingredients and drag operations. C can remain an optional shortcut. |
| Movement and menus | WASD, Space, Shift, Ctrl, Escape, M and J stay available. | Keep sprint, crouch, jump, map and journal distinctly accessible. Keep F3 and F5 optional. Preserve map-only and inventory-only bindings in their contexts. |

**F68-AC4.** Hold primary in empty space, aim at a reachable block, look away briefly and return without releasing. In solo and shared play, contact starts automatically on each acquisition. Cracks clear on a miss and the full mining time starts again even on the same block. Breaking a block does not end the hold. Release in air, change slots or open a menu and confirm that aiming again cannot mine without another press. The attack rule below still applies.

**F68-AC1.** Aim past a hare at stone, start an attack and move the crosshair onto the wall. Only one swing occurs. Release and press again to start mining. Changing slot, losing focus, opening a menu or moving out of reach cancels held progress. Closing a menu must wait for button release.

**F68-AC2.** Aim at a grower with grain selected, then at a cabinet and then at empty air with food selected. Verify the prompt and effect agree for each. Delayed replies, a replaced target or an unaffordable offer cannot fall through to placement, consumption or a different target. Right click never attacks villagers or tame animals. Left click can damage both.

## F69 · Creature health, damage and drops

Give each living actor a stable world identity, maximum and current HP, a brief hit cooldown and one death transition. Proposed starting values are 4 HP for a hare, 8 for a ram and 12 for a sentinel. Try 1 point per bare-handed hit, 3 for a spear, 4 for a sword and 3 per bow shot. Keep reach, ammunition, shield direction and sentinel vulnerability. The server validates target identity, range, line of sight, held stack, tick and action sequence. Give readable hit and remaining-health feedback without requiring sound or flashes.

**F69-AC1.** Attack a wild hare with a spear. It flees at 1 HP. Reload while wounded and finish the hunt. One raw meat pickup appears at a reachable position near the death. Only the final blow triggers loot and the respawn timer. A kill may leave no food for species without a food drop. Keep nonlethal shearing and feeding available through use.

**F69-AC2.** Two players deliver the final hit at once. Replay both intents, disconnect and restart in reverse order. Exactly one death and one drop exist. A full pack leaves the pickup in the world. A partial pickup decrements only the accepted quantity. Persist outstanding loot and prevent duplication across an interrupted save. Convert legacy dropped meat once. Protect loaded panniers and decide ownership before enabling any damage to pack animals.

## F70 · Tools as individual items

Craft, carry, store, transfer, drop and repair tools as nonstacking inventory items. Keep condition per instance. The hotbar is the first nine inventory slots. Display remaining durability on the selected item and in its tooltip. Empty hand uses hand speed and harvest eligibility. A separate shield slot is optional. Never auto-equip the strongest tool.

**F70-AC1.** Carry two picks with different wear. Mine soil by hand and place blocks, then cancel a mining attempt. Neither pick changes. Select the worn pick and complete one eligible stone break. Only that pick loses one use. Reject stale or repeated breaks. The final use awards the valid drop once and leaves the slot empty.

**F70-AC2.** Move the worn pick through hotbar, cabinet, another player's inventory and a recovery cache. Preserve condition through every save, disconnect and repair. A legacy save converts each owned tool exactly once, preserving remaining uses and previous selection where possible. A full inventory must preserve surplus tools in an accessible recovery store. Preserve a backup and reject unsupported downgrades before writing.

## F71 · Migration and usability checks

**F71-AC1.** Load a customized profile. Preserve unrelated mappings, distinguish identical keys used in different contexts, flag collisions and offer a reversible classic preset. Update hints, tutorials, recipe screens, controller equivalents where supported, and solo and shared input handling together. Test left-handed remapping and hold or toggle alternatives.

**F71-AC2.** Run a fresh solo and two-seat trip using only movement, hotbar, primary, use and pack. Craft and equip a pick, mine, hunt, recover food, eat, trade and place a block. Repeat with audio muted, reduced motion and remapped actions. Record accidental attacks, unwanted wear and occasions requiring an unexplained shortcut.

Suggested delivery order is shared target selection and prompts, creature HP and loot, per-item tools, then default mapping migration. Keep existing shortcuts available during the transition. The owner chose damage to all creatures, configurable PvP, destruction on the final use and an offhand for shields, torches and food.

## F68 · Contextual actions

F68-AC3. With a hare between player and wall, press attack and hold as it moves. The wall stays intact until a new press. ControlsCheck passed after the offline package build. Legacy shortcuts remain during migration.

## F69 · Health and shared combat

F69-AC3. Toggle Player vs player on the host. With PvP disabled a hit does nothing. When enabled an aimed hit damages the partner once during the grace window. Protocol 26 carries optional wounds and loot. ControlsCheck and FrontierCheck passed on JDK 25 including reload, full packs and cooldown rejection. The original H interaction remains until F71. Aimed tests also defeat the ridge grazer and both night patrols. Their death timers suspend contact, targeting and rendering together.

## F70 · Hotbar tools and offhand

F70-AC3. In a camp or newer expedition, put a torch stack, food or a shield into the offhand through inventory. A valid placement spends one torch. A full hunger meter spends no food. A directional block costs one shield use. Tools carry remaining uses in indivisible slot tokens. The first conversion of owned gear preserves a .before-tools backup. Legacy depleted tools get one last use so the player can repair them. Full packs send surplus gear to a recovery cache. ControlsCheck and FrontierCheck passed with protocol 27. Older pre-camp generators retain legacy equipment.

## F71 · Controls and profiles

F71-AC3. Verify default hunt and tool shortcuts are inactive, ingredient uses still works and swapped keyboard actions and mouse handedness survive profile reload. ControlsCheck passed. FrontierCheck and StageBCheck now send explicit attack and use requests. The two-seat fixture uses a spear within reach of a wounded hare and checks for one physical drop after restart.

## F72 · Hand crafting and wood recipes

F72-AC1. In a world with trees, split two Alder logs by hand for four planks. A two by two square yields one Field bench. The Timber box now uses four planks around a hollow center at the bench. A Storage box needs two planks and masonry. At F72 torches used amber above a plank. [V-AC3](36-variety.md) replaces that handle with a stick. Soil alone must fail without spending inputs. Generators before 7 retain original recipes because they lack trees. The current game has one wood species and a common plank material. ControlsCheck passed the wood, bench, pick, stone, aimed hunt, pickup and meal sequence. The rendered home and replay suites passed.

## Combined verification

### How to play

Left-click to attack or hold to mine. Right-click to interact with a target, use the selected item or use the offhand. Equip the offhand from the pack. Use the wheel or 1–9 to select a tool. Keep an eye on the durability bar and repair the tool before the final use. Crouch with glazed tile and use it near the observatory to restore it. F still recovers a private grave. Keyboard settings offer classic shortcuts and a mouse button swap. PvP starts disabled. The host can change it in world rules.

The game still uses the existing food action and timed shield window. A successful hit, placement or meal must spend its cost only once. Combat loot uses proximity pickup. The solo drop command still uses the original collection prompts for ordinary materials.

### Evidence

Use disposable saves and JDK 25. Run from the repository root.

- Build with `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package`.
- Run `python prototypes/libgdx/check_shared.py --rendered`. The suite compiles [ControlsCheck](../../tests/ControlsCheck.java), [FrontierCheck](../../tests/FrontierCheck.java) and the two-client fixtures. The focused checks passed for wounded reload, cooldowns, full packs, duplicate death, directional blocking, offhand food and torch costs, repairs, overflow recovery, a byte-identical migration backup and player transfers. A separate run of ControlsCheck also verified PvP off and on with two connected clients and a host restart.
- Run `python prototypes/libgdx/check_replay.py --rendered` and `python prototypes/libgdx/check_home.py`. Both passed after updating the fixtures to select individual tools, craft the first bench from planks and keep a pick in the hotbar while placing the marker.
- Run `python prototypes/libgdx/check_playtest.py` and `python scripts/check_docs.py`. Both passed. The playtest script checks the harness. Human assessment of targeting, timing and balance remains open.

The graphics runtime reports a JNI compatibility warning and a deprecated memory access warning. No installed game or personal save is needed.

## Verification on main

The owner approved PRs #133 through #137. Each merge matched its second parent exactly. In order the merge commits were `ef708a3`, `12fc914`, `903ba7c`, `9d8ce4d` and `871cacd`. The final tree matched the tested head `1d866ad`.

On main at `871cacd`, the offline JDK 25 package and every command in [Evidence](#evidence) exited successfully. The shared suite ran ControlsCheck including the two-client PvP restart case. The rendered runs verified the seeded expedition, storage transfers, marker crafting, live rejoin and reverse-order restart. The link checker covered 67 documents. The JNI and deprecated memory warnings remained. These automated checks leave combat feel, balance and usability for human playtesting.

## Held mining follow-up

F68-AC4 separates a held primary button from timed contact with one block. Both desktop clients now clear the Dig target on an empty ray while keeping the existing PlayActions hold. Shared play sends a frame without a mining target, so the host also clears progress. Release, a creature interaction, changing slots and opening a menu still end the hold.

Before the fix, the new [ControlsCheck](../../tests/ControlsCheck.java) failed with `lost held input over air` when a connected player looked up. After the fix the same client acquired the ground again from zero progress and the host broke the block without another press. The local check also covers starting in air, a 50 ms break in contact, release in air and the gap after breaking a block.

The JDK 25 offline package, ControlsCheck and the [full suite](34-quarry.md#verification-on-main) passed again on the fix branch. LWJGL warnings persisted. Automated checks used disposable worlds and simulated inputs. Physical mouse feel remains unverified.

The owner approved [PR #144](https://github.com/Vimtoooo/cairloam/pull/144). The merge on main at `0f83c8f` matched the reviewed tree `f5fdddc`. The [full suite](34-quarry.md#verification-on-main) passed on that merge, including both held-mining cases in ControlsCheck, rendered replay, live rejoin and two-window recovery. All 68 documents passed the link check. The same LWJGL warnings remained. The playtest harness passed, with physical mouse feel still open for hands-on assessment.
