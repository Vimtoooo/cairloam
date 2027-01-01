# Agriculture & Husbandry

The owner opened this expansion on 2026-12-31. This first playable route connects [garden irrigation](30-stage-g-gardens.md), [reed hare breeding](31-settlement.md) and campfire cooking. The timing and recipe below are initial tuning choices for playtesting. Use disposable generator 30 expeditions and matching builds. Earlier generators keep their rules.

## Grain fields

**AH1-AC1.** Plant wild seeds on two clear soil plots. Connect one to same-level water across at most four steps of open soil. Aim at each plot with reminders on. Irrigated grain should ripen after 3,600 active ticks and dry grain after 5,400. The crosshair and plant must agree on ripeness. Five steps do not qualify.

**AH1-AC2.** Cut a channel across a section boundary, then block the connection and reload. Preserve earned growth. While connected, subtract one extra tick from the existing grain deadline on every even meadow tick. Dry plots keep their deadline. Refuse early and duplicate harvests. A ripe harvest gives one grain and one seed as before.

## Herd care

**AH2-AC1.** On seed 7 look for hill-root seed at (81, 21, 94). Plant it in clear soil and harvest the mature crop. Tame two reed hares with grain. Lead them with a hill root and use it on one adult. Its pairing window lasts 60 active seconds, twice the grain window. Check the countdown after a save and reload. Within five blocks feed its mate either grain or a root. Expect one tame young hare and both parents resting for one minute.

**AH2-AC2.** A root cannot tame a wild hare. Reject a second feed to the same waiting adult, a young or resting animal, and a birth with no open soil. Preserve the held food on rejection. A full minute after the first root, feeding a different adult starts a new window.

**AH2-AC3.** With one tame adult in front of each seat, use a hill root twice from seat one. Restart and use grain twice from seat two. Restart again. Both players must see exactly one young hare. Each player spent one item.

## Campfire cooking

**AH3-AC1.** At a campfire put grain to the left of a hill root. The alternative Garden stew recipe produces one bowl restoring four food. Keep the marsh bean recipe available. A workbench, missing ingredient, full destination or older generator must reject the alternative without charging.

**AH3-AC2.** Cook once per seat, repeat the first intent, restart the host and join in reverse order. Expect one Garden stew and one remaining portion of each ingredient per seat.

## Mixed farming

The owner requested livestock, crops and farm mechanics after approving AH1–AH3. Species, recipes, limits and timings below are initial playtest choices. See the [farm state proposal](../adr/0027-farms.md) before opening older saves.

**AH4-AC1 · Seed stock.** In generator 30 combine grain and wild seed horizontally by hand for two Sun maize cobs. Combine wild seed and meadow blossom for two Red clover cuttings. Use either on clear soil. Harvest three units from a ripe plot, keeping one to replant. Early harvest and insufficient space preserve the crop. Check water, seasons, harvest filters and three growth stages.

**AH5-AC1 · Soil care.** Stack two leaves vertically by hand for compost. Use it on a growing plant for up to 900 ticks of dry growth. Preserve the adjusted deadline on reload. Bare soil and mature crops must not consume compost.

**AH6-AC1 · Livestock.** In the first village hold maize to lead Copper hens or clover to lead Belted cows. Feed an adult and wait 60 active seconds for an egg or milk. Use again to collect one item. Wrong food, early collection and a full pack preserve costs and output. Compare both seats after restarting.

**AH7-AC1 · Breeding.** Feed a second adult of the same species within five blocks and 30 active seconds. One chick or calf appears on nearby clear soil. Both parents keep producing. Young follow feed and mature in 120 active seconds. Pairing cannot cross species, overlap a player or consume the second feed when birth space is blocked. At eight animals per species, adults still produce food.

**AH8-AC1 · Farm supper.** Place maize, egg and milk across one campfire row. Cook one Hearth pie restoring five food. Preserve ingredients without a fire or room for the result. Repeat a shared request and check inventory on restart.

### Playtest route on seed 41027

Start a new generator 30 expedition in the first seat. Look for wild seed on soil at `(-16, 7, 15)`, `(-12, 6, 14)` and `(-2, 6, 11)`. Plant one for grain and keep two for planting stock. Harvest meadow blossom from `(26, 9, 110)`. Make both crops, then plant and harvest before feeding so there is enough to replant. At the village centered on `(-60, 22, -69)`, look for hens near `(-68, 23, -75)` and cows near `(-52, 23, -75)`. Hold the appropriate crop to lead each pair onto open soil. Reserve one maize for the campfire.

A disposable world probe checked the starting cells and collected the blossom. Walking the route and assessing food balance with two people remain playtest tasks.

## Mixed farming verification on 2027-01-01

In `prototypes/libgdx` with JDK 25, `mvn -o -q package` and `python -u check_shared.py --rendered` passed. [AgricultureCheck](../../tests/AgricultureCheck.java) covered irrigation, saved compost progress, harvest overflow, wrong feed, blocked birth, maturation and two players collecting the same egg across restart. A separate rerun against the package also checked cross-species isolation, expiration and production at the herd limit. The controls regression caught a recipe that used soil. Stacking two leaves keeps soil available for building.

The [shared cooking check](../../prototypes/libgdx/check_shared.py) now exercises squash, grain and pie at a campfire with repeated requests and compares both complete packs after restarting the host. All three passed.

For migration, compile main at `7517b27` separately. Create disposable generator 30 solo and two-seat worlds with five woven panels, four hill roots in the guest pack and the wool timer set to 7000. Open copies on the branch. Both kept the stored quantities and timer and gained four starter animals. This tests the previous catalog width and absent herd flag. Downgrading a rewritten world is unverified.

With `JAVA_HOME` pointing at JDK 25, `python -u check_replay.py --rendered --jdk $env:JAVA_HOME`, `python -u check_home.py` and `python check_playtest.py` passed. The gallery distinguished 34 skins. Existing LWJGL JNI and Unsafe warnings remain. The root check `python scripts/check_docs.py` verified 95 documents. Physical network conditions remain untested.

## Verification on 2026-12-31

Run `mvn -o -q package` and `python -u check_shared.py --rendered` in `prototypes/libgdx` with JDK 25. The package and shared suite passed, including [AgricultureCheck](../../tests/AgricultureCheck.java), the original settlement and garden scenarios, both cooking patterns with duplicate requests, and the rendered reverse-order restart.

The two-seat herd test was added during the shared run and exercised separately against the same package. In the first pen, a hare could move onto the players' soil walkway while the other seat joined, making the fixed aim unreliable. A stone walkway separates the players from the grazing plots. Four consecutive runs passed. Two more passed with the additional check for leading a hare over soil without spending the root.

The rendered home suite (`python -u check_home.py`) and `python check_playtest.py` passed. The root-level `python scripts/check_docs.py` checked 94 documents. The existing LWJGL JNI and Unsafe warnings remain.

The solo seed survey found 44 root-seed patches each on seeds 7, 41027 and 8191. The growth checks use controlled soil and water, without a village grower tending the plots. Physical network conditions, discovery and food balance remain unverified. The timing values need playtesting before deciding whether to extend this care system to more livestock.
