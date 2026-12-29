# River expeditions after the first skiff

The owner requested F80 through F84 on 2026-12-28. Keep the [first skiff](37-skiff.md) and the [water rules](35-water.md). Use disposable saves for every scenario.

- **F80-AC1.** Two players claim an empty skiff. Only the first steers. Invite the second aboard and try moving against the pilot. Disconnect the pilot while moving and reconnect in reverse order. The connected passenger inherits control and both positions remain above water and outside the bank.
- **F81-AC1.** Cast from shore and from a stopped skiff. Check a visible float, a dip and a sound at the bite. Reel early, on time, twice, with full inventory and after reconnect. Only a timely catch with space grants one fen fish. Keep the otter trade.
- **F82-AC1.** Find a marked wreck on each of seeds 41027 and 7. Inspect the surface and submerged chest. Check the channel and structures remain intact. Two claims and a restart yield one bell per chest. Earlier worlds retain their terrain.
- **F83-AC1.** Fit a box to an unoccupied rear seat and load one ore stack. A passenger or full cart must block the operation. Transfer at a pier and reconnect. Count the stack across hull, inventory and rail cart.
- **F84-AC1.** Pair two landings on the map. Pilot both ways, verify bearing and one lamp and bell signal per arrival. Reload while moored and remove a landing. Check that the pairing disappears without affecting nearby builds. Verify a craftable bell in an earlier world.

## Play guide

Use matching desktop builds. [Shared travel and landing state](../adr/0019-river-expeditions.md) describes the proposed persistence choices. All five changes together use protocol 37.

1. **Travel together.** Board an empty skiff. In shared play the pilot aims down at the hull and presses Use to open or cancel an invitation. The second player aims at the hull and uses it to join. Crouch by a clear bank to leave. When the pilot leaves, the passenger steers. When both reconnect, the first returning rider can steer.
2. **Fish.** At a bench, place three sticks diagonally from bottom left to top right. Place leaves in the remaining two cells of the right column. Cast at deep water from dry ground or a stationary hull. Reel during the red and white float's dip. The window lasts 75 ticks. The otter pool bites after 60 ticks and other pools after 150 to 240 ticks. The wild seed interaction still works.
3. **Find salvage.** Look for broken posts, amber bands and a red pennant at a bend. Search the water beside the barge. Use the submerged chest for one brass bell, two copper bars and four planks. The deck crates mark the site. The underwater chest holds the reward. In generator 24, two sample chest positions are X -318, Y 7, Z -119 on seed 41027 and X -402, Y 4, Z -241 on seed 7.
4. **Move freight.** Aim at the hull with a storage box, then use a stack of stone, copper or cobalt. Cancel any open invitation first. An empty hand boards the loaded skiff. Build a plank pier next to water, crouch and use a copper bar for rail, then use a box for a cart. Release movement beside the pier, wait for the hull to stop and use the empty cart with an empty hand. On shore, crouch and use an unoccupied hull to reclaim contents, then its box, then the skiff.
5. **Run a ferry.** Use planks on the pier rail to toggle a station. Aim at the station with a brass bell to hang it. At a bench, older rail worlds can make a bell from a copper bar at top center, a middle row of copper bar, amber and copper bar, and a stick at bottom center. Open the map, center on each explored station in turn and press the ferry binding (default F). Keep them at least seven blocks apart. Steer manually using the displayed bearing. Entering within three blocks lights the station lamp for two seconds and rings a fitted bell. Crouch with an empty hand to retrieve the bell before dismantling the station.

## Checks

- [SkiffCheck](../../tests/SkiffCheck.java) covers a stale second claim, invitation, passenger input, disconnection, live rejoin and reverse-order restart. The second rider cannot steer against the pilot.
- [RiverCheck](../../tests/RiverCheck.java) covers early, timely and full-pack reels, casting from the boat, losing the cast while moving and clearing it on reconnect. Seed 41027 and seed 7 each generated six sites. Two clients claimed the same chest and recovered one bell across both packs after restart. A generator 23 fixture kept its original terrain and had no wrecks.
- Freight tests kept 19 copper through a full-cart rejection, transfer and shared restart. A passenger blocked box fitting. Ferry tests linked two stations on the lake, moved both ways and observed one audio dispatch each way and no repeat on reload. Removing one rail retained the plank floor. The recipe succeeded on generator 21.
- [Desktop checks](../../tests/PackDesktopCheck.java) cast with the default Use button, paired stations with the map binding and rendered the wreck. The tests use disposable saves. Automated checks do not establish how easy it is to find the wrecks or judge the volume of a bite or bell. A full two-person journey remains a playtest.

## Verification procedure

On 2026-12-28 the combined branch passed `mvn -o -q -ntp package`, `python check_shared.py --rendered`, `python check_replay.py --rendered`, `python check_home.py` and `python check_playtest.py` from `prototypes/libgdx`. Use JDK 25 and the local native graphics libraries. The rendered shared suite ran before the final mooring and reverse-reconnect changes. Afterwards SkiffCheck and RiverCheck passed directly, including two-client restart checks, and the rendered replay, home and playtest suites passed. The first replay attempt caught a repeated variable name in the map drawing code. Renaming the dot coordinates resolved it. The root `python scripts/check_docs.py` verified links across 75 documents.
