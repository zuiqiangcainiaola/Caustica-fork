# A 组大视距基线诊断与页解码修复

2026-11-25，基线 `d97a729`，页解码修复 `627cad8`。工作树为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork`。原始实例、JFR、配置和全程逐帧日志在 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials`。基线 JAR、冻结存档、导入方法、版本和路线见 [快照记录](coverage.md)。

## 同机位有效覆盖

角色脚部 `(-29120,166,36416)`，相机朝东，yaw −90°、pitch 4°、FOV 70°。截图取静止观察的第 30 秒。每张截图取时间最近的地形工作记录，此时三档的 missing、reextract、inFlight 和 active 均为零。逐点核对 RT 已驻留几何、该段的 fineMask、瓦片计划层级和是否在重新提取。详见 [驻留记录](residency.txt) 和 [五处裁图](landmarks.png)。

- 48 档有 374,784 个已记录水平列。草岸 `(-28675,70,36560)` 与沙岸 `(-28438,66,36440)` 均以 L3 驻留，分别落在像素 (1206,654)、(987,600)。瓦片计划数 164。[48 档原图](observer-48.png)
- 128 档外圈新增 582,144 列。屋顶 `(-27896,184,36328)` 与云杉树冠 `(-27320,104,36664)` 以 L4 驻留，分别见 (904,476)、(1066,513)。两处在 48 档均无对应瓦片。瓦片计划数增至 607。[128 档原图](observer-128.png)
- 256 档外圈再新增 314,368 列。远山脊 L4 单元中心 `(-26472,136,36536)` 落在 (995,495)，可见屋顶与树线后方的一小段暗色轮廓。128 档在该像素处露出背景，对应瓦片尚未纳入计划。256 档保留前四处地标，瓦片计划数为 746。[256 档原图](observer-256.png)

## 96 秒飞行诊断

每档从独立快照启动一次，JFR profile 开启。静候 60 秒，以每秒 10 格前进、转向并返回。原版视距 8，采集、帧生成和垂直同步关闭，Minecraft 的无限制选项值为 260。RTX 4060 Laptop GPU，驱动 621.01，插电性能模式。客户端确认 DLSS-RR 从 960×540 输出至 1920×1080，1 SPP，最多 4 次反弹。固定材质、曝光、晴天和正午。仅静止时取图。

计时边界包括起点之前和终点之后紧邻的一次真实 Vulkan 提交。两次成功的 vkQueuePresentKHR 返回之间的耗时包括停顿。逐次保留 VkResult 和纳秒时间，记录窗口恢复。采集工具 PresentMon 退出码为 1，未取得独立的显示器扫描输出。显存为每 500 ms 采样的整块显卡峰值，包含客户端整个生命周期。以下数字均为诊断单轮。

- 48 档，`baseline-diag-48`，8,807 个区间，96.015 秒。P95/P99 为 12.281/14.826 ms，16.7/33.3 ms 预算内占 99.239%/99.909%，超过 50 ms 共 2 帧，折合 1.250 帧/分，峰值 3,631 MiB。[原始间隔](baseline-48-frames.csv.gz) · [统计](baseline-48.json)
- 128 档，`baseline-diag-128`，8,764 个区间，96.020 秒。P95/P99 为 12.617/14.522 ms，预算内占 99.327%/99.977%，超过 50 ms 为 0 帧，峰值 3,936 MiB。[原始间隔](baseline-128-frames.csv.gz) · [统计](baseline-128.json)
- 256 档，`baseline-diag-256-repeat`，8,620 个区间，96.017 秒。P95/P99 为 12.267/14.335 ms，预算内占 99.350%/99.965%，超过 50 ms 为 0 帧，峰值 3,784 MiB。[原始间隔](baseline-256-frames.csv.gz) · [统计](baseline-256.json)

以上三次的飞行区间均无窗口恢复和提交失败。前导实例 `pilot-128` 与 `pilot-256` 遭遇窗口最小化，第一轮 `baseline-diag-256` 在路线内恢复窗口两次、提交失败两次。它们的完整原始记录仍在 trials 目录。

## 256 档单次加载

从取得控制后的首个成功提交起算，屋顶在 7.755 秒那张取样中尚未出现，7.898 秒已可辨并已驻留 L4。8.151 秒观察到屋顶、云杉和山脊全部可辨、三个瓦片均驻留 L4，10.154 秒确认已连续保留两秒。完成往返后第一张热缓存采样在 0.081 秒，三者均可辨，2.165 秒确认保留两秒。计时取游戏画面回读回调，反映采样精度下的观察上界。三次冷启动与 10 分钟往返仍待集成包配对测量。[原始画面裁图](baseline-256-load.png) · [所有采样](baseline-256-landmarks.csv.gz) · [时刻](baseline-256-load.json)

取样仅在起终点静止时进行。回读原始 1920×1080 画面的 (490,300) 起始 960×380 区域，在上列投影位置比较 19×19 像素。参照取本档 30 秒稳定图像，屋顶和云杉使用 48 档参照，山脊使用 128 档参照。仅对两张参照的任一通道差异大于 25 的像素计分，要求至少 75% 更接近就绪图且逐像素平均绝对色差的中位数至多 16。超过 0.4 秒的采样间断重置两秒计时。结合逐点驻留记录和裁图复核。复现命令为 `python tools/voxy-performance/landmark_load.py <实例目录> <同版本48档稳定图> <同版本128档稳定图>`。

## 定位与修复

48 档路线内 rt-worker 的 JFR 执行采样中，702 次落在 `VoxyWorldTerrain.read → Int2IntOpenHashMap.find`，439 次落在 `VoxySurface.mesh`。同一组线程在捕获 lambda、复制 WorldSection 数组和创建解码数组上分别有约 13.88、12.04、10.02 GB 的分配采样权重。[JFR 摘录](worker-jfr-48.txt)

修复在单个世界的读锁内复用 Voxy 页副本，按方块 ID 和群系 ID 索引已解码颜色，仅在一页出现第二种颜色时分配完整颜色数组。保持原有页生命周期、缓存容量、各档半径和网格取样。该提交只改 `VoxyWorldTerrain.java` 内部实现，未变更公共接口。

在官方 Voxy 运行时对两份独立的冻结存档按相同键序读取所有 17,832 页。基线与修复的页键、输出长度和每个颜色值的联合 SHA-256 均为 `e3bf68b5eae767f2487e361ec465d9b84d0392a800263c783650bd38b47ba60b`。单次读取段的线程分配量从 9,819,672,080 降到 1,007,779,600 字节，耗时从 5,827.318 降到 2,818.501 ms。每版各一次，散列计算在计时段外。基线与 A 单项候选的实机配对帧率结论须等集成包。[解码审计](page-audit.txt)

## 本机复现

1. 进入上述工作树，执行 `python tools/voxy-performance/trial.py build`。在显卡时段外准备探针。以 `python tools/voxy-performance/trial.py prepare repro-48 --radius 48 --profile --images` 新建基线实例，再执行 `python tools/voxy-performance/trial.py run repro-48`。128、256 同法，使用不同目录名。固定机位加载采样另加 `--load`。
2. 执行 `python tools/voxy-performance/summarize.py build/voxy-performance/trials/repro-48`。每个实例的 `present.csv`、`client.log`、`window.csv`、`gpu.csv`、`flight.jfr`、`route-intervals.csv` 和 `summary.json` 支持独立核算。正式配对另建无 JFR、无取图的新实例，基线与指定集成包交替，三个视距每版至少三次。
3. 离线审计可在 `build/voxy-performance/page-audit/base` 与 `new` 的独立实例分别执行 JDK 25.0.2 的 `java @audit.args`，记录 `PAGE_AUDIT`。两次完整输出在各自的 `audit.log`。单项候选位于 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\page-candidate\caustica-page-candidate.jar`，SHA-256 为 `bce1e799b19e38d2872dbccb97296457e84ef51c5aada663441df321c73a7b89`。
