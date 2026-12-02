# Voxy 实机回归与东岸闪烁诊断

## a097df5 高楼慢速实拍结果

**近端原版与 Voxy 双向通过本批原生实拍。L1/L2 去程和固定停稳有相邻原图，回程仍缺切换后的原帧。** 三趟均正常存盘，最后一趟于北京时间 **00:57:05** 关闭 Voxy，GPU 已交还。

- **近端原版与 Voxy 细网格。** 固定观测点 `(-27656,152,36316)`，晴天锁定时间 6000，实际眼位 X=−27680.5、Y=123.62，名义速度 4 格/秒。20 FPS 去程 #210→211 原版接到 Voxy 细网格，回程 #462→463 恢复原版，两边各有四帧连续原图。高楼主体轮廓、成排窗列和白色阳台保持可辨。Z=36443.28、36447.77、36452.26 三处各停约 6 秒，每处三帧。第一、二处为原版，第三处为细网格。[去程切前](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-d97a729-terrain-rr/screenshots/b-a097df5-native-native-move-000210.png) · [去程切后](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-d97a729-terrain-rr/screenshots/b-a097df5-native-native-move-000211.png) · [首趟实拍与停点](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/run.json)
- **L1/L2。** 10 FPS 去程 #157→158 的实际发布混合权重由 117 升到 177，两边各四帧连续原图。楼体外轮廓与成排窗列接续，局部窗格仍有粗化。三个停点 Z=36491.49、36505.96、36520.44，稳定权重为 69、129、177。仅记录归属的完整往返在回程 Z≈36495.49 记录到发布 147→87。两次补拍的累计编号原帧限额均在回程切换前触发，第三趟最后原帧的权重为 147。后续直接针对 Z≈36495.49 的已确认回程切点，给至少六张连续编号截图预留在途空间。[去程切前](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-d97a729-terrain-rr/screenshots/b-a097df5-native-macro-r2-move-000157.png) · [去程切后](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-d97a729-terrain-rr/screenshots/b-a097df5-native-macro-r2-move-000158.png) · [停点与 147→87 轨迹](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/macro-r2.json) · [回程原帧预算收据](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/macro-back-r3.json)
- **输入与容量。** 普通 `a097df5` SHA-256 `8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec`。D 的累计预算探针 SHA-256 `7fe16225f6c91db30e4f3daad2e929f831d8fb4bcedd5c27afc4957aef8941b3`。独立实例的 814 个冻结文件逐项 CRC 一致。三趟实机均为原生 1920×1080、1 SPP、4 反弹、手动 EV 0、原版 8 与 Voxy 128。88 张编号原图全部通过文件尾、尺寸及字节数核验，共 **227,547,223 字节**。实例和本批证据净增 **295,926,533 字节**，低于 350,000,000 字节。前两趟于 00:50:44、00:54:38 关闭 Voxy，最后一趟于 00:57:04 保存全部维度，00:57:05 关闭 Voxy，三个客户端进程均已退出。[原帧对照图](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/tower-near-l12-comparison.jpg) · [容量账本](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/evidence-index.json) · [最后存盘日志](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/client-macro-back-r3.log)
- **待验范围。** B 仍需原生 L1/L2 回程原帧、细网格与宏网格动图、远端 L2/L3 与 L3/L4、小幅移动及 RR 全套。E 的 256 档停稳、红桥和远景轮廓按现有路线排队。东岸 64 帧与数值上界适用于普通 `342a531` 的原生固定机位。最终普通包的 C1–C5 待复验。

## a097df5 高楼慢速复拍接手点

GPU 顺序为 A 当前批次 → D 追加的 RR 窄岸逆向短线 → B 高楼慢速。D 已通过的无 Voxy 旧内 4° 机位属于前一批。追加短线退出后，B 使用普通 `a097df5`、独立实例和 D 的累计编号原帧预算探针，测试上限为 350,000,000 字节。实际执行见上节。

B 找到一个没有旧实拍产物的预置岛屿目录。开跑前逐项核对该副本的 814 个冻结成员、产品 JAR、原帧探针和启动路径。编号 PNG 跨路线共用 215,000,000 字节硬限额。录制时限制到 20 FPS，路线仍为约 4 格/秒。先走不写原帧的往返来定位两处实际发布，再按各方向开窄窗口，并在每处前、中、后停约 6 秒留原图。参与本次判读的窗口、轨迹和截图均使用本版本名称。[复拍入口](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/run_tower.py)

A 的 128 档首对已存盘结束，D 追加的 RR 窄岸去回程已确认双向发布与相邻原帧，00:43:56 存盘。B 已在全量校验通过的独立实例启动。启动前游戏目录为 195,485,076,212 字节，距 200 GB 总上限余 4,514,923,788 字节。[D 追加短线](rt-regression-status.md) · [B 实装输入核对](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a097df5-near-native-350mb/preflight.json)

## B6 混合前输入追踪

源码追踪在 A 的短前台探针和 128 档首对期间进行。A 确认客户端、测帧和运行器退出后，完成以下 CPU 定向复核。现有 64 帧覆盖原生固定机位。B 的动态与 RR，以及最终候选的 C1–C5 按下文状态排队。

- `342a531` 原生同尺寸下，RR 与相机 jitter 均关闭，`rrOutput` 由光追颜色做 1:1 blit。Pass A 先写相机介质前缀并入队路径，同时输出首击导引。Pass B 从同一队列复查命中和续射，写入 `prefixRadiance + frameRadiance / spp`。捕获的颜色位于这个求和之后。[调度与 blit](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/src/main/java/dev/comfyfluffy/caustica/rt/RtComposite.java:1126) · [Pass A](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/shaders/world/world_primary.rgen.slang:277) · [Pass B](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/shaders/world/world.rgen.slang:427)
- 光追里仍有每帧变化的输入。Pass A 的四段体积光影子采样使用帧号。Pass B 使用逐帧种子采样太阳软阴影、方块光 RIS、BSDF 续射和路径终止。配置开启空气雾和体积光，关闭云与水波，固定晴天正午。静止墙面选区主面法线为 +X，正午太阳中心的 X 分量为零。[体积光采样](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/shaders/world/air_volume.slang:101) · [Pass B 表面光照与续射](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/shaders/world/world.rgen.slang:299)
- **复算把墙面主要波动缩小到 Pass B 的其他光照贡献。** 49 个主面像素的反投影落在 X=−27517。对应冻结方块 `(-27518,78,36320)` 的 L0–L4 都是雪块，本趟使用原版材质。按固定正午参数、读回反照率与粗糙度，给相机体积光、首击太阳 BRDF 和首击背光散射合计预留约 **0.116579** 的线性 RGB 帧间变化，再加 0.003906 的 FP16 舍入裕量，合计上界 **0.120486**。实测平均为 **0.273560**，按这些输入推导其余贡献的平均绝对变化至少为 **0.153074**。单通道最大变化为 6.541489。现有证据把高波动缩小到方块光 RIS 或续射所带回的光照，具体贡献仍缺同帧分项。树缘当前只定位到光追合成输出。[数值与冻结页](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/wall-input-bounds.json) · [可复算入口](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/trace_input_bounds.py)
- **最小对照验证口径。** 同一机位再读取 Pass A 写入的前缀和 Pass B 首击的 RIS、后续路径各自的线性 HDR，和最终 `rrOutput` 沿同一帧号核对。保持 1 SPP、原生、固定眼位和同一光照条件，先验证各项相加能复现正式颜色，再检查逐项变化。档位开关会改变路径与随机数消耗，同帧分项保留了既有采样条件。当前尚无单项缺陷被实测锁定。

## 12 月 2 日修正后的实机与复算结果

**树冠与墙面均命中目标。停稳时的亮度波动已出现在光追 HDR 输入中，原生时域混合将两区的平均变化压低约八成。** 两块各 8×8 的区域覆盖 RT **1097–1160**，64 帧连续，眼位、朝向、投影和视图旋转恒定。每块 4,096 个像素帧均通过 FP16 写回复算，历史在全部帧可用。深度、运动向量、反照率以及法线与粗糙度在时间上均保持稳定，复算未出现历史失效、深度拒绝或重投影越界。[复算 JSON](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/native-temporal-roi-png-v2/replay-result.json) · [帧清单](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/native-temporal-roi-png-v2/frames.json) · [原始读回](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/native-temporal-roi-png-v2/frames.bin)

- **坐标。** 树冠的 Vulkan 原点 `(1196,950)` 对应 PNG `(1196,122)`，墙面 `(924,677)` 对应 PNG `(924,395)`。按手动 EV 0 复现实际 AgX，再反转局部行序。与六张正式原图均值相比，两区 RGB 平均绝对误差为 2.32、8.35 /255，原先误采的水域位置为 51.01、73.71 /255。树冠若沿用 GPU 行序，误差为 57.92 /255，可清楚区分上下。墙面单块颜色的方向判别较弱，采用同一转换与位置反投影来核验。新定位图在 00:26:14 同一眼位和日照采集。[本趟定位原图](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/screenshots/roi-png-v2-anchor.png) · [上下非对称自检](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/coordinate-selfcheck.log)
- **树冠。** 25 个天空像素的输入和写回均无变化。其余 39 个有表面命中的像素提供 2,457 对相邻样本，线性 RGB 平均绝对变化从 0.041582 降到 0.007360，下降 82.3%。全区为 0.025339 → 0.004485，368 个像素帧发生历史夹取。
- **墙面。** 49 个像素均命中世界 X=−27517 平面，法线为 +X。该平面 3,087 对相邻样本的线性 RGB 平均绝对变化从 0.273560 降到 0.049814，下降 81.8%。8×8 全区还覆盖其他面向。全区为 0.286481 → 0.052037，870 个像素帧发生历史夹取。这两处固定选区的证据将波动定位到时域混合前，尚缺对具体光线路径的拆分。B6 的普通包 RR 同位和动态往返仍待验。
- **交班与预算。** 大气组末地首批最后一个客户端于 00:23:27 关闭。C 复用既有实例，Flight 的 164 条完整行全部匹配 #881 的眼位、朝向和 12 个逐格发布值，触发前连续核对 12 行。00:26:13 写出读回，00:26:17 保存全部维度，00:26:18 关闭 Voxy，JVM 退出码为 0。**GPU 于 00:26:19 交还，D 可接续。** 启动前游戏目录为 193,981,624,675 字节，距 200 GB 上限余 6,018,375,325 字节。在线批的诊断根目录净增 **14,578,210 字节**，运行轮询峰值 **36,062,641 字节**，预算为 600,000,000 字节。既有实例已恢复原安装 JAR，两次诊断的原始数据分别保存在各自目录。[启动与预算收据](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/capture-run.json) · [实际存盘日志](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/roi-png-v2.stdout.log) · [逐格轨迹](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/shore-native/roi-png-v2-hold.tsv)

## 12 月 2 日 C 诊断打包与执行交接

主会话安排的顺序为 **A 256 档七圈 → 大气末地首批 → C 修正 ROI → D 短程**。本组以 A 的客户端和测帧退出作为离线工作的起点，以大气组实机退出作为在线采样的起点。

A 计帧期间已保存三个脚本。坐标自检直接读取打包的两块区域定义，按不对称像素编码检查每个采样点和首尾行。A 正常存盘、客户端与测帧退出后，第一条 CPU 命令为 `python -B build.py`，在诊断包目录执行。[打包入口](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/build.py) · [单次采样入口](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/run_capture.py) · [离线复算入口](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/analyze_capture.py)

**修正版已通过离线验证。** A 第 33 趟于 00:18:55 保存全部维度，00:18:56 关闭 Voxy。A 组确认本趟客户端和测帧退出后，C 用 JDK 25.0.2 编译局部读回。最终 `caustica-342a531-roi-png-v2.jar` 为 21,496,011 字节，SHA-256 为 `f1e8966f1a4a3f50518de6ba15a14665f7666ecdd43a74afaaa27ad294bb78a4`。普通包与诊断包的 382、387 项 ZIP CRC 均通过，22 个 SPIR-V 逐字节一致。与首版诊断包的差异均在五个局部读回类中。[A 七圈记录](formal-status.md) · [修正版 JAR](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/caustica-342a531-roi-png-v2.jar) · [打包核验](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/package.json)

- `RtNativeTemporalCapture` 从 PNG 顶边和区域高度计算 GPU 顶边，树冠为 950、墙面为 677，再按各平面的 halo 外扩。schema 2 同时记录 GPU 坐标与目标 PNG 顶边，使用独立输出目录 `native-temporal-roi-png-v2`；复算器可读取原 schema 1 与修正版。新增 CPU 自检源码，用每行每列均不同的像素编码核对两区的 0、1、4 像素 halo 与上下边界。[读回实现](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/src/main/java/dev/comfyfluffy/caustica/rt/RtNativeTemporalCapture.java) · [定位自检](/D:/biancheng/game/Caustica-test-outputs/worktrees/C/tools/voxy-performance/NativeTemporalRoiCheck.java)
- 自检用编译产物和最终 JAR 各运行一次，验证 840 个非对称像素位置，覆盖两区的 0、1、4 像素 halo。旧 schema 1 读回也已在更新后的复算器上验证。`run_capture.py` 临时装入修正包，以原 #881 的逐格归属验收机位，触发一次 64 帧请求，另保存一张同会话定位 PNG。脚本在正常退出后恢复实例原 JAR，采样目录供 `analyze_capture.py` 复算。[逐行自检日志](/D:/biancheng/game/Caustica-test-outputs/native-temporal-roi-342a531/png-v2-package/coordinate-selfcheck.log)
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
- **B6 东岸停稳未通过。** 普通 `342a531` 有上述原生六帧对照。修正探针的 64 帧和 Pass B 输入定位见上文。普通包 RR 同位静止与短程往返仍待验。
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
