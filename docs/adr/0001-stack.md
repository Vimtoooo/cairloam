# ADR 0001 · Game language and framework

**Proposed, 2026-11-28.** The owner wants performance, feature coverage and consistent game logic. The selection remains open.

Compare two credible stacks using the [M1.2 protocol](../milestone-one-research.md#language-and-framework-decision). Consider an integrated engine and a framework with a custom simulation loop when forming the shortlist. The former may reduce tooling work. The latter may offer more control over scheduling and mesh uploads at the cost of additional integration.

**Failure to anticipate.** A candidate can look fast in an empty scene and still stall when uploading edited sections. Measure the same route and workload in a release build and verify headless replay and save recovery before recommending adoption.

**Open decision R-0001.1.** The owner sets first-release platforms and minimum hardware before benchmarking. Windows desktop is the provisional benchmark environment. Record the dated response here, followed by candidate versions, measurements, trade-offs and the eventual owner decision. Revisit if a required platform changes or the selected stack fails the agreed workload.
