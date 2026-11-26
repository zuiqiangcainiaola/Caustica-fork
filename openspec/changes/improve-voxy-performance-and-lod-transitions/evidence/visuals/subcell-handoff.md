# Recorded fine-to-macro handoff at the tower windows

The native 1c21512 run shows a whole stack of windows changing across frames 1055/1056 and 1308/1309. B product commit 4828338 lets a recorded model and its published macro replacement exchange individual occupied 4-block cells. Commit a673850 supplies two emitter test points with different outgoing thresholds. Probe commit 700f012 records the published owner at individual pane positions and the resident geometry counts on the stationary diagnostic.

## Offline verification

From `D:/biancheng/game/Caustica-test-outputs/worktrees/B` run `& D:/biancheng/game/Caustica-test-outputs/B-subcell-cpu/check.ps1`. Compilation uses the archived 1c21512 classes, JDK 25.0.2 and the local Slang toolchain. The script builds the changed Java sources, runs the 21 focused JUnit cases, compiles and validates the actual any-hit stage for Vulkan, and runs the production Slang ownership function as compiled CPU code against Java. All 6,144 paired samples from 96 camera positions in the real pane section selected exactly one owner and matched Java. The two tested surfaces sample the same occupied spatial position. Surfaces at displaced positions require rendered-image checks.

Using 1c21512's captured native camera trajectory for the section containing `(-27658,152,36323)`, Java selected 15 distinct counts of fine-owned facade cells out of 16. The old outgoing path traversed the full-to-zero range between frames 885 and 994. This replay assumes both representations are published. The rendered transition also depends on the actual BLAS upload and publication time.

Full output, binary oracle, Slang result and compiled probe are under `D:/biancheng/game/Caustica-test-outputs/B-subcell-cpu/`. See `tests.log`, `java-owners.bin`, `world.rahit.spv` and `probe/visualflight.jar`.

## Geometry and measurements

For vanilla view 8 the actual cell-centre threshold spans 144 to 179 horizontal blocks in the Chebyshev metric. Only recorded L0 models with a published, unclipped macro partner prepare the any-hit layout. Outgoing section centres qualify from 132 blocks, incoming mixed centres return to the original buckets below 128. At the far edge the fine model stays eligible through 191 blocks. Native sections and ordinary recorded interiors keep their original opaque, cutout, glass and water geometry buckets and OMM eligibility. Uploaded mixed geometry retains the original vertex, index, UV, normal and material data in one BLAS. Moving between the subcells of an already published pair does not upload a new mesh. Newly available and departing partners patch the existing 32-byte section entries. Complete fine coverage and partial cell coverage occupy distinct masks.

The non-timed `mosaic-near-cell-settle` probe records section and triangle counts at the stationary camera holds for native, ordinary recorded L0, transient L0, coarse fallback and macro BLASes. This distinguishes the active apron from early/late rebuilds and the fully covered macro population. Real counts, resolution-specific visual differences and GPU-time cost await the unified build.

## Capture inputs

The two independent instances `a1-subcell-terrain-native` and `a1-subcell-terrain-rr` are under `D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/`. All 814 frozen world files in each match their source ZIP CRC. `subcell-preflight.json` records the frozen archive and installed probe digests. Install the unified product before launch and record its identity in each instance.

The queue `subcell-queues/terrain/order.json` contains the original tower/bridge path, a tower replay holding at Z 36484.5 on each leg for 110 ticks, and separate oblique window and water passes. The hold targets 14 actual window-pane positions in one section. At view 8, verify the same stair of window bays on the outgoing and incoming paths against 1c21512, stationary geometry for five wall-clock seconds, and the absence of paired surfaces or holes at the waterline and oblique window frame. Use `suite.py run` with the queue directory, `terrain=INSTANCE` and `--probe D:/biancheng/game/Caustica-test-outputs/B-subcell-cpu/probe/visualflight.jar`. Main-target PNGs and monotonic timestamps are retained for the VFR film.
