# ADR 0001 · Game language and framework

**Accepted, 2026-11-29.** The owner selected Java and libGDX for Cairloam. The Windows client will use libGDX and share its Java world model with the headless simulation. The original proposal dates to 2026-11-28.

Shortlist for the shared trip: Godot with GDScript uses [ArrayMesh](https://docs.godotengine.org/en/stable/tutorials/3d/procedural_geometry/arraymesh.html) to turn section geometry into engine-managed meshes. Java with libGDX uses its [Mesh API](https://libgdx.com/wiki/graphics/opengl-utils/meshes) with application-controlled upload and draw scheduling. Compare implementation effort and measured stalls using the [M1.2 protocol](../milestone-one-research.md#language-and-framework-decision).

**Failure to anticipate.** A candidate can look fast in an empty scene and still stall when uploading edited sections. Measure the same route and workload in a release build and verify headless replay and save recovery before recommending adoption.

**Target confirmed by the owner, 2026-11-28 (R-0001.1).** First release targets Windows desktop with Intel Iris Xe as minimum graphics and the RTX 3050 Laptop GPU for comparison. Proposed benchmark goal: 60 FPS at 1280 × 720. Record the active adapter and driver for every run. Team language preferences and distribution constraints have not been specified. Pin candidate versions for the spikes; the production stack decision awaits release-build evidence.

**Qualification scope revised by the owner, 2026-11-28 (R-0001.2).** Continue Windows client testing on the dedicated GPU. Use the verified RTX 3050 Laptop GPU as the current test adapter and set aside Iris Xe qualification and analysis. This supersedes the Iris Xe gate in R-0001.1 for this evaluation. Production stack selection and any broader minimum-hardware claim remain open.

**Recommendation, 2026-11-29 (proposed).** Adopt Java/libGDX for the Windows dedicated-GPU client and use the same Java world model for headless simulation. The owner identified no team language preference or additional Windows distribution constraint. The [full M1.2 review](../benchmarks/m12-stack-review.md) scores Java 3.90 and Godot 3.50 under the proposed weights. Java reduced frame stalls and edit latency. Godot used less memory and offered more integrated engine facilities. Java adoption carries responsibility for collision, full asynchronous mesh integration and a reproducible runtime bundle. Revisit if representative streaming performance converges after asynchronous meshing or priorities shift toward integrated tooling.
