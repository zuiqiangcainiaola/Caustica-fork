# 256 区块天空光学单变量诊断

2026-11-26，RTX 4060 Laptop，按二次式、控制、光学深度表的顺序各跑一轮。三次都是 `19a8166` 加 `42dc7da` 的主射线优化与相同的 Vulkan 时间戳探针。源包目录为 `D:\biancheng\game\Caustica-fork\build\voxy-integration\sky-optics`。独立实例分别为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials` 下的 `sky-optics-quadratic-256`、`sky-optics-control-256`、`sky-optics-solar-table-256`。冻结 OSHACRA 快照、60 秒预热、96 秒路线、256 档、960×540 内部追踪与 1920×1080 输出、1 SPP、4 次反弹完全相同。三次均关闭截图和 JFR，所有包在启动前准备完毕。

## 同程实测

- **控制**采到 214 个 GPU 样本、10,267 个帧间隔。主射线、间接光追、DLSS-RR、合成全段中位数分别为 1.1295、4.4104、3.2056、9.2275 ms。整帧 P95 为 10.2441 ms，P99 为 10.9682 ms。GPU 图形时钟中位数 2100 MHz，平均功耗 76.53 W，温度中位数 86.38°C，Java 平均占用相当于 2.28 个逻辑核。[控制全段和队列](quadratic/sky-optics-control-256/summary.json)
- **二次式**采到 215 个 GPU 样本、10,318 个帧间隔。保持 16×8 中点采样，对正仰角太阳光路展开距离平方。四段中位数为 1.1465、4.4266、3.1734、9.1493 ms。整帧 P95 为 10.2143 ms，P99 为 10.8419 ms。间接阶段中位数比控制慢 0.0162 ms，12 个对应时段中仅 5 段更快。GPU 时钟中位数 2130 MHz、平均功耗 77.50 W。此次未测出目标阶段收益。[二次式配对原值](quadratic/comparison.json)
- **256² 光学深度表**采到 217 个 GPU 样本、10,423 个帧间隔。该包在正仰角光路上按表插值，近平线和阴影路径保留原积分。四段中位数为 1.1223、4.3660、3.1588、9.1117 ms。整帧 P95 为 10.0292 ms（−2.10%），P99 为 10.6440 ms。间接阶段中位数降低 0.0445 ms，P95 从 5.0743 降至 4.8823 ms，12 个对应时段有 8 段更快。同期 DLSS-RR 的中位数也降低 0.0468 ms，GPU 时钟中位数为 2115 MHz、平均功耗 76.96 W。频率和其他阶段的变化限制了这轮对整帧差值的归因。若继续考虑该方案，需反序配对和同机位画面对照。[光学深度表配对原值](solar-table/comparison.json)

三次路线内 GPU 利用率中位数均为 100%，所有成功提交连续，均无超 50 ms 的帧间隔。按运行顺序，整卡显存峰值为 2018、2094、2018 MiB。每个包只运行一次，12 个 8 秒时段属于同一趟飞行。独立 PresentMon 均以状态 1 退出。整帧取成功的 `vkQueuePresentKHR` 返回间隔。各 GPU 阶段使用图形队列时间戳。[测量定义与完整基线口径](../baseline.md)

## 包与复现

控制包 `control-stages.jar` 的 SHA-256 为 `a5f7a2e84e38aa38f104bcdfb3271bda2024fe3200ae3b9cf3bee1c580e651c3`。`quadratic-stages.jar` 为 `607b62a7aff38cae91abdd9be538beb584558d62f077beb5c470677d5d4f38e6`，与控制包的 362 项中只有 `world.rmiss.spv` 内容不同。`solar-table-stages.jar` 为 `8ebab6a967880a5b8eec3bfbddfaccce2b1dd3833394c3af5b8c979f5294b775`，另改变 `RtComposite.class` 并新增 `SkyOpticalDepth.class` 来创建和绑定光学表。该包的同一套 7 个阶段结束时间戳仍在，三个包的全部条目均通过 CRC。

1. 在 A 工作树用 `python -B tools/voxy-performance/trial.py prepare <新实例名> --radius 256 --jar <包绝对路径>` 各准备一个独立存档。三次夹具 SHA-256 为 `e43e990c7c7d936f717383243507dd35e549c9e2b6c43640347fa11e646546f0`。
2. 取得测试时段后依次 `python -B tools/voxy-performance/trial.py run <实例名>`。每次退出后用 `summarize.py` 和 `stage_summary.py` 分别处理同一实例目录。
3. 对每个变体执行 `python -B tools/voxy-performance/stage_pair.py <控制实例目录> <变体实例目录> <输出目录>`。每份对照保留完整帧间隔、GPU 阶段、频率与功耗、Java CPU 时间、工作量及运行日志。
