# A 组正式性能与加载 · 2026-12-02

## 最新实测与 GPU 交接

**第二时段已结束，GPU 已交还，D 可接续。128 档首对有效，P95 与 P99 均未达到阈值。** 基线 → a097df5 的 P95 为 9.9268 → 10.4925 ms（+5.70%），P99 为 10.6139 → 12.2013 ms（+14.96%）。全进程整卡峰值 3,622 → 3,819 MiB。两趟均无超过 50 ms 的帧，全部在 33.3 ms 内，16.7 ms 内占比为 99.840% → 99.668%。两趟起飞及返航观察点的屋顶、树冠均为 L4 settled，最终待办归零。候选 00:40:57 保存全部维度，00:40:58 退出；宿主确认游戏、采样与队列均已退出。[本对两次原值、地标及哈希](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-a097df5-128-pair1.json)

00:31 的 20 秒基线探针正常结束并存盘。在结束前连续 10 秒内有 1,113 次成功呈现，失败 0 次，最大相邻间隔 10.4119 ms。100/100 个 Win32 样本显示同一游戏 HWND 在前台，74/74 个游戏样本显示 GLFW 窗口有焦点、未最小化且帧缓冲为 1920×1080。启动阶段只对本次 JVM 做了一次标准 AppActivate，没有更改桌面设置。首对使用相同的启动前置逻辑、同一版夹具和两个独立冻结存档。总控已通知其他组暂停重负载，开跑前检查无其他游戏、Gradle、着色器编译、录像或 PresentMon 采集器。[短探针判定](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/foreground-d97a729-256-01/foreground-probe.json) · [正式表](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/formal-8df32b935740-schedule.json)

**第一时段的 256 档七圈基线无效，00:19:11 交还 GPU。** 第 33 趟使用 `d97a729`、独立 OSHACRA 存档，00:06:40 取得控制，原版视距 8、Voxy 256、RR 960×540 → 1920×1080。预热第 41.199 秒 Win32 观察到最小化，进入路线时仍为最小化。七圈 START 至 END 共 672.052384 秒，路线内成功 Vulkan 返回为 0。00:18:55 保存全部维度，00:18:56 游戏退出；宿主核实 Java、A 采样进程与队列已退出，常驻 PresentMonService 留存。该时段结束后大气组接续。[本趟原始目录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-long-256-base-1) · [未计分收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-long-256-base-1/interrupted-presentation.json)

运行前整棵 game 目录为 193,170,571,908 字节，计入隐藏文件与 Git 对象，扫描错误为零。A 增量配额为十进制 2.2 GB。复用了从未启动、文件链接数均为 1 的旧基线实例。814 个存档文件逐个与冻结 ZIP 内容相符，其中玩家 NBT 按夹具重设出生点后核对解压内容。修正旧 C 盘启动路径和过时夹具后，实例由 366,138,760 增至 366,139,447 字节。冻结 ZIP SHA-256 为 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`，正式夹具为 `e43e990c7c7d936f717383243507dd35e549c9e2b6c43640347fa11e646546f0`。

进程内总计 4,953 次 Vulkan 返回，均成功，最后一次距起飞尚有 18.826766 秒。七圈同机位整卡显存依次为 3,480 / 3,495 / 3,481 / 3,489 / 3,482 / 3,495 / 3,495 MiB；同期去重待办为 9,353 / 9,142 / 9,120 / 9,090 / 9,074 / 9,062 / 9,056。显存采样与圈末最多相差 186 ms，全进程峰值 3,612 MiB。这些是未呈现客户端的遥测，无法判断正常飞行的显存稳定性。[七个圈末的原始时间、地标与待办](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-long-256-base-1/unscored-lap-telemetry.json)

## 第 6 趟与最小化来源

12 月 1 日 48 档候选共飞行 96.038096 秒。重算原始时钟与 Vulkan 返回，起飞后 0.009388 秒出现首个成功返回，至第 58.631968 秒检测到最小化前有 5,751 个成功返回，其间最大相邻间隔 46.7873 ms。检测后另有 6 个成功返回，最后一个在 58.700053 秒，余下 37.338042 秒没有成功呈现。全程无失败返回，无可计分的完整路线。旧 A 会话操作记录只有一次 `run --range 6 6`；事发前后 A 在等候原进程。旧 `window.csv` 只有时间和状态，无法把这一趟的触发动作归给某个程序或人。[第 6 趟原件](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-fps-48-new-3) · [旧中断收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-342a531-slot6-pause-and-interruption.json)

旧表、恢复表和直接的 `trial.py run` 都能启动客户端。A 的共同入口已增加 Windows 会话互斥；模拟已有运行器时，第二次调用在打开日志及启动 JVM 前退出。Java 客户端使用独立图形窗口，启动时不另开控制台。正式观察器仅在前台窗口或游戏最小化状态改变时写入 HWND、PID、进程名和窗口类。本次捕捉到最小化时前台是 Explorer 的 `ForegroundStaging`，约 0.25 秒后变为 `Progman`（桌面），随后为任务栏，再回到 ChatGPT。该记录能识别桌面切换，不能识别输入来自键鼠还是其他自动化。[窗口时间线](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-long-256-base-1/window-focus.csv)

## 128 档回退与优化方向

旧候选 `342a531` 首对 P95 为 10.8889 → 12.0665 ms，P99 为 11.5899 → 14.3479 ms，峰值显存 3,145 → 3,701 MiB，均无超过 50 ms 的长帧。96 秒飞行中，Java 平均占用 2.017 → 3.890 个逻辑核。93 个工作队列样本里，同时出现活动工作线程及 32 个在途任务的次数由 5 增至 36。GPU 核心频率中位为 1,800 → 1,710 MHz。渲染与加载两边都存在成本，现有数据不能将退步归给单个阶段。[配对与工作量](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-342a531-cpu-gpu-triage.json)

既有 128 档不透明合并开关对照使 P95/P99 分别增加 0.4607/1.1437 ms，峰值显存增加 256 MiB。水体 SER 与续段循环已进入产品。下一项独立着色器对照选细段/宏瓦片共有的 any-hit 归属判断：只有距离落在 35 格过渡带时才计算单元哈希。已有单着色器包及两处 SPIR-V 分支检查，可离线与新包核对；需要同底包的对照飞行才能报告收益。[128 档开关对照](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/opaque-merge-a3017eb-128-comparison.json) · [单着色器对照](D:/biancheng/game/Caustica-test-outputs/ownership-distance-342a531/short-circuit.json)

## 新候选待跑清单

总控冻结 `a097df5`，SHA-256 为 `8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec`。性能基线包 SHA-256 为 `866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba`。[统一候选](D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar)

- **48 区块**。新候选 0/3 对。独立 96 秒交替路线至少三对，另取两版稳定观察图供冷热加载对照。旧基线 10.9930/12.0203 ms、峰值 3,383 MiB 可作复核。
- **128 区块**。新候选 1/3 对有效，另两对待跑。首对 P95 目标 ≤8.9341 ms，P99 上限 11.1446 ms。另须各版三次独立进程，记录冷启动首显、全组连续可辨 2 秒及同进程热返回。旧包首对已越过阈值。
- **256 区块**。新候选 0/3 对。冷热各版三次，另核两版七圈连续呈现、同机位显存、地标与去重待办。

逐趟保存间隔与 P95、P99、16.7/33.3 ms 内占比、每分钟超过 50 ms 的帧数及整卡峰值显存；三次各自取值后再取中位数。后续 GPU 按总控排期使用。

## 窗口修复与单趟恢复

已将本次夹具、队列和判分修复保存至 A 工作树本地分支 `codex/voxy-performance-game`，提交 `0990964`，提交后工作树干净。

实例明确设置 `fullscreen:false`、`exclusiveFullscreen:false`、`pauseOnLostFocus:false`，`launch.args` 的宽高为 1920×1080。A 运行器只在发现游戏窗口且还没取得 CONTROL 时尝试恢复并前置一次。计帧期间 Win32 观察器只读，nvidia-smi、PresentMon 均以无控制台模式启动。旧夹具的诊断分支读取 GLFW 状态，没有调用最小化；正式二进制没有外部提前收尾信号。

更新后的 A 夹具直接检查记录 LWJGL `vkQueuePresentKHR` 的同一份内存缓冲。预热结束前最近 2 秒必须持续成功呈现，相邻间隔最多 250 ms。起飞后每半秒检查一次，过去 2 秒无成功呈现则记录 `PRESENTATION_ABORT`，调用 Minecraft 自身的 `stop()` 存盘退出。路线正常行进期间的长帧照常留存。缺起止呈现或提前退出时，分析器保存 `interrupted-presentation.json`，停止队列。该检查使用 Vulkan 成功返回和 SUBOPTIMAL 返回；正式计分仍核对整条路线及窗口事件。[A 夹具](D:/biancheng/game/Caustica-test-outputs/worktrees/A/tools/voxy-performance/Flight.java) · [呈现记录器](D:/biancheng/game/Caustica-test-outputs/worktrees/A/tools/voxy-performance/Recorder.java)

短前台探针在取得 CONTROL 后同样每半秒检查，持续 2 秒无成功呈现即正常退出并记录 probe 阶段。在正常结束时单独验证结束前 10 秒的连续返回、前台 HWND、窗口未最小化及 1920×1080 帧缓冲。12 月 1 日的旧静止探针在这 10 秒有 962 次成功呈现、最大间隔 12.3824 ms，但前台窗口仅 0/100 次属于游戏，按新口径正确判为未通过。另用该数据的测试副本验证前台匹配的成功路径。第 6 趟原始记录在临时副本重放，自动收据复现 5,757 次成功呈现和 37.3380422 秒无呈现尾段。[前台探针判定](D:/biancheng/game/Caustica-test-outputs/worktrees/A/tools/voxy-performance/foreground_probe.py)

新旧包的 any-hit 和 closest-hit SPIR-V 均已变化。剔除常见调试指令后字节仍不同。A 已把哈希短路补丁用 `a097df5` 及其共同头文件重新编译，生成 21,494,383 字节的独立诊断包，SHA-256 为 `f1dcdec7105f720ef5815e9183d88e08fa22d0d73ed58bbe387d94573fedabe3`。382 个条目只有 `caustica/rt/world.rahit.spv` 改变，Vulkan 1.2 和 ZIP CRC 均通过。GPU 收益待测。正式配对仍使用总控 SHA。[新包、补丁、编译日志和逐项差异](D:/biancheng/game/Caustica-test-outputs/A-ownership-distance-a097df5/package.json)

新夹具已独立编译，SHA-256 为 `52379caf12fbf65e1ec225046507a94ca6543e2c8e7ebbe5d3cad678a31e7153`，agent 为 `05d86d3af05f15021bab4aac6d9a65745d1382cb81e32f12da8818ddddcf189d`，recorder 为 `ad68eb855efd432e302574f00a30b93862606a073cb10e550360be258163d604`。将三趟原始 Vulkan 日志载入刚构建的 recorder，在 JVM 中复算：48 档有效基线全程通过，第 6 趟在第 61 秒触发中止，本次 256 基线在起飞前即被拦截。20 秒前台探针已在该夹具上正常结束，包、夹具与采样器哈希已核对。[Java 回放入口](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/foreground-fixture-a097df5/ReplayPresents.java) · [前台探针实例](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/foreground-d97a729-256-01/trial.json)

## 128 档首对的时间边界与分段

基线的夹具计时为 96.000307 秒，打印 START/END 的跨度为 95.9995584 秒，首尾相邻成功呈现覆盖 96.0098962 秒，共 10,603 个区间。候选相应为 96.000448、95.9996332、96.0109715 秒，共 9,948 个区间。分析器现用两版相同的夹具 elapsed 核实固定路线完成，并要求成功呈现完整包住两端且覆盖至少 96 秒。用旧无呈现记录回放仍拒绝 37.3380422 秒和 672.0523838 秒缺段；将模拟路线缩短至 95 秒、保留原始呈现数据也被拒绝。两趟均无窗口事件、无失败呈现，PresentMon 均退出 1，帧源为 LWJGL Vulkan 返回。

12 个八秒段中，候选 P95 在全部 12 段增加，P99 在 11 段增加，Java 进程平均占用的逻辑核数在全部 12 段增加。P99 差距最大的是 24–32 秒：10.7568 → 15.2732 ms，去重待办中位 20.5 → 391.5，Java 1.94 → 3.72 核，GPU 核心 2,160 → 2,175 MHz。P95 差距最大的是返程 64–72 秒：9.3262 → 10.6636 ms，待办 1 → 238.5。全路线 GPU 频率中位 2,115 → 2,145 MHz，Java 1.79 → 2.95 核。本次回退同样出现在候选 GPU 频率更高的路段，优先查上述两段地形读页、重提取和网格构建。整进程与整卡计数不能锁定单个函数的耗时。[12 段基线与候选逐项数据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-a097df5-128-pair1-segments.json)

## 容量预警与恢复入口

128 首对退出后，game 总量为 195,481,213,312 字节；余 4,518,786,688。另留 D/B/大气 1,050,000,000 后，全局剩余 3,468,786,688 字节。A 本批四个实例、独立夹具和单着色器目录合计净增 1,518,648,184 字节；2.2 GB 配额还余约 681 MB，另扣小型脚本与收据。已暂停新建整套实例及长输出。

- **复用。** 在 15 个尚无启动痕迹的旧实例中，逐文件核实 4 个：`19a8166-fps-256-base-3`、`19a8166-long-256-new-1`、`19a8166-load-128-base-1`、`19a8166-load-128-new-1`。每个世界 814 个文件，813 个 SHA-256 与 ZIP 一致；玩家 NBT 与冻结文件经同一出生点变换后解压内容一致。文件 ID 各自独立，未见硬链接。复用这四个世界可避免新增 1,310,610,576 字节。其余 11 个只核了启动痕迹。
- **可回收。** 在本轮四个已经关服的实例里逐文件对照冻结 ZIP，共 3,152 个文件内容完全相同，计 1,038,453,097 字节。该数字是可从 ZIP 还原的逻辑字节数。本轮实际删除 0 个文件，原始日志、逐帧记录及变更过的存档均在原处。[分实例容量收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-a097df5-space-audit.json)
- **下次放行。** 优先复用未启动的同档冻结世界，重新绑定新夹具、采样器、产品 SHA、该趟的 D 盘 `--gameDir` 与路线标志，核对后再启动。两版 128 档冷/热测试另需同版本的 48 稳定观察图和同轮 128 参照。新表 96 秒 FPS 位置为 128 档 1–2（完成）、11–12、15–16；48 档 5–6、9–10、13–14；256 档 3–4、7–8、17–18。冷/热为 21–32，七圈基线/候选为 33–34。新表的 `prepare --range` 仅准备指定位置，当前容量策略下先安排旧实例映射。已启动的目录保持原样。

下面只查看本轮保留的数据与下一对顺序，不启动游戏或解压实例。

```powershell
Set-Location 'D:/biancheng/game/Caustica-test-outputs/worktrees/A'
$env:CAUSTICA_PERF_WORK='D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance'
$env:CAUSTICA_PERF_PROBE="$env:CAUSTICA_PERF_WORK/foreground-fixture-a097df5"
$candidate='D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar'
$candidateHash='8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec'
Get-Content "$env:CAUSTICA_PERF_WORK/resumed-256/formal-a097df5-128-pair1.json"
python -B tools/voxy-performance/formal.py preview $candidate $candidateHash --range 3 4
```
