# 342a531 实机回归状态与东岸 64 帧采样交接

## 12 月 2 日 C 诊断修复与计帧交接

主会话已授权按 **A 256 档七圈 → 大气末地首批 → C 修正 ROI → D 短程** 接续。等待期间的接手点在这里。A 的本轮客户端、测帧退出后，C 恢复 CPU 自检、编译和 JAR 校验。收到大气组末地首批退出的证据后，C 复用 `shore-native`，以 600,000,000 字节预算采集唯一一组修正的 64 帧。存盘并确认客户端退出后交还 GPU，随后完成离线复算。

**修正已写入 C 的 `codex/voxy-native-roi-diagnostic` 工作树，等待离线验证。** A 即将进行 256 档 672 秒正式基线，总控已暂停编译、图像复算、编码、批量磁盘读写和客户端。GPU 由总控调度。

- `RtNativeTemporalCapture` 从 PNG 顶边和区域高度计算 GPU 顶边，树冠为 950、墙面为 677，再按各平面的 halo 外扩。schema 2 同时记录 GPU 坐标与目标 PNG 顶边，使用独立输出目录 `native-temporal-roi-png-v2`；复算器可读取原 schema 1 与修正版。新增 CPU 自检源码，用每行每列均不同的像素编码核对两区的 0、1、4 像素 halo 与上下边界。[读回实现](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/src/main/java/dev/comfyfluffy/caustica/rt/RtNativeTemporalCapture.java) · [定位自检](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/tools/voxy-performance/NativeTemporalRoiCheck.java)
- **总控恢复离线验证后的第一步**是编译这组诊断类，运行非对称自检，生成具名修正版 JAR，逐项核对 ZIP CRC 和普通锁包的 22 个 SPIR-V。当前修正包尚未生成，自检尚未运行。下一次获分配 GPU 后，以原 #881 的逐格归属为依据重采，再用 PNG 对齐确认树冠与墙面后解释闪动。原 64 帧与复算 JSON 已原位保留。
- 本组继续负责 B 动态复拍、最终候选的 C1–C5 复验。下文 C1–C5 已通过指普通 `342a531`。D1/D2 的后续实机由 D 专组执行。

## 12 月 1 日在线结果（12 月 2 日完成离线复核）

**已完成一次 64 帧 GPU 读回及复算，GPU 已交还。东岸树冠和墙面的闪烁归因仍待验证。** 诊断包把 PNG 的左上角坐标直接用作 Vulkan 图像偏移，实际读到了画面下方的两块水域。后续应先修正独立诊断包的 Y 坐标。本批采集次数为一。

- **机位与退出。** 首趟 PID 38840 到位后，命令探针按区段报告窄岸为 `voxy-fine`，因此在触发前存盘退出。核对两个已装探针的实现，发现原录像的 Flight 会按单格再判定混合区的细网格与宏网格所有权。第二趟 PID 40196 使用同一实例，以 Flight 的 `skip` 模式固定机位，只记 TSV。81 条完整行的眼位、朝向和 12 个逐格发布值全部匹配原 #881；最后另有一条退出时截断的 TSV 行。实际读回元数据独立记录 RT **571–634** 连续 64 帧，眼位 `(-27416.5,93.61999988555908,36316.5)`、yaw 90°、pitch 19°、投影和视图旋转恒定，全部启用原生时域。23:59:17 写完并保存全部维度，23:59:18 Voxy 关闭，JVM 退出码 0。日志无记录到的 Vulkan 读回错误，桌面权限未阻碍本次采样。[首趟日志](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/roi.stdout.log) · [采集、存盘和退出日志](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/roi-cell.stdout.log) · [逐格轨迹](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/roi-cell-hold.tsv)
- **坐标对齐。** 按实际 SDR AgX 与手动 EV 0 将 64 帧 `historyWrite` 映射为 RGB8 后取平均，与同机位六张正式 PNG 的平均图比较。每区使用全部 8×8×3 个通道值。直接对原计划坐标，两区平均绝对误差为 **51.56、72.25 /255**；按 `pngY = 1080 − imageY − 8` 定位并反转八行后，误差降为 **0.95、2.06 /255**，相关系数 **0.9995、0.9964**。包内标签 `tree_edge` 实际对应 PNG 左上角 **(1196,950)**，`wall` 实际对应 **(924,677)**。使用帧内矩阵与深度反投影，两区导引点世界 Y 分别为 52.03–52.08、42.98–54.46，所读法线均为 (0,1,0)，符合下方水域的导引。[同帧复算、原图列表与对齐读数](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/native-temporal-roi/replay-result.json)
- **实际采到的两区。** 各 4,096 个像素帧均在复算器的 FP16 容差内，零排除、零深度拒绝、零历史失效；各有 4,032 对相邻像素。深度、运动和材质导引在时间上稳定。按全部相邻对加权，第一块水域的线性 RGB 平均绝对变化从混合前 **0.001447** 降至写回 **0.000331**（下降 77.1%），第二块从 **0.014827** 降至 **0.002998**（下降 79.8%）；分别有 561、1,022 个像素帧发生夹取。这说明两处水域的变化已经存在于时域混合之前。树冠与墙面的判读继续使用下文所列正式 PNG 的现象证据，下一次正确定位的读回才可检验原因。[原始读回](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/native-temporal-roi/frames.bin) · [帧号、矩阵及平面布局](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/native-temporal-roi/frames.json)
- **空间与证据。** 启动前 `D:/biancheng/game` 为 193,112,671,534 字节，距 200 GB 上限 6,887,328,466 字节。诊断根目录从 **387,886,560** 增至 **445,721,305** 字节，净增 **57,834,745**，包含两趟日志及最后 4,469 字节的复算 JSON。运行中按 0.4–0.5 秒轮询，实测最大目录增量 **86,633,456** 字节，在线授权为 600,000,000 字节。原始 `frames.bin` 为 626,688 字节，SHA-256 `91a91646e2d84806e091fd827ce01585002bd88bbd4febd76026d531466173c1`，`frames.json` 为 23,643 字节，SHA-256 `3799c4a04c521a0ac969a2b5f43dbca1980211ff79bba5501c0906921c0286a0`。
- **首个后续步骤。** 在下一个独立诊断版本把两区 Vulkan 左上角改为 **(1196,950)** 和 **(924,677)**，保留原目标 PNG 坐标 (1196,122)、(924,395)。对齐时再把每块的八行翻转回 PNG 顺序。可先离线对坐标转换做往返检查；下次实拍先以 AgX 颜色及原图确认区域命中，再解释时域结果。已采样的实例保留原始请求和结果。

## 12 月 1 日启动前的离线交接

以下记录截至首次启动前；最新执行结果见上节。

2026-12-01，上海时间。**东岸窄岸回程的岸线能接上，停稳后的远景亮度仍未通过。** 已从两版同机位原图复算，并把现象缩小到下一次要读回的两个区域。普通候选的 C1–C5 已通过。GPU 仍由 Nsight 使用；离线准备阶段只读现有实例，新增文件只有本页。[总控暂停记录](pause-2026-12-01.md) · [总任务](tasks.md)

## 东岸原图能确认什么

- 从游戏主渲染目标的 1920×1080 PNG 直接读取。旧版 `02c929e` 抽取 #404、409、415、420、426、432，候选 `342a531` 抽取 #856、869、881、894、906、913。两份 TSV 分别覆盖 29 和 58 行，眼位均为 `(-27416.5, 93.61999988555908, 36316.5)`，yaw 90°、pitch 19°，各自窗口内 12 列观测归属均恒定。候选窗口长 2.783 秒。这里只能排除这些观测点的发布切换，远处树叶和墙面像素的命中、材质与历史仍待分开看。[候选 TSV](/D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/light-native/coast-cells-raw-formal1.tsv) · [旧版 TSV](/D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/02c929e-full/light-native/coast-cells-raw-final2.tsv)
- 每版六张原图经 Pillow 转 8 位亮度 `L`，对相邻的五对**抽样图**逐像素取绝对差后求均值。全幅重算为 **16.405 → 7.972 /255**，P95 为 **101 → 44**。原测量记录的远景大区为 **53.242 → 24.415**，水面为 **3.843 → 2.858**。两版取样间隔不同，这些数值描述各自的停稳窗口。两块新选定的 8×8 小区也按同法各重算了 320 个差值。树冠与天空交界 `(1196,122)` 为 **17.172 → 5.716**，浅色墙面 `(924,395)` 为 **65.006 → 21.175**。核看 #881，前者压在树梢上缘，后者落在有噪点的蓝灰墙面。两者分别适合观察轮廓覆盖与墙内辐射亮度。[#881 原图](/D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/light-native/screenshots/coast-cells-raw-formal1-000881.png) · [两组六帧文件与区域指标](/D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/pixel-measurements.json)
- 现有原图只有显示映射后的颜色。下一次在同一 RT 帧同时取混合前 HDR、深度、运动、反照率、法线与粗糙度、历史读槽和真实历史写槽。先用深度和导引验证墙内采样，再在导引稳定的像素比较混合前后的变化；树缘另外统计导引跳变、历史无效、越界、深度拒绝和夹取。复算与 GPU 写回相差超过一个 FP16 步长、局部读回范围不足或深度临界的样本单列。当前证据尚不能把残余闪动归因于其中一项。[同帧读回实现说明](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/tools/voxy-performance/native-temporal-roi.md) · [复算器](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/tools/voxy-performance/native_temporal_roi.py)

## 普通 342a531 的验收状态

- **B1/B2/B5 高楼，部分完成。** 原生 1080p 常速往返 88.158 秒，1,353 张原图对应成片 1,353 帧。已核实片长收据、成片字节数和起点、折返、返回的原 PNG 均在。原版接管和 L1/L2、L2/L3、L3/L4 已定位双向发布；部分去程的最近 PNG 跨过发布帧，回程有严格相邻原图。两模式各四处 4 格/秒慢速双向、小幅移动及前中后停稳，同包 RR 常速，近中远同画面与实际视距完整配对仍待验。高楼后续用 `tower-edge-0/192/384/768`，按各模式真实发布定窗；慢速 raw 仍缺在途写盘硬上限。[路线、实际帧号、分批预算](evidence/visuals/342a531-tower-video.md)
- **B6 东岸停稳未通过。** 普通包原生有上述六帧对照；诊断包 64 帧同帧读回尚未执行。普通包 RR 同位静止与短程往返仍待验。
- **D1 原生已拍，RR 待验。** 近墙开阔→遮挡→返回，东岸正视、斜视、窄岸近端，以及沿岸南北 8 处、窄岸四格 30 处归属变化的保留原帧均有记录，已查到五条实拍成片。停稳闪动单列在 B6。**D2 部分通过。** 旧上限内外 39° 离屏倒影、20 区块负对照、固定低太阳投影和移动 L2→L3 暗带有原生证据。缺楼段自身移动 L3/L2 交接、最深低头区逐窗连续性、投影逆向 L3→L2、无模组旧内精确 4° 和 RR。[岸线、倒影、阴影的逐场原图与轨迹](/D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/native-regression.md)
- **E1/E2 冻结页已核，远景实机验收未齐。** 本轮从已迁移的 `expanded.bin/idmap.bin` 重跑 `frozen_face.py` 和 `frozen_shape.py`。高楼 +Z 面仍读出白/灰/黑混凝土与黑色染色玻璃板；屋顶与山尖的 L0/L2/L4 占据顶分别为 (188,188,192)、(130,132,144)。逐瓦片 CSV 中，轮廓修订前后相对冻结 L0 西侧投影的相异格数为屋顶 455→103、山脊 254→14、红桥 910→656、高楼 L2 400→148、L3 592→224。B 尚需用普通候选在 256 观察点停稳、红桥和高楼两侧实拍，A 的三档覆盖与性能及 D 剩余交界也待核。所有权距离和水面顶点两种单着色器变体只供性能诊断。[材质探针](evidence/distant-surfaces/result.md) · [轮廓、计数与实机机位](evidence/distant-surfaces/shape.md)
- **C1–C5 全部通过普通包实机。** C1 新档建双塔、拆黄塔、全新 JVM 恢复单红塔，冷启日志有两处磁盘页。C2 关采集后旧红塔保留；未录区到访前、加载中和卸载后三次均无该点 L0/L2 页，库仍为 612/44，往返维度有首张世界帧。C3 无 Voxy/Sodium 仍有 Vulkan RT 与近水，日志确认 854×480 RT 输出接管。C4 相同玻璃板在视距 3 为 `voxy-fine`、视距 8 为 `native`，已对照两份 owner 日志。C5 晴雨、放置与拆除萤石时 RT 统计有效；本轮核对原始 CSV 和 client.log 的 SHA-256，均与 C5 收据相符。这些固定场景各有独立证据，C4 的 RR 静帧只覆盖该立面。[C1–C4 实机记录](evidence/compat-342a531/result.md) · [C5 帧统计](evidence/compat-stats-342a531/result.md)

## 诊断实例、输入与空间

- 正式普通 JAR 为 21,490,787 字节，SHA-256 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。独立诊断包和 `shore-native/mods/caustica-0.5.jar` 均为 21,495,810 字节，SHA-256 `27516e17c56a3d2660b2092d222bf61c1be51b5a95ab0912a9cf96f2c4c68b8b`。本轮逐项解压校验两包 382/387 项，22 个 SPIR-V 内容相同；公共项仅 `RtComposite.class` 改动，另增 5 个诊断类。实例的命令与飞行探针实算哈希均匹配 D 的输入收据。[包清单](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/package.json) · [D 的输入收据](/D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/inputs.json)
- 冻结 ZIP SHA-256 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`。已将预置实例中的 814 个世界文件逐项与 ZIP 的 CRC 对照，327,652,807 字节，无缺失、差异或多出文件。JDK 25.0.2、96 项 classpath、资源索引 32 均在。已核对实例实际配置为原生 Vulkan 1920×1080、1 SPP、4 反弹、手动 EV 0、原版距离 3、Voxy 48、关闭采集写入、RR、帧生成、景深、水波和调试视图。诊断 JVM 开关已在 argfile 内。现场检查时无 queue、flight、capture.request 或读回结果。[实例收据](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/instance.json) · [定位命令模板](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-setup.commands)
- **预算决定开跑条件。** 本轮只新增本页，限额 50,000,000 字节。盘点时整个 `D:/biancheng/game` 为 193,108,963,972 字节，距 200 GB 上限 6,891,036,028 字节，包含隐藏项，无跳过的重解析点或读取错误。预置实例占 366,227,997 字节。局部读回二进制为 64 × 2 × 4,896 = **626,688 字节**，另有小型 JSON 与日志。D 的同配置实例中 `.fabric`、`natives`、`tmp` 分别为 31,556,165、16,242,176、9,143,296 字节，三项共 **56,941,637 字节**，尚未计本次存盘、日志与读回。此数是既有运行的实测参照，非冷启峰值上限。下一在线批须另核启动及存盘空间；原 staging 的 1 GB 是准备目录的历史限额。本批不启动，同时无需再复制世界或整实例。

## 原定采样调用（历史记录，当前实例已有结果）

现在即可在 PowerShell 运行这个只读检查，确认实际安装包及队列状态。以下各段共用同一个 PowerShell 会话。

```powershell
$root = 'D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531'
$inst = Join-Path $root 'shore-native'
$roi = Join-Path $inst 'native-temporal-roi'
$pkg = Get-Content -Raw -LiteralPath "$root/package.json" | ConvertFrom-Json
if ((Get-FileHash -LiteralPath "$inst/mods/caustica-0.5.jar").Hash -ne $pkg.diagnostic_sha256) { throw '诊断包不符' }
foreach ($p in @("$inst/queue.txt","$inst/flight.txt","$roi/capture.request","$roi/frames.bin","$roi/frames.json","$inst/roi.stdout.log","$inst/roi.stderr.log")) {
    if (Test-Path -LiteralPath $p) { throw "已有队列、请求、运行日志或结果，请先核对 $p" }
}
```

**下一在线批的第一步**是在主会话明确交还 GPU 并给足该批运行预算后，用现有实例启动一次。模板先传送至西侧，再返回窄岸。末次传送的**脚位**是 `(-27416.5,92.0,36316.5)`，实际**眼位**应为 `(-27416.5,93.62,36316.5)`。晴天，时间锁 6000。探针从实例目录消费 `queue.txt`；此次不投递飞行或整帧录像队列。

```powershell
$jdk = 'C:/Program Files/Java/jdk-25.0.2/bin/java.exe'
Copy-Item -LiteralPath "$root/shore-setup.commands" -Destination "$inst/queue.txt" -ErrorAction Stop
$env:TEMP = "$inst/tmp"
$env:TMP = "$inst/tmp"
$env:LOCALAPPDATA = "$inst/local-app-data"
$client = Start-Process -FilePath $jdk -ArgumentList '@launch.args' -WorkingDirectory $inst -WindowStyle Hidden -PassThru -RedirectStandardOutput "$inst/roi.stdout.log" -RedirectStandardError "$inst/roi.stderr.log"
```

看到本次日志的 `ROI_READY` 后，核对实际 RT 输出 1920×1080 和两条 OWNER 眼位。对照 #881 的连续水点 `(-27413,62,36316)` 为原版、窄岸点 `(-27504,62,36316)` 为宏 L1。确认朝向、画面停稳后只触发一次。以下命令分阶段执行，等保存消息后才退出。

```powershell
# 到位后触发 64 个 RT 帧
New-Item -ItemType File -Path "$roi/capture.request" -ErrorAction Stop
```

```powershell
# 日志出现 Saved native temporal capture，且两个结果均存在后
if (!(Test-Path -LiteralPath "$roi/frames.json") -or (Get-Item -LiteralPath "$roi/frames.bin" -ErrorAction Stop).Length -ne 626688) { throw '采样输出不完整' }
[IO.File]::WriteAllText("$inst/roi-exit.tmp", "exit`n")
[IO.File]::Move("$inst/roi-exit.tmp", "$inst/queue.txt")
$client.WaitForExit()
python -B 'D:/biancheng/game/Caustica-test-outputs/worktrees/C/tools/voxy-performance/native_temporal_roi.py' $roi
```

完成判据为正常存盘退出，`frames.json` 中 64 个编号连续、眼位和朝向符合 #881、投影与视图旋转稳定，检查实际的 `temporalEnabled`、RT 和读回错误日志。每区核对 4,096 个像素帧与至多 4,032 对相邻像素，报告历史分支、排除原因以及线性 HDR 的混合前后变化。已在内存用 64 帧全零固定输入走通复算器，两区各有 64 个历史关闭样本、4,032 个历史接受样本，零缺口；GPU 实际数据仍为空。若机位或读回不合格，保留原日志并正常退出，单列本趟结果。[采样布局和判读方案](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/plan.md)
