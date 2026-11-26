# 256 档实心宏瓦片 any-hit 单变量对照

2026-11-25，在 RTX 4060 Laptop GPU 的独占时段先跑 `96eb28e`，再跑由该包派生的 `c09cda0` 诊断变体。变体只对没有水面且细层遮盖掩码为零的 Voxy 宏瓦片设置 Vulkan FORCE_OPAQUE。两次都使用旧调度器、同一测量探针和冻结 OSHACRA 快照的独立副本。包哈希及原始帧区间见各自的 [控制包统计](opaque-control-256/summary.json) 和 [变体统计](opaque-test-256/summary.json)。

在同一机位预热 60 秒，沿 [既定路线](../coverage.md) 飞行 96 秒。原版视距 8、Voxy 半径 256 区块，1920×1080 输出、960×540 内部追踪，1 SPP、最多 4 次反弹。固定正午、晴天、手动曝光、FOV、材质和飞行速度。关闭 FG、VSync、录像、截图、JFR 与逐实例诊断，停止重编译。采集每次真实 Vulkan 提交返回的时间和 VkResult，保留跨越起止点的间隔。PresentMon 未提供独立扫描输出。

## 实际结果

变体没有显示可辨的整机收益。控制组 P95 为 11.821 ms，变体为 12.510 ms，增加 0.690 ms（5.83%）。P99 从 13.750 增至 14.710 ms，增加 0.960 ms（6.98%）。12 个对齐的 8 秒分段中，变体没有一段 P95 更低。去程 P95 为 11.741→12.762 ms，返程为 11.919→12.252 ms。维持 `19a8166` 的复拍安排，诊断变体留在 A 本地分支。[配对差值](delta.json)

- 控制组保留 8,972 个区间，96.061 秒；16.7/33.3 ms 内占 99.498%/99.989%，整卡进程期间峰值为 3,801 MiB。
- 变体保留 8,661 个区间，96.012 秒；16.7/33.3 ms 内占 99.319%/100.000%，整卡进程期间峰值为 3,557 MiB。
- 两轮在路线内均无窗口恢复、失败提交或超过 50 ms 的长帧。起点预热后两版的五个地标均驻留在相同层级，两个近处地标为 L3，三个远处地标为 L4。

每轮有 93 次路线上工作量采样。控制组与变体的 missing 中位数为 745/919，queuedReextract 为 53/53，inFlight 为 32/32。两包均报告 lodRefreshSupported=0；含在途的去重待完成键中位数为 808/994。显卡利用率中位数均为 100%，平均板卡功耗为 63.44/58.95 W。两组运行次序固定，每包只跑一次。此前同一控制包同路线的 P95 为 12.408 ms，同包两轮相差 0.588 ms。本对照支持本轮放弃集成变体；这些数据不足以估计 Vulkan any-hit 阶段本身的耗时变化。[此前控制包数据](../96eb28e-pair1/pair1-new-256/summary.json)

## 原始证据与复现

原始目录为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials\opaque-control-256` 和 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials\opaque-test-256`。本文旁的同名目录各保存完整飞行帧间隔、显卡采样、窗口事件和工作量记录。每段 P95 采用最近秩估计，8 秒小段按相同路线时间对齐。每个小段来自同一次飞行。

1. 在上述工作树按 [基线步骤](../baseline.md) 编译测试探针。在独占显卡时段外，分别以 `python tools/voxy-performance/trial.py prepare <新实例名> --radius 256 --jar <JAR绝对路径>` 建立两个实例。
2. 控制组使用 `D:\biancheng\game\Caustica-fork\build\voxy-integration\caustica-96eb28e.jar`；变体使用 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\opaque-diag\caustica-96eb28e-opaque-only.jar`。
3. 依次执行 `python tools/voxy-performance/trial.py run <实例名>`，每次退出后执行 `python tools/voxy-performance/summarize.py build/voxy-performance/trials/<实例名>`。本轮两次对照的细分统计通过工作树下的 `build/voxy-performance/opaque_compare.py` 重算。
