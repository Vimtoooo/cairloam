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

## Verification on 2026-12-31

Run `mvn -o -q package` and `python -u check_shared.py --rendered` in `prototypes/libgdx` with JDK 25. The package and shared suite passed, including [AgricultureCheck](../../tests/AgricultureCheck.java), the original settlement and garden scenarios, both cooking patterns with duplicate requests, and the rendered reverse-order restart.

The two-seat herd test was added during the shared run and exercised separately against the same package. In the first pen, a hare could move onto the players' soil walkway while the other seat joined, making the fixed aim unreliable. A stone walkway separates the players from the grazing plots. Four consecutive runs passed. Two more passed with the additional check for leading a hare over soil without spending the root.

The rendered home suite (`python -u check_home.py`) and `python check_playtest.py` passed. The root-level `python scripts/check_docs.py` checked 94 documents. The existing LWJGL JNI and Unsafe warnings remain.

The solo seed survey found 44 root-seed patches each on seeds 7, 41027 and 8191. The growth checks use controlled soil and water, without a village grower tending the plots. Physical network conditions, discovery and food balance remain unverified. The timing values need playtesting before deciding whether to extend this care system to more livestock.
