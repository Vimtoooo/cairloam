# Quarry expeditions

The owner approved the six [roadmap features](../roadmap.md#quarry-expeditions) for implementation together. Use disposable worlds and matching desktop clients. Run MiningCheck through `python prototypes/libgdx/check_shared.py --rendered`.

## F73 · Survey maps

F73-AC1. Offer a smith one amber in daylight. Both players see the southern settlement and an eastward survey trail. Approach the quarry stair to mark its exact entrance. Repeat visits and reloading must preserve the discovery without charging another amber. A closed shop does not take payment.

## F74 · Cave habitats

F74-AC1. In generator 21 follow the copper stripe east from the quarry. The pale gallery has shallow water beside a dry path. Mine the illuminated cobalt seam and reopen the world. The excavation must remain empty. Generator 20 keeps its original rock.

## F75 · Freight carts

F75-AC1. Crouch and use a copper bar on a clear floor for rails, then use a box for a cart. Use ore to load, an empty hand to push along your facing direction, or crouch empty to recover cargo, cart and track in order. A cart climbs one block per step. Place a hopper over storage as the final rail support. A full destination retains cargo. Reopen during unloading and count items once.

## F76 · Switches and gates

F76-AC1. Use a torch on a rail to set a turnout along your facing direction. Repeat to reset. Use planks to toggle an arrival plate. When a cart reaches it, the station lamp lights and adjacent doors open. Empty rails release doors only when both players are clear. Save before arrival and verify the route, cargo and signal on reload.

## F77 · Smithing choices

F77-AC1. At a daytime smith, select a copper pick and bring one cobalt bar. Stand for 192 uses or crouch for faster mining with 128 uses. Preserve wear and prevent repeat upgrades. Compare stone times, sharpen with shale, transfer through a cabinet and verify the recipient gets the same improved tool.

## F78 · Settlement projects

F78-AC1. Give a daytime grower six planks, two stone and one copper bar across either seat. On the final delivery lay a lit loading deck on a clear village lane. Try the opposite lane if occupied. Reject payment when both are obstructed. Residents meet on the deck and a second delivery cannot build it twice.

## Combined playtest

Use a disposable generator 21 world and matching protocol 29 desktop clients. Existing worlds retain their terrain. The survey works in older worlds with quarries. New galleries, tracks and village projects use generator 21. The gallery uses glazed tile for pale stone and cobalt lamps for luminous inclusions.

1. Open the map after the amber trade. Check the journal for directions. Follow the east road from the southern village. On the stairs, verify that a second player can trigger the shared marker.
2. Pick a clear, solid surface with two blocks of headroom. Crouch and use one copper bar per rail. Facing determines the rail orientation. Use a box on one rail and load a single stack of stone, copper or cobalt. Push with an empty hand. Each step can climb or descend one block.
3. Use a torch on the junction while facing the exit. Use planks on the receiving rail to toggle the station plate. These controls keep the selected item. The plate drives its own indicator and doors beside it. Keep the area above a hopper clear for its rail. Check arrival, transfer to storage below, a full destination, and retrieval with a crouched empty hand.
4. Bring a copper pick with visible wear to a smith. Compare the two upgrades on stone. A braced pick takes 500 ms and a swift pick takes 250 ms. Sharpen before breakage. Use shared storage to pass the pick to the other player.
5. Give the grower planks and stone in any order, then pay one copper bar. Look for the lit three-by-three deck between the houses or across the square. Watch both residents meet there at 13 or 18 game hours. Test both sites with player construction in the way.

## Verification scope

[MiningCheck](../../tests/MiningCheck.java) checks the stairs and gallery on seeds 7 and 41027, shared discovery, persistent excavation, two-seat host restarts, a full cabinet, saved junction state, blocked gate closure, the last rail disappearing and returning, both smith upgrades, and dock contributions. The dock test uses two inventories against the same simulation and sequential final payments. The freight restart test uses two connected desktop clients. The existing rendered suites exercise general rendering and multiplayer recovery. Visual alignment, balance and the entire trip under live two-player input still need a hands-on playtest.

## Combined results

On the F78 branch, the JDK 25 offline package and focused MiningCheck passed. From the desktop prototype directory, `python check_shared.py --rendered`, `python check_replay.py --rendered` and `python check_home.py` each exited successfully after the empty-track correction. So did `python check_playtest.py` and the repository check `python scripts/check_docs.py`. LWJGL reported JNI compatibility and deprecated memory access warnings. No installed game or live save was used.

## Verification on main

The owner approved PRs #138 through #143. The ordered merge commits were `26852ae`, `f986723`, `b812c1b`, `341396d`, `647cdc2` and `258d062`. Each tree matched its reviewed second parent. The final tree matched `eaa0fb0`.

On main at `258d062`, run `mvn -o -q -ntp package` under JDK 25 from the desktop prototype directory followed by `python check_shared.py --rendered`, `python check_replay.py --rendered`, `python check_home.py` and `python check_playtest.py`. Run `python scripts/check_docs.py` from the repository root. All exited successfully, including the two-seat restart, rendered rejoin, inventory, expedition and settings checks. The documentation check covered 68 documents. LWJGL still warned about JNI compatibility and deprecated memory access.
