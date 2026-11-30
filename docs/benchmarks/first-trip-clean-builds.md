# Clean package and save compatibility checks

On 2026-11-28, builds A and B came from independent extractions of commit `a6390bf` on one Windows host. Each started with tracked prototype sources and the shared fixture. The Godot 4.5.1 editor imported each project from scratch. Maven 3.9.16 packaged each Java candidate offline with JDK 25.0.5.1 and the existing dependency cache.

| Check | Godot | Java/libGDX |
|---|---|---|
| Two fresh packages build | Passed | Passed |
| Identical package bytes | Passed for the PCK | Failed for the application JAR |
| Save with A, restart with B | Passed on RTX 3050 | Passed on RTX 3050 |
| Save with B, restart with A | Passed on RTX 3050 | Passed on RTX 3050 |

The Godot PCK SHA-256 was `544f3c92036d75a502af3a9d91f014fb5e173fab2ec5c62da2ad6791037f02bf` in both builds. The Java application JAR digests were `63e017ebf89c5d555e3e806ec68c9ad4803c7cdd22d2a08cf6042214194b9303` and `df03dcc9aa28508ef23bad57752fa37794a4ae891d803bbbe3ef84bd6c424bf0`. All 15 ZIP entries had matching names, order and uncompressed bytes. Fourteen entry timestamps differed. All 54 runtime dependency JARs matched by filename and SHA-256.

Each cross-build trip used a fresh save directory. All eight client processes reported RTX 3050. Each restart restored the two edits and player position, and each completed report passed the six coordinate cases and eight inventory checkpoints. These results cover rebuilds of one revision on one machine. Other toolchains, clean-machine installation and save migration across versions require separate evidence.

## Reproduction

1. Extract two copies of `git archive --format=zip a6390bf prototypes/godot prototypes/libgdx tests/fixtures/m1-trip.json` into separate empty directories.
2. In each copy, follow the [Godot import and Windows pack export procedure](../../prototypes/godot/README.md#measure-the-packaged-first-trip). Run `mvn -o -q -ntp -f prototypes/libgdx/pom.xml package` with the pinned dependencies cached.
3. Run `Get-FileHash` on both pairs of packages. Compare Java archive entries by name, bytes and ZIP timestamp, and compare the dependency directories by filename and hash.
4. Use the launch commands in the [Godot runner](../../prototypes/godot/benchmark_frames.py) and [Java runner](../../prototypes/libgdx/benchmark_frames.py). Invoke `run` against A and `reopen` against B with the same report and disposable save. Repeat in the other direction with a fresh save. Check the adapter on each launch. For Godot, append the reopen report's inventory to the original checkpoints as the runner does. Run `python scripts/check_trip.py <report.json>` on all four completed reports.
