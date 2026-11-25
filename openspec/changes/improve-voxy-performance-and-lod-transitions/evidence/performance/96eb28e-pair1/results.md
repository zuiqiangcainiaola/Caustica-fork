# 96eb28e 首轮大视距实机配对

2026-11-25，128 与 256 档每版各一轮，两档均按 `d97a729 → 96eb28e` 顺序。128 档 P95 上升 3.125%，256 档上升 1.983%。两档均未观察到要求的 10% 降幅。P99 分别上升 5.776%、6.531%。正式验收要求以每版每档至少三次的中位数判定。

统一候选为 `D:\biancheng\game\Caustica-fork\build\voxy-integration\caustica-96eb28e.jar`，SHA-256 为 `6645d0d652bc9111ad01c6791cc329efb3d2fc7b89aadebfdbe1693ab7398a4c`。使用与 [诊断](../baseline.md) 相同的机器、画质、独立存档和飞行路线。手动曝光 EV 0。每次预热 60 秒、飞行 96 秒，全组在计时期间停录屏、停重编译。四次均关闭 JFR、固定机位取图与额外掩码检查，飞行区间都没有窗口恢复、提交错误或超过 50 ms 的间隔。PresentMon 退出码为 1，帧源为真实 Vulkan 提交。

- 128 基线，8,849 个区间，P95/P99 为 11.979/14.021 ms，16.7/33.3 ms 内占 99.571%/99.989%，整卡峰值 3,784 MiB。[统计](pair1-base-128/summary.json)
- 128 候选，8,570 个区间，P95/P99 为 12.354/14.831 ms，预算内占 99.358%/100.000%，峰值 3,997 MiB。[统计](pair1-new-128/summary.json)
- 256 基线，8,674 个区间，P95/P99 为 12.167/13.975 ms，预算内占 99.389%/99.977%，峰值 4,040 MiB。[统计](pair1-base-256/summary.json)
- 256 候选，8,531 个区间，P95/P99 为 12.408/14.888 ms，预算内占 99.414%/100.000%，峰值 3,793 MiB。[统计](pair1-new-256/summary.json)

## 工作量与 GPU

逐秒采样 `missing + reextract` 表示排队等待提取的地形工作。128 档在 44 秒去程的队列中位数由 4 增至 991.5，44 秒返程由 2 增至 847。256 档对应为 5 增至 1,100，1 增至 815。按相同相机位置核对，起点预热后所有指定地标在两版均正常驻留。各轮的 `work.log.gz` 带有队列、inFlight、active、相机坐标和逐点层级。[128 基线](pair1-base-128/route-phases.json) · [128 候选](pair1-new-128/route-phases.json) · [256 基线](pair1-base-256/route-phases.json) · [256 候选](pair1-new-256/route-phases.json)

离线读取冻结存档的 L2 子页标记，按 20 Hz 重放路径，在 247 个不同的量化相机位置比较仍在视距内的完整瓦片计划。起点瓦片计划数 607/746，与客户端一致。128 档的计划变动从 5,317 增至 33,888，256 档从 3,595 增至 32,166。`RtTerrain.syncLodTiles` 遇到计划改变会标脏。队列中可能合并多次更新，几何也可能为空，实机 BLAS 构建次数须独立采样。重放脚本为工作树下的 `build/voxy-performance/plan_churn.py`。[重放计数](plan-churn.json)

四轮飞行的整卡利用率中位数均为 100%。128 基线/候选各有 97.3%/96.8% 的采样达到 95% 使用率，256 档对应为 97.9%/98.9%。单靠这个计数无法拆分光线遍历、DLSS 和加速结构构建耗时；JFR 同时表明基线有实质性的页解码 CPU 开销。CPU 页分配下降的独立实验已有结果，整机首轮尚无帧耗时收益。[页解码对照](../page-audit.txt)

## 实心宏瓦片的受控诊断

诊断提交为 `c09cda0`，对照包为未经修改的 `96eb28e`。只有无水面且当前 fineMask 全零的 Voxy 宏瓦片才设置 Vulkan 实例 FORCE_OPAQUE 标志。细层遮盖从无到有或从有到无时重写对应 TLAS 实例；含水面和部分遮盖的宏瓦片继续执行 any-hit。实体实例沿用其构造方法的默认标志。

本地诊断包为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\opaque-diag\caustica-96eb28e-opaque-only.jar`，SHA-256 为 `1a16fdf27ec0b7620808217bd1acfe7343758e1d09ff31c3b272c5fb7ea66cb2`。从统一包派生，361 项 CRC 验证通过，且仅 10 个直接涉及改动的类字节码发生变化。对实装 JAR 使用 JUnit Platform 跑 84 项测试，全部通过。新增用例覆盖干宏瓦片、含水的混合网格、普通细层网格及掩码往返。[JUnit 输出](opaque-junit.txt)

实机对照预置为 `opaque-control-256` 与 `opaque-test-256`，设置同首轮。另备 `opaque-audit-256`，逐次检查实际提交的实例标志与驻留几何是否一致并抓取机位图。该检查有额外开销，单独运行。待下一独占时段确认帧耗时、实际受益瓦片及画面。

## 复现与原始文件

工作树为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork`。在该目录执行以下命令，每次使用全新的实例名。128 和 256 分别运行，候选添加 `--jar D:/biancheng/game/Caustica-fork/build/voxy-integration/caustica-96eb28e.jar`。

1. `python tools/voxy-performance/trial.py prepare <实例名> --radius 128`
2. `python tools/voxy-performance/trial.py run <实例名>`
3. `python tools/voxy-performance/summarize.py build/voxy-performance/trials/<实例名>`

全程日志、配置、原始提交和独立副本在 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials\pair1-{base,new}-{128,256}`。本文旁四个同名目录保留全部飞行区间、显卡采样、窗口事件、地标队列及统计。下一阶段 256 档长跑可用 `--laps 7`，编译后的探针在每圈回到精确起点时记录 LAP 和工作量，随后 `python tools/voxy-performance/laps.py <实例目录>` 可提取各圈同机位状态和最近的显存采样。
