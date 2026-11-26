# 256 区块主射线天空 miss 分段诊断

2026-11-25，`42dc7da` 将 Pass A 的相机射线改用已有的轻量 miss 记录。对照为 `19a8166`。主射线耗时中位数从 1.3035 降至 1.1338 ms，节省 0.1697 ms（13.0%）。按路线先后分为十二个 8 秒时段，十二段的主射线耗时中位数都降低。整帧 P95 从 10.0727 变为 10.1100 ms（+0.37%）。本轮各版只有一次运行，整帧验收仍需以统一候选对 `d97a729` 的三次交替配对判定。[逐阶段和分段数据](comparison.json)

## 实测

先跑控制包，再跑变体。两组各取 216 个 Vulkan GPU 样本，真实提交间隔分别有 10,362、10,337 个。间接光追中位数从 4.2168 变为 4.4584 ms，DLSS-RR 从 3.0916 变为 3.1562 ms。合成命令缓冲区内各阶段合计中位数从 9.0596 变为 9.1474 ms。主射线阶段 P95 从 1.4212 降至 1.2488 ms，合成阶段合计 P95 从 9.7269 变为 9.7892 ms。[控制组 GPU 时间](stage-19a8166-256/gpu-stages.json) · [变体 GPU 时间](stage-guide-miss-256/gpu-stages.json)

整帧 P99 从 11.1697 变为 10.6618 ms。两次均无超过 50 ms 的帧间隔，16.7 ms 内占比为 99.585% 和 99.865%，33.3 ms 内占比为 99.990% 和 100%。全进程设备显存峰值为 1931 和 1835 MiB。路线内均无失效提交或窗口恢复。PresentMon 均以状态 1 退出，实际整帧数据来自关闭帧生成后的成功 `vkQueuePresentKHR` 返回间隔。[控制组整帧](stage-19a8166-256/summary.json) · [变体整帧](stage-guide-miss-256/summary.json)

两次 GPU 利用率中位数均为 100%，路线平均整卡功耗分别为 82.33 和 78.48 W。这两轮的旧采集字段未包含频率和温度。两次返回静止机位时都达到 4403 个驻留几何、746 个远景计划、待处理数 0。五处地标的细层遮盖位均为空，计划层级依次为 L3、L3、L4、L4、L4。飞行中两组去重待处理任务中位数为 125 和 88，峰值为 3755 和 1417。对照路线在 23:47:22 至 23:48:58 之间，变体单着色器的离线编译与打包落在这段诊断时间内。这两轮均无录屏或 JFR。正式帧时跑分需待编译和打包全部结束。[路线和地标坐标](../baseline.md)

## 渲染路径与包

Pass A 保留原射线的起点、方向、距离、遮挡掩码、材质命中组和纹理锥。命中时沿用同一材质处理，天空处只读取 `hitT`，写入固定的天空导引量。Pass B 仍从原队列解码自己的射线，使用原天空着色器取色，包含大气、云与天体。调试视图沿用 Pass A 的同一组导引量。960×540 内部追踪和 1920×1080 DLSS-RR、1 SPP、4 次反弹、几何覆盖均按相同配置运行。

- 正式 `19a8166` 控制 JAR 位于 `D:\biancheng\game\Caustica-fork\build\voxy-integration\caustica-19a8166.jar`，SHA-256 为 `0d94129d92532df74075080bb7f9d5d23c0225896ef19fcb998595243f8c43e5`。
- 工作树 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork` 下，`build\voxy-performance\gpu-stages-19a8166\caustica-19a8166-gpu-stages.jar` 为分段控制包，SHA-256 为 `2dbbeecbdb47551f1efb1b1511ca7473d8bfa8654eb1020666b4c8003d48f9fb`。
- `build\voxy-performance\guide-miss\caustica-19a8166-guide-miss-stages.jar` 为分段变体，SHA-256 为 `a5f7a2e84e38aa38f104bcdfb3271bda2024fe3200ae3b9cf3bee1c580e651c3`。同目录无分段探针包 `caustica-19a8166-guide-miss.jar` 的 SHA-256 为 `d8cfe18cceea4a8398f612b852602394a0850ea5161ff9660a89bbcdf9c9255e`。逐项解压核对，分段包与各自对照共 362 项，普通包共 361 项，两对均只有 `caustica/rt/world_primary.rgen.spv` 内容不同。

## 复现

1. 进入上述 A 工作树，按[冻结快照说明](../coverage.md)准备 OSHACRA 存档与飞行探针。运行 `python -B tools/voxy-performance/stage_probe.py` 生成 `19a8166` 的分段控制包。它在原图形命令缓冲区记录一组 8 个 Vulkan 时间戳，每次已用的命令槽完成后取回结果，间隔约 48 帧。单位从设备的 `timestampPeriod` 换算为毫秒。
2. 使用 `D:\biancheng\game\Caustica-fork\build\verify-vulkan\Bin\slangc.exe` 2026.8，按 `build.gradle` 的 `spirv_1_5` 参数编译 `42dc7da` 的 `shaders/world/world_primary.rgen.slang`。`spirv-val --target-env vulkan1.2` 校验通过。执行本地 `python -B build/voxy-performance/guide-miss/pack.py`，以生成的 SPIR-V 替换对应 JAR 中的同名条目。水面契约脚本的 13 条遗留断言与 `96eb28e` 对照一致，天气脚本的 60 条遗留断言也逐项一致。此次相机射线及调用数检查均通过。
3. 用 `python -B tools/voxy-performance/trial.py prepare <实例名> --radius 256 --jar <包路径>` 为每个包各自解压冻结存档。依次运行 `python -B tools/voxy-performance/trial.py run <实例名>`。每次预热 60 秒后飞 96 秒。用 `python -B tools/voxy-performance/summarize.py <实例目录>` 及 `python -B tools/voxy-performance/stage_summary.py <实例目录>` 重算统计。
4. 两个原始实例都在 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials`，分别为 `stage-19a8166-256` 和 `stage-guide-miss-256`。本文旁边的同名目录保留所有提交事件、路线帧间隔、GPU 分段、显卡采样、窗口事件及运行日志。`build\voxy-performance\stage_report.py` 可从两组原始实例重算 8 秒分段及功耗。
