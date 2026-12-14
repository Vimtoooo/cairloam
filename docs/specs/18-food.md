# Food and hunger

On 2026-12-13 the owner selected health loss from hunger. The initial tuning applies to generator 9 expeditions. [State proposal](../adr/0005-expedition-state.md) covers compatibility.

- **FOOD-AC1.** Harvest two alder leaves near X -14, Z 5. Press G with room for food. Eat greens directly from the pack, spending two leaves and restoring two points up to six. A full player or a player with too few leaves spends nothing.
- **FOOD-AC2.** One point drains per 3,600 simulation ticks. At zero, lose one health every 1,800 ticks outside damage immunity. Eating restarts the timer. At zero health return to the meadow with full health and food.
- **FOOD-AC3.** Save one tick before damage, reopen and step. Damage occurs once. In shared play, eat as A, check B and reopen both seats. Each retains its own food, partial timer and pack. Absent seats do not drain.
- **FOOD-AC4.** Start a disposable expedition, complete the ridgeglass route and record food remaining, time to find leaves and any unintended deaths. Keep the first-time discovery goal unchanged. Human balance evidence is pending.

## Verification on 2026-12-13

On Windows with JDK 25 bin first on PATH, run these commands from the root.

```powershell
mvn -o -q -ntp -f prototypes/libgdx/pom.xml package
python prototypes/libgdx/check_shared.py --rendered
python prototypes/libgdx/check_home.py
python prototypes/libgdx/check_replay.py --mesh-order
python scripts/check_docs.py
```

The package, shared rendered sessions, home and mesh replay passed. The final [live host check](../../tests/FoodCheck.java) passed with the shared suite after adding a contested soil break. Each listener received one break and the players earned one block total.

For the optional [desktop smoke test](../../tests/ExpeditionDesktopSmoke.java), run the following after packaging.

```powershell
$cp = "prototypes/libgdx/build/desktop/first-trip-1.0.jar;prototypes/libgdx/build/desktop/dependency/*"
javac --release 21 -cp $cp -d prototypes/libgdx/build tests/ExpeditionDesktopSmoke.java
java --enable-native-access=ALL-UNNAMED -cp "$cp;prototypes/libgdx/build" ExpeditionDesktopSmoke
```

OpenAL initialized on the desktop. The shore and underwater captures showed the rain overlay, swimming guidance and food increasing from 3/6 to 5/6. The two leaves left the belt. Manual listening, physical input feel and survival balance remain unverified.

## Survival feedback

**FOOD-AC5.** With no food left, display seconds until the next hunger check. At one tick remaining show 1s. After the check show 30s. A successful meal clears the warning. A single leaf stays in the pack. In rain show whether the player is sheltered or exposed and keep the food clock identical for both. [FoodCheck](../../tests/FoodCheck.java) and [the exposure check](../../tests/MaterialAudioCheck.java) passed. The 60-second food interval, 30-second starvation interval and two-leaf cost remain unchanged pending FOOD-AC4.
