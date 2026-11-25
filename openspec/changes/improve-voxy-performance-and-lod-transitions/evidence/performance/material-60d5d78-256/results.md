# `60d5d78` 的 256 档材质全景与诊断飞行

2026-11-26 在 RTX 4060 Laptop 上运行总控普通 JAR `D:\biancheng\game\Caustica-fork\build\voxy-integration\caustica-60d5d78.jar`，SHA-256 为 `9c08f0eb74829e46743a499cd681c270cf85eb4129fa1b880cdc3e52cc197bff`。包中 369 项 CRC 全部通过。使用冻结 OSHACRA 快照的独立副本，原版视距 8，Voxy 256，内部 960×540、输出 1920×1080，DLSS-RR，1 SPP、4 次反弹，晴天正午、手动曝光 EV 0。原始实例位于 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials\material-60d5d78-256`。

相机在 `(-29120,166,36416)` 朝东，yaw −90°、pitch 4°。新图中近处树冠的亮绿色大片明显减弱，树间坡面与叶簇可辨。水对岸和远岛仍能看到大块轮廓。在固定观察点，五处地标连续两秒由 Voxy 瓦片覆盖，细层遮盖位为零、对应队列已清。最近构建的层级为 L3、L3、L4、L4、L4。全场有 746 个远景计划、4405 个驻留几何和 1 个与上述地标无关的排队键。[新全图](observer-2.png) · [基线全图](../observer-256.png) · [驻留与拍摄时间](observer.json)

飞行 96 秒包含 10,124 个真实提交间隔。P95 为 10.2510 ms，P99 为 11.1651 ms，超过 50 ms 的间隔为 0，全进程整卡峰值 2094 MiB。GPU 利用率中位数为 100%，平均功耗 84.48 W，图形频率中位数 2220 MHz、范围 2010–2430 MHz。Java 平均占用相当于 2.87 个逻辑核。93 次路线工作采样中，已发布光源面个数在 11,390–14,647 间，中位数 13,176。两端静止期间拍照，路线内无截图、提交错误或窗口恢复。本次为统一材料包单轮诊断，正式三对帧率判定另行执行。[逐次统计及 GPU/CPU 采样汇总](summary.json)

复现时以 `python -B tools/voxy-performance/trial.py prepare <新实例名> --radius 256 --images --jar <上述JAR>` 准备，取得显卡时段后执行 `python -B tools/voxy-performance/trial.py run <新实例名>` 和 `python -B tools/voxy-performance/summarize.py <实例目录>`。此目录保留原样 PNG、真实提交、全段帧间隔、显卡/CPU 采样、运行日志及配置摘要。[实例参数](trial.json)
