# 本轮实机验收

2026-11-26 已从 `2412657` 恢复。A–E 的开发工作树在 `D:\biancheng\game\Caustica-test-outputs\worktrees\` 下，分别以组名命名。暂停时的安装包、窗格突变连续帧和原始证据映射见[暂停交接](pause-2026-11-26.md)。

### 恢复后的 256 档实拍与性能

11 月 26 日晚在同一观察点重拍，`2412657` 的塔身、屋顶和树线可以分别辨认，五处地标均已连续驻留两秒。真雪峰模型顶投影在 (996,497)，其上方原 L4 中心在 (995,495)。水面下方的平直截面与冻存记录的边界重合。[同机位两张全景和原尺寸裁区](D:/biancheng/game/Caustica-test-outputs/integration/observer-256-d97a729-2412657.png)

同晚 256 档普通包首对各完整飞行 96 秒。`d97a729` 与 `2412657` 的 P95 分别为 9.813、10.862 ms，P99 为 10.346、12.917 ms，各有 0 个超过 50 ms 的长帧。旧版在玩家取得控制后的 35–58 秒静止窗口内 P95 为 9.588 ms，候选为 11.239 ms。飞行过程中两版 GPU 利用率中位数均为 100%。这次单对测量未达到要求。候选路线尾段与一次短 CPU 打包诊断最多重叠数秒，正式三档配对须在锁包后独占执行。[基线逐次记录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/anchor-d97a729-ridge-256/summary.json) · [候选逐次记录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/anchor-2412657-ridge-256/summary.json)

### 高楼原版到 Voxy 的交接实拍

候选 `1c21512` 包含细网格与宏网格的排队修复 `85cbdc4` 和宏瓦片共享顶点 `014c018`。红桥仍有 5,368 个三角形，上传字节从 450,916 降至 368,932。标准 Gradle 离线构建与 97 项 JUnit 通过。JAR 大小为 21,458,691 字节，372 项 ZIP 校验通过，交给 B 的安装包与 Gradle 输出逐字节相同。OpenSpec 严格校验 3 项通过。[阶段安装包](D:/biancheng/game/Caustica-test-outputs/integration/caustica-1c21512.jar) · [构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-1c21512.log)

在同机位的 256 档稳定画面里，基线的一片绿色方块现在能分出树冠、楼体和斜坡。原生高楼去程的两个目标区段相隔约 4.52 秒交接，旧的两个区段同时消失已消除。左侧数层窗框仍在原生第 1055→1056 帧一起消失，回程第 1308→1309 帧一起恢复；DLSS-RR 第 376→377 帧及第 472→473 帧复现同一现象。这个版本的移动清晰度**未通过**。[远岛原尺寸局部](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/1c21512-pairs/observer-256-1c21512/far-island.png) · [原生第 1056 帧前后](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/1c21512-pairs/native/mosaic-near/-27658_152_36323-f1056.png) · [RR 回程第 473 帧前后](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/1c21512-pairs/rr/mosaic-near/-27658_152_36323-f473.png)

### 离开采样窗口后的光源和构建耗时

C 在 `2412657` 两份独立实例复现了发光面残留。东移停稳后，光源表都比已发布几何多 4 段、105 个面；其中控制组在移动途中一度多出 91 段、2,629 个面。区段从驻留集合提前移除后，原先的释放条件会漏掉它仍占用的光源槽。`f010038` 在释放已发布区段槽的同时移除相应光源。[现场数据和相同停稳机位](evidence/compat-mask/paired-2412657.md)

同一组对照里，测试变体给 72 个已完全被细网格遮蔽的宏实例设置了零可见掩码。12 个离开再返回的实例均能按 0→255→0 恢复。控制与变体平均为 101.01、101.05 FPS，P95 为 10.76、13.45 ms，GPU 时钟中位数为 2235、2100 MHz。该诊断没有给出性能收益，当前产品沿用原有实例掩码。

`aa0fea8` 合并上述光源修复以及 `a3184fd` 的宏瓦片读页优化。冻结回放中去程海床构建耗时从 5.354 降至 4.145 ms，外圈森林从 5.346 降至 3.745 ms。49 组网格所有输出数组相同。该集成 JAR 为 21,459,120 字节，372 项 ZIP 校验与 99 项 JUnit 通过，已逐字节核对 Gradle 输出。光源残留实机复测、P95 及三档最终验收待同包运行。[CPU 原始回放和计时](evidence/distant-surfaces/macro-page-cost.md) · [集成安装包](D:/biancheng/game/Caustica-test-outputs/integration/caustica-aa0fea8.jar)

在 `aa0fea8` 上按上述东移与回程复测，74 个实机样本的多余和缺失发光面均为零。各停稳点均按各自已发布的真实几何核对；两包的真实发光总数不同。这项通过结论限于已卸载区段的光源残留。[发光面逐阶段核对与原始日志](evidence/compat-mask/light-regression-aa0fea8.md)

### 同一窗面内的近远交接

`1c73570` 在已发布细网格与宏网格同时覆盖的区段里，以世界坐标对齐的 4×4×4 格决定所有权。高楼去回程跟踪了 14 个窗框探点。原生单帧至多有 2 点交接，RR 去程为 3 点、回程为 2 点。左侧窗列在基线同一位置出现绿色方块，候选中已能看见各层窗沿。红桥两处栏杆在返回时均恢复到原版。RR 停住后，宏网格仍约需 1.5 秒才能追上目标；完全进入远侧时部分窗带残缺，远景清晰度继续修复。[原生基线和候选同机位](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/1c73570-pairs/native/out-formal-baseline/facade.png) · [RR 停住的首、中、末帧](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/1c73570-pairs/rr/out-hold.png)

本次阶段包为 21,470,520 字节，374 个 ZIP 条目通过 CRC 校验，与 Gradle 构建输出逐字节一致。完整 JUnit 共 102 项通过，OpenSpec 严格校验 3 项通过。[阶段 JAR](D:/biancheng/game/Caustica-test-outputs/integration/caustica-1c73570.jar) · [构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-1c73570.log)

在远端原生第 1170 帧的同一组视线中，基于冻结存档的 271 条窗面射线有 132 条被旧宏网格挡错。`be34a70` 保留真实阳台，在包含窗玻璃的区段恢复凹陷立面，正确命中从 139 升到 268。扩大到整幅 1,056 条射线，误判玻璃从 32 降至 15，窗面向前错出超过一格的从 71 降至 18。两块高楼瓦片的三角形由 17,218 增至 23,058，红桥和 128 档屋顶的三角形数持平。产品包 `6dabc1b` 经完整 Gradle 构建，104 项 JUnit、375 个 ZIP 条目及 3 项 OpenSpec 严格校验通过；窗带的实拍和飞行性能另行验收。[逐射线复现与构建耗时](evidence/distant-surfaces/recessed-windows.md) · [阶段 JAR](D:/biancheng/game/Caustica-test-outputs/integration/caustica-6dabc1b.jar)

### 11 月 27 日远端窗带复拍

实机原生 1920×1080 的两个远端机位中，`6dabc1b` 恢复了 `1c73570` 上断成斑块的横向窗带。眼位分别为 `(-27680.5, 123.62, 36517.4600)` 与 `(-27680.5, 123.62, 36538.5)`，朝向和俯仰分别为 `(-172.91687°, -8.10706°)` 与 `(-173.5748°, -7.3659°)`，前后各对的相机和已发布层级都一致。目标窗格 `(-27658, 152, 36323)` 两处均归 L2 瓦片，过渡权重分别为 166 和 228。完整立面可辨，最远处的屋顶栏杆仍较细网格简化。[第一机位原尺寸对照](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/6dabc1b-short/pairs/native/F1126/facade.png) · [第二机位原尺寸对照](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/6dabc1b-short/pairs/native/F1170/facade.png)

DLSS-RR 原路回程时，宏面持续驻留。任务 39831 在第 1717 帧发布普通细网格，14 个探点短暂全部切到细网格。任务 39862 在第 1722 帧发布混合布局，当时这些探点都应由宏网格负责，因此 14 点同帧切回宏网格。前后窗带和楼体轮廓均可辨。原生短批未复现这一整段切换，两次停稳均保持 6 个细网格探点、8 个宏网格探点。原生和 RR 的回程停点仍分别有 265、146 个完全由宏网格接替的细网格区段参与 TLAS，实拍时对应宏面均已发布。

### 回程细网格发布的实机修复

`cbe2cce` 在回程派发时准备混合细网格，完成时再次检查相机和已发布宏面。旧故障区间 Z=36520.0–36511.0 中，RR 的 34 张和原生的 33 张连续原帧里，14 个窗点始终由已发布宏面覆盖。新细网格完成时没有抢占整段，继续靠近后多个窗点逐步回到细网格。原生回程停点的实际 TLAS 省去 174 个完全由宏面接替的细网格区段，共 168,828 个三角形，保留仍负责画面的 373 个带外细网格区段。远窗保持可辨。屋顶栏杆在原生第 1030→1031 帧仍局部填实，与已定位的薄玻璃接管一致。[回程逐帧、坐标与实际实例统计](evidence/visuals/cbe2cce-handoff.md)

`6dabc1b` 的东岸固定点已在原生和 RR 补齐 12 条高度。连续水 L1 为 Y=62.8889，窄岸 L2 端为 Y=64 的实心，L1 端为 Y=62.8889 的水面。原生近端补拍的 10 张同机位原帧中，连续水点均由细网格覆盖，窄岸点均由宏 L1 覆盖。完整移动和光追回归跟随最终候选。[东岸实际三角形高度、原图与路线](evidence/rt-regression/6dabc1b-shore.md)

### 屋顶薄玻璃的接管

原生第 1030→1031 帧的屋顶开口，实际命中浅灰色玻璃板 `(-27630,173,36326)`。旧宏网格把前后面放在相差整一格的边界上，并使用不透光的材质。新网格只处理周围有记录且开敞的直板，保留烘焙模型的 1/8 格厚度。55 条冻结场景视线全部先后命中两面介电玻璃，后方命中逐点相同。四组 L1/L2 岸线网格数组相同。该东片增加 306 个三角形和 20,352 字节，热构建 CPU 中位由 5.86 ms 升为 7.16 ms。[冻结几何、视线和岸线结果](D:/biancheng/game/Caustica-test-outputs/macro-windows/roof-pane/product-8b01129/results.md)

集成候选 `4332496` 标准 Gradle 构建成功，106 项 JUnit、382 个 ZIP 条目 CRC 与 3 项 OpenSpec 严格校验通过。JAR 为 21,489,588 字节，与 Gradle 输出逐字节相同。[阶段安装包](D:/biancheng/game/Caustica-test-outputs/integration/caustica-4332496.jar) · [构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-4332496.log)

原生和 DLSS-RR 在原路线分别双向经过故障点，接管前后都能透过薄玻璃看到天空。原生去程与旧故障使用相同宏相位，中心像素在换层前后均为 RGB (113,147,169)。右柱内侧和下沿在四个切换对保持连续。RR 回程最外柱边的六个天空色样本位置一致。远窗同机位的原发布权重 166 和 228 下，横向窗带仍可辨。[四组连续原帧、机位与取样口径](evidence/visuals/4332496-roof.md)

### 256 档飞行中间接光照的实际工作量

11 月 27 日晚的有效普通包单对测试采用同一路线和冻结快照。`d97a729` 到 `cbe2cce` 的 P95 为 11.0451 → 11.0872 ms（+0.38%），P99 为 11.8004 → 12.3638 ms（+4.77%），两版均无超过 50 ms 的帧。16.7 ms 内的帧占比为 99.770% → 99.706%，33.3 ms 内为 99.990% → 100.000%，整机显存峰值为 2258 → 2767 MiB。两趟起飞前与回程后五处地标均实际驻留。路线 GPU 利用率中位数都是 100%，核心时钟中位数为 2145 → 2085 MHz。该包本次未达到 256 档 P95 的 10% 降幅，正式三档及长跑还需按同一最终包测量。[普通包配对、原始实例和设置](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/ordinary-cbe2cce-comparison.json)

11 月 27 日的普通包 `6dabc1b` 跑完全程 96 秒，9,500 个呈现间隔的 P95 为 11.055 ms、P99 为 12.353 ms，0 个超过 50 ms，最长 38.582 ms。当天的 `d97a729` 飞行中有一次窗口恢复及一次失败呈现，配对差值留空。两版起飞前和回原点后五处地标均由 Voxy 瓦片驻留，末次记录待办为零。[逐次结果、GPU 温度与中断记录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/ordinary-6dabc1b-comparison.json)

在同机同路线的分段计时包中，`d97a729` 到 `1c21512` 的飞行期间间接光照 GPU 中位数由 4.200 升至 4.679 ms，主射线由 1.332 降至 1.204 ms。另启动两个独立客户端，仅在选定帧的稀疏像素上统计实际进入的着色分支。两版共 242 条记录通过计数守恒检查。候选整趟的局部光源网格命中比例由 11.69% 升至 43.31%，每像素局部候选数从 0.330 升至 1.254，12 个时段全部增加。间接阴影射线由每像素 2.435 升至 2.573，其中水下定向散射采样由 1.877 升至 1.987。后续单变量对照使用同一材质和路程，测量局部光源读取和水中投影的实际耗时。[GPU 分段对照](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/six-diagnostics.md) · [逐时段采样与守恒检查](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/indirect-work-results.md)

11 月 27 日晚单变量对照的三趟飞行均完整呈现。局部光源读取变体的间接 GPU 中位数为 4.486 ms，共同控制为 4.466 ms，P95 由 10.609 升至 10.662 ms。天空查表的间接中位数为 4.399 ms，P95 为 10.504 ms，P99 由 12.448 降至 11.727 ms。天空变体的核心时钟中位数比控制高 30 MHz，两处天空原图的 8 位最大通道差 P99 均为 1。两个变体保留为诊断包。[逐段 GPU 时间、时钟、帧间隔和同机位核色](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/nov27-stages-alias-sky-vs-control.json)

第二批的同一 `1c21512` 控制包两趟 P95 分别为 10.6094 和 11.5885 ms。与频率中位同为 2085 MHz 的后一次控制相比，水体 SER 变体的间接 GPU 中位数由 4.5549 降至 4.2317 ms，12 个路段均下降，整帧 P95 为 10.3948 ms，无超过 50 ms 的帧。展平续段循环的间接中位数为 4.1710 ms，12 个路段均快于两次控制，核心频率比控制高 90–120 MHz，出现一次 156.602 ms 长帧。水体 inline query 和另一宏面着色变体留作诊断。一个目录元数据查询可能与续段变体的静止预热重叠，96 秒飞行窗口未重叠。[五趟逐次结果、频率、原图和诊断设置](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/nov27-stage-second-results.md)

候选 `02c929e` 合入水体 SER 分组和续段循环调整，两种 raygen 均保留原有随机数和射线顺序。标准 Gradle 构建、106 项 JUnit、382 个 ZIP 条目 CRC 和 3 项 OpenSpec 严格校验通过。21,489,711 字节的安装包与 Gradle 输出逐字节相同，相对 `4332496` 仅两个世界 raygen SPIR-V 条目不同。[安装包](D:/biancheng/game/Caustica-test-outputs/integration/caustica-02c929e.jar) · [构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-02c929e.log)

256 档锁包诊断按 `02c929e`、`4332496` 的顺序各飞行 96 秒，两趟均完整提交、无窗口恢复。以 `4332496` 为对照，P95 由 11.0332 降至 10.4235 ms（−5.53%），P99 由 12.2939 降至 11.8159 ms（−3.89%），12 个等长航段中分别有 11、10 段降低。两包均无超过 50 ms 的帧，峰值显存为 2521 → 2517 MiB。五个固定地标在两趟出发与返回均实际驻留，层级依次为 L3、L3、L4、L4、L4。核心频率中位为 2115 → 2220 MHz，整卡功耗中位为 78.84 → 83.52 W，GPU 温度中位约 86.3 °C。单次差值落在前一阶段两次同包对照的 P95 波动内，因此用 `02c929e` 开始同包验收，性能按 `d97a729` 的正式配对结果判定。[实际封包标识、逐趟数据及驻留](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/ordinary-02c929e-reverse-evidence.json)

### 02c929e 存档、维度与立面复测

C1–C3 通过。基线已经正常的双塔采集、拆除、跨 JVM 恢复、关闭采集和移除可选模组后的近景光追在本包仍正常。本轮修复的换维度残影未复现，进入末地的首张世界原帧及随后 74 张均没有旧红塔残留，回主世界后红塔恢复。视距 3 和 8 同机位的实际立面来源分别为 Voxy 细分段和原版，两次都能辨认窗框、窗格和白色阳台，旧亮绿横条未出现。该固定立面用例通过，动态过渡由 B 验收。另有 74 个 `activeLights()` 实机样本均与驻留几何一致，没有残留或缺失发光面。[截图、原帧、存档、进程日志与复现设置](evidence/compat-final/result.md)

### 02c929e 正式配对首批

对照 `d97a729`，三档各完成一对 96 秒飞行。实际执行顺序为 128 基线→候选、256 候选→基线、48 基线→候选。六趟都完整提交，未发生窗口恢复、失败提交或超过 50 ms 的帧。Minecraft 26.2 的 `maxFps=260` 对应 Unlimited，活动窗口在此值下跳过限帧调用。[逐趟呈现间隔、显存和温度频率](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-02c929e-first-six-progress.json)

- 48 区块，P95 为 11.3156 → 11.7165 ms（+3.54%），P99 为 11.9141 → 12.5421 ms（+5.27%）。16.7 ms 内为 99.78% → 99.71%，33.3 ms 内为 100.00% → 99.99%，整卡显存峰值为 2496 → 2476 MiB。
- 128 区块，P95 为 10.8738 → 11.6287 ms（+6.94%），P99 为 11.6171 → 12.4059 ms（+6.79%）。16.7 ms 内为 99.78% → 99.75%，33.3 ms 内为 99.99% → 100.00%，整卡显存峰值为 2285 → 2517 MiB。
- 256 区块，P95 为 10.0323 → 10.5627 ms（+5.29%），P99 为 10.5122 → 11.5945 ms（+10.30%）。16.7 ms 内为 99.89% → 99.79%，33.3 ms 内两版均为 100%，整卡显存峰值为 2272 → 2785 MiB。

首对中，128 和 256 区块的 P95 以及三档 P99 均越过各自阈值。全场景结论仍需每档另外两对及首显、热缓存和长跑证据。

### 11 月 29 日追加的持续噪点与闪烁

用户反馈画面有大量噪点并持续闪烁。已安排在原生和 DLSS-RR 下分别保留同机位的停稳连续帧，核对近处固定表面、远景、水面、场景亮度和地形实际发布。D 原生实例配置为 1 SPP、DLSS-RR 关闭、景深关闭和手动曝光。当前产品的原生路径把光追结果以 1:1 复制到显示阶段，显示着色器的时域混合由景深开关启用；实际抖动范围及与基线的差异仍以实拍为准。RR 对照同时查看输入抖动、运动向量与历史重置。[NVIDIA Ray Reconstruction 集成核对项](https://developer.nvidia.com/blog/how-to-integrate-nvidia-dlss-4-into-your-game-with-nvidia-streamline/)

近墙设置机位已经在基线和 `02c929e` 原生 1080p 重现。眼位 `(-27760.5,116.62,36435.5)`，偏航 −90°、俯角 9°，晴天，日志记录 `sunAngle=0.0`。两版分别保存 30 和 31 张固定相机连续原帧。取基线 45–51 帧、候选 49–55 帧，先对每个像素的 8 位 RGB 求均值，再计算相邻帧绝对差。天空 `[760,110,1080,225)` 的平均差均为 0，楼面 `[105,115,282,340)` 为 29.23 → 24.68，树冠 `[400,480,635,655)` 为 20.76 → 23.81，斜屋顶 `[555,805,710,880)` 为 43.75 → 20.46。两包都出现可见的逐帧亮点变化。C 负责验证原生路径复用既有时域处理的诊断候选，待移动和历史重置复测。[基线单帧](D:/biancheng/game/Caustica-fork/build/voxy-rt-d/d97a729/light-native/screenshots/wall-setup-base1.png) · [候选单帧](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/02c929e-full/light-native/screenshots/wall-setup-final2.png)

同一 `02c929e` 的窄岸回程停点，眼位 `(-27416.5,93.62,36316.5)`、偏航 90°、俯角 19°，各模式在约 3 秒内保持相同镜头和 12 个观测点的发布状态。等时距原图的全幅亮度绝对变化均值在原生为 16.405、DLSS-RR 为 0.794，P95 分别为 101、3。原生上远景区域均值为 53.242。数据来自游戏主渲染目标，确认已复现的闪动出现在实际渲染画面内。[逐帧记录、区域与数值](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/02c929e-full/flicker-evidence.json)

两种模式的近墙遮挡、连续海面、窄岸 L1 水 / L2 石端点，以及旧上限内外的离屏倒影和低太阳投影均保留。水面与影带在已核对的相邻过渡帧中连续。D 已保存五条运动路线的原帧和单调时戳，待编码成片。原生停稳闪动由 B6 跟踪。[原生画面和坐标](evidence/rt-regression/02c929e-d1-native.md) · [DLSS-RR 画面和坐标](evidence/rt-regression/02c929e-d2-rr.md)

独立诊断 `c8acd08` 复用现有显示时域混合，在原生 1920×1080、关闭 RR 与景深时启用。诊断 JAR 与 `02c929e` 的 382 个条目逐项对照，只有 `RtComposite.class` 内容变化。用同一诊断 JAR 的 JVM 开关做关／开的实机对照，原始渲染采样数与画质设置相同。[安装包差异及开关](D:/biancheng/game/Caustica-test-outputs/native-temporal-c8acd08/package.json)

F1126 原生 1 SPP 使用原版视距 8、Voxy 128、手动 EV 0。实际眼位 `(-27680.5,123.62,36517.4600)`、偏航 −172.91687°、俯仰 −8.10706°。两个实例各保持静止约 6.58 秒，窗区 14 个观测点的驻留一致。开启时域混合后，16 张稳态原帧的相邻亮度差整图 6.438 → 1.501，窗框区 19.029 → 4.387，树冠 21.085 → 5.164，天空均为 0。固定水面 1.681 → 0.426，桥倒影 3.692 → 0.845。窗框仍可辨，窗区均值提高约 4.9/255，刚停止转向的楼立面略软，约半秒后收敛，抽查未见持续的第二套窗框。回程停稳后，两组都出现 14 个窗点同帧从 L1 到 L2 的发布。该处的实际画面、发布范围与成因另由 B 追查。[关闭原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/native-temporal-diagnostic/instances/off-retry/screenshots/mosaic-near-temporal-cycle-000609.png) · [开启原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/native-temporal-diagnostic/instances/on/screenshots/mosaic-near-temporal-cycle-000599.png) · [原始记录和复现](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/native-temporal-diagnostic/result.md)

回程的 14 个窗点都属于宏瓦片 `(-27712,128,36288)`。相机停稳后两趟分别约 792 ms 和 846 ms 发布新网格。名义层级 L1 → L2，实际网格仍为 2 格，主窗点混合权重从 135 升至 166/256。关闭时域混合的同机位相邻原图，亮窗框重合度 99.1%，差异集中于少数边缘和楼底。主要窗带、横框和屋顶栏杆连续。原始探针记录了已发布相位，任务排队与构建各自耗时无独立记录。[两趟发布前后原图与相位](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/native-temporal-diagnostic/return-publication.md)

首次关闭组因已启用可选帧统计时调用的 `terrain.lightGridPublish` 未注册而中断。两组共同关闭该统计选项后完成采集，独立逐帧探针完整。`3d87e75` 补齐四个实际调用的指标名，字面量调用与注册表已核对，启用统计的实机复测随下个集成包进行。[原始崩溃日志](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/native-temporal-diagnostic/instances/off/crash-reports/crash-2026-11-29_23.28.57-client.txt)

C 的同包实拍完成维度往返、第一与第三人称视角切换及 RR 回原生。进入末地的首张实际世界帧无旧红塔，返程首张世界帧无末地残影。实际眼位变化的首帧与关闭诊断的新 JVM 对照一致。RR 日志确认实际 960×540 至 1920×1080，回原生首帧的塔区均值每通道差最多 0.75/255。原生默认启用的产品包仍需构建和同包复拍。[阶段用例、原图和逐帧数据](evidence/compat-native-temporal/result.md)

### 128 区块宏面诊断

独立诊断 `a3017eb` 尝试合并同瓦片的同平面不透明宏面，恢复原有块材质、染色和旧三角形的纹理取样。冻结回放中高楼东片三角数从 20,062 减至 16,818，红桥从 5,368 减至 4,246，水面和薄窗的原有相对顺序、顶点索引及材质保留。定向 Java 34 项测试、SPIR-V 校验及 540 个边界回放通过。此诊断的查表开销和整机收益由 128 区块同包开关配对测量。[冻结页回放](D:/biancheng/game/Caustica-test-outputs/opaque-merge-128-a3017eb/java-on-replay.log) · [边界回放](D:/biancheng/game/Caustica-test-outputs/opaque-merge-128-a3017eb/boundary.json)

11 月 29 日 128 档同包配对，两趟完整飞行 96 秒，均保持四处 Voxy 地标且无超过 50 ms 的帧。开启宏面合并后 P95 为 10.493 → 10.954 ms（+4.39%），P99 为 11.733 → 12.877 ms（+9.75%），整卡显存峰值为 2,022 → 2,278 MiB，核心频率中位数为 2205 → 2100 MHz。该单对未显示加速，核心频率和队列工作量同时变化。`a3017eb` 保留为独立诊断。[两趟呈现间隔、时钟、工作量与原始实例](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/opaque-merge-a3017eb-128-comparison.json)

### 阶段候选 d577541

`d57754120175bd769df036a10e9f1ae11d016855` 默认启用原生无景深时的时域混合，并补齐帧统计的四个阶段。标准 Gradle 构建、106 项 JUnit、382 项 CRC 与 3 项 OpenSpec 严格校验通过。JAR 21,490,751 字节，与 Gradle 输出逐字节一致。相对 `02c929e` 只有 `RtComposite` 和 `RtFrameStats` 两组类的 7 个条目不同，SPIR-V 逐条相同。[阶段 JAR](D:/biancheng/game/Caustica-test-outputs/integration/caustica-d577541.jar) · [标准构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-d577541.log)

正式候选以无诊断 JVM 参数的 1080p 原生 1 SPP 复拍 F1126。窗区相邻帧亮度差为 4.375/255，与开启诊断的 4.387/255 一致，较诊断关闭降低约 77%。屋顶玻璃在宏面与细网格下透射，旁边立柱和窗台保持遮挡。高楼短程双向接管的抽查帧中窗带连续，停稳后窗框清楚。远端停点的另一次相位更新有逐帧遥测和两端原图，发布瞬间缺一组原帧，列入后续全层级路线。[正式包固定和往返报告](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-d577541-handoff-native-bfirst/bfirst-report.md) · [F1126 正式原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-d577541-handoff-native-bfirst/screenshots/mosaic-near-fixed-windows-000603.png)

`d577541` 的 C1–C4 阶段复测通过。从空记录建红、黄双塔，拆黄塔并重启后只看见红塔，且在原版区块载入前已由 L2 绘制。关闭采集后保留红塔、新区无新页。末地和回主世界的首张世界原帧均没有串入另一维度的地形。移除 Voxy 与 Sodium 后近景仍有光追和水，使用相同相机补拍了岸线。视距 3 和 8 的立面分别使用 Voxy 细网格和原版，窗框和白色阳台均保留，旧亮绿横条没有出现。[C1–C4 复现、原图与统计失败日志](evidence/compat-d577541/result.md)

`d577541` 三档均完成首对正式飞行。以 `d97a729` 为基线，48 档 P95 为 11.3739 → 12.1754 ms，P99 为 12.2100 → 13.2210 ms。128 档 P95 为 10.1471 → 10.9064 ms，P99 为 10.7034 → 12.4746 ms。256 档 P95 为 10.5449 → 11.0388 ms，P99 为 11.0703 → 12.4271 ms。六趟均连续提交，超过 50 ms 的帧数均为零。三档的首对 P95 与 P99 均越过相应阈值，正式结论取每版三趟的中位数。48 档使用另一个独立冻结副本重新跑完，前次在预热退出的日志另存。[正式逐趟与原始路径](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-d577541-progress.json) · [48 档重跑收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-d577541-48-retry-receipt.json)

### 统一候选 342a531

开启帧统计时，`d577541` 在省略已被宏面接替的细网格实例后，访问了未注册的 `voxyFineInstancesOmitted` 计数器，导致光追回退。`342a531e71a15f141065210f077f9841d0d345a5` 注册该计数器和同样已被调用的 `weatherColumnsCaptured`。实机晴天 602 帧、雨天 537 帧持续使用 Vulkan 光追。放置和拆除萤石的区间各有一次光源网格发布，细网格实例省略最高 1 个，雨列计数最高 441。[同机位晴雨图、原始 CSV 与进程日志](evidence/compat-stats-342a531/result.md)

标准 Gradle 构建、106 项 JUnit、382 项 CRC 和 3 项 OpenSpec 严格校验通过。JAR 为 21,490,787 字节，与 Gradle 输出逐字节一致。相对 `d577541`，ZIP 条目内容只有 `RtFrameStats.class` 改变。后续最终验收锁定此包，阶段包的性能、截图和存档结果继续按各自版本记录。[当前可安装 JAR](D:/biancheng/game/Caustica-test-outputs/integration/caustica-342a531.jar) · [标准构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-342a531.log)

12 月 1 日，`342a531` 的 C1–C4 正式功能回归通过。新 JVM 在原版加载范围外恢复红塔，黄塔旧址保持空气。冷启动末段偏航偏移 0.15°，实际采用前段完全同角度的原帧。关闭采集后未录区保持无页，末地和主世界的首张世界原帧均无上一维度残影。移除 Voxy 和 Sodium 后同机位近水和海床仍可见。两档固定立面实测为 Voxy 细分段和原版，窗框和白色阳台都保留，旧亮绿条未复现。七个客户端均正常存盘，保留 344 张原图。[复现设置、关键坐标和实拍](evidence/compat-342a531/result.md)

12 月 1 日，128 档首对均完整飞行 96 秒，记录 9,639 和 8,734 个帧间隔。`d97a729` → `342a531` 的 P95 为 10.8889 → 12.0665 ms（+10.81%），P99 为 11.5899 → 14.3479 ms（+23.80%），超过 50 ms 的帧均为零。16.7 ms 内为 99.647% → 99.428%，33.3 ms 内为 99.990% → 99.977%。整次进程的整卡峰值显存为 3,145 → 3,701 MiB。航线 GPU 利用率中位均为 100%，核心频率中位为 1,800 → 1,710 MHz、温度中位为 88.27 → 88.46 °C。候选航线 Java 平均占用由 2.02 升到 3.89 个逻辑核，采样中的待处理地形任务中位由 3 升到 337。该对越过阈值。正式中位值仍需其余有效配对。

随后 256 档候选航线在第 36.891、55.854、58.592 秒出现三次最小化后恢复，第一次恢复约 10 毫秒后 Vulkan 返回 `VK_ERROR_OUT_OF_DATE_KHR`。原始日志留存，该趟不计入验收，运行器在下一启动前停止。最小化的起因待查。256 基线尚未启动。[逐趟性能与原始路径](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-342a531-progress.json) · [操作系统窗口记录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-fps-256-new-3/window.csv)

256 档用新的独立冻结副本补跑。预热前已检查窗口三个位置可见，起飞前约 10 秒又记录两次最小化后的恢复及一次 `VK_ERROR_OUT_OF_DATE_KHR`。最后一次成功呈现早于起飞 10.426 秒；96.005 秒航线内没有呈现样本。起终点的五处目标均有驻留遥测，不能用它代替画面呈现时间。客户端正常存盘退出，队列停止在第 4 趟启动前。本趟不计入成绩。[补跑逐时点及原始数据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-342a531-256-retry-interruption.json)

48 档基线按配对设置完整飞行 96.049 秒，记录 9,589 个帧间隔，P95 为 10.9930 ms，P99 为 12.0203 ms，超过 50 ms 的帧为零。候选在第 58.632 秒记录到窗口最小化，最后一次成功呈现在 58.700 秒。已保存 5,757 次航线内成功呈现，末尾 37.338 秒缺呈现样本，候选此次不计入验收。17:34:22 正常存盘，用户暂停后保留原始日志和单趟重跑入口。[有效基线](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-342a531-48-base-accepted.json) · [候选中断收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-342a531-slot6-pause-and-interruption.json)

### 342a531 原生遮挡、岸线、倒影和低太阳阴影

同一冻结岛屿、1920×1080 原生 1 SPP、4 次反弹、手动 EV 0，原版视距 3。基线与候选在近墙机位均能遮住墙后的街区并在返回时露出。候选东岸连续水点为 Y=62.8889，窄岸固定两端按已记录的 L2 实心 Y=64 和 L1 水面 Y=62.8889 呈现。南北和四格路线核过 38 次实际归属变化，水面和陆缘保持接续。[同机位与逐场判读](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/native-regression.md)

旧上限内外以 39° 低头后，48 区块的近水中可以辨出远楼倒置窗列。旧外 20 区块同机位缺少目标远楼的窗列，保留较近楼的倒影，两个版本的同机位对照一致。低太阳移动第 631→632 帧实际从 L2 切到 L3，白色接收面暗带连续，中央 RGB 中位数两帧均为 (85,109,132)。原生无模组旧内 4° 环境图偏航、俯仰有误差，此图待补。最深低头段的逐窗连续性、楼段自身 LOD 切换和反向 L3→L2 阴影待验证。DLSS-RR 尚未用此包实测。[逐次截图、坐标和实际网格来源](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/native-regression.md)

窄岸固定眼位 `(-27416.5,93.62,36316.5)`，偏航 90°、俯仰 19°。同位六张原帧取样重算后，`02c929e` → `342a531` 的相邻取样全幅平均绝对亮度差为 16.405 → 7.972，远景区为 53.242 → 24.415，水面为 3.843 → 2.858。候选仍有可辨远景闪动。五条原速录像共 131.649 秒、746,057,066 字节，逐包时戳最大偏差 0.918 毫秒，原图和发布记录保留。[区域亮度指标](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/pixel-measurements.json) · [五条原速录像与验证收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/video-index.json)

### 342a531 原生高楼正常速度往返

原生 1920×1080、1 SPP、手动 EV 0，原版视距 8、Voxy 128。相机完整往返，去程和返程约 23.75 格/秒。88.158 秒成片以 1,353 张原帧逐一编码，样本最大时戳误差 1.052 ms。F1075→F1077 的原始间隔为 397.264 ms，成片为 397 ms。实际发布记录覆盖原版接管、Voxy 细网格接宏瓦片，以及 L1/L2、L2/L3、L3/L4 三处局部混合。回程有发布时相邻原帧，去程用发布两侧最近的已采帧核对。两向慢速连续帧、进入中段和离开固定镜头及 RR 仍待验证。[正常速度录像](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full-wallclock.mp4) · [逐帧时戳、相机和驻留](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full.tsv) · [录像验证](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full-wallclock.video-check.json)

### 待实机隔离验证的性能改动

以 `342a531` 分别生成只替换 `world.rahit.spv` 的按距离提前判定归属版本，以及只替换 `world.rchit.spv` 的宏水面版本。前者在阈值两端跳过哈希，后者在零 UV 的宏水面跳过顶点读取和纹理密度计算。两包均通过 Slang、`spirv-val` Vulkan 1.2、382 条目 CRC 和包内容对比。两项的帧耗及画面仍待独占显卡验证。[归属分支结果](D:/biancheng/game/Caustica-test-outputs/ownership-distance-342a531/short-circuit.json) · [宏水分支结果](D:/biancheng/game/Caustica-test-outputs/voxy-water-vertex-342a531/short-circuit.json)

### 公开实现中的远景接管和面材质

高楼第 1089→1090 帧的问题发生在实际发布网格的阶段。Voxy 上游把所需子节点和已返回结果分别记为掩码，遍历时向缺失子网格发出请求，满足范围条件时继续画父网格。Caustica 的对应验收是观察新网格已发布的那一帧，以及此前的原版或 Voxy 覆盖是否连续。离屏倒影和近地阴影还需要用同一份 RT 几何实拍。[Voxy 子节点就绪判断](https://github.com/MCRcortex/voxy/blob/a82a0ebee3d7f52871c54a11822d3d6acefb968e/src/main/java/me/cortex/voxy/client/core/rendering/hierachical/NodeChildRequest.java#L91-L93) · [Voxy 遍历与后备网格](https://github.com/MCRcortex/voxy/blob/a82a0ebee3d7f52871c54a11822d3d6acefb968e/src/main/resources/assets/voxy/shaders/lod/hierarchical/traversal_dev.comp#L134-L170)

Photon 将 Voxy 面的采样颜色与染色相乘，另存材质和光照。Bliss 的 DH 地形着色器提供按距离丢弃近端远景片元的可选路径。前者可用于核对红桥与树冠的材质信息，后者依赖近景能够补上被裁去的区域。对于已经拍到的细网格排队问题，复测需同时检查可见窗格与实际驻留。[Photon 实心材质](https://github.com/sixthsurge/photon/blob/2a3d502c17d2e310412c717be47241f014cba7fc/shaders/program/voxy_opaque.glsl) · [Bliss 距离裁剪](https://github.com/X0nk/Bliss-Shader/blob/81e403ed308141039a09d792a36f8eb328898a60/shaders/dimensions/DH_solid.fsh#L159-L168)

Photon 给 Voxy 分配独立的深度和不透明、半透明绘制输出，同时传入相机历史和时域抖动。它的 TAAU 在亮度和色度空间限制历史颜色，并让是否发生夹取参与闪动控制。以此为参照，Caustica 的原生停稳诊断将同帧记录混合前 HDR、重投影前后深度、历史拒绝原因和实际夹取幅度，用于区分光追输入噪声和合成阶段剩余闪动。[Photon Voxy 接口](https://github.com/sixthsurge/photon/blob/main/shaders/program/voxy.json) · [Photon 时域夹取](https://github.com/sixthsurge/photon/blob/main/shaders/program/c4_taa_exposure.fsh)

性能与画面基线为 `d97a72951e1dffa77447d1799414e5e586724b57`。已用逐字节比较核对 `build/voxy-phase4/phase3-caustica-0.5.jar` 与集成前的 `build/libs/caustica-0.5.jar` 一致，ZIP 校验通过。工作树的共同起点 `b6302e4` 只增加本轮规范。

## 存档与机位

OSHACRA 源快照为 `build/voxy-phase4/coast-p3/saves/island`，含 813 个文件、311519737 字节，包含维度数据库 `voxy/ee161675e7f25abc6d3183f6dd9bbdda/storage`。每组在独立副本运行。新档采集单独建档。

原快照在观察点 `(-27760, 36438)` 的两个新增外圈均为 0 个已记录地形列。A 从原版区域导出 4322 个可导入区块，在独立副本用 Voxy 官方导入器生成记录。正式 OSHACRA 配对采用 `build/voxy-integration/OSHACRA-performance-a1.zip`（总控检查 815 项 ZIP CRC 通过）。从新观察点 XZ `(-29120, 36416)`，768 至 2048 格的环带包含 582144 个 L0 地形列和 2274 个非空 L4 水平样点，2048 至 4096 格的环带分别为 314368 和 1228。仅据存储选出的地标为 `(-27904,176,36320)` 与 `(-26480,128,36528)`，屏幕可辨性、实际驻留和测帧记录由 A 在实机阶段核实。

东岸固定观察点 `(-27234.5, 126, 36316.5)`，朝向 90°、俯角 13°，晴天、时间 6000。连续水面采样点 `(-27413, 62, 36316)`，窄岸点 `(-27504, 62, 36316)`。离屏反射机位 `(-27708.5, 66, 36744.5, -173.07°, 39°)`，时间 6000。低角太阳机位 `(-28056.5, 113, 36272.5, -90°, 89°)`，时间 0。视距与画质以各次实际记录为准。

## 既有实机记录

历史东岸实机记录显示同一固定水面能反射高楼，窄岸点在 L1 为水、L2 为石。历史离屏近水仍显示楼体倒影，近地白色地面能接收远楼阴影。历史画面使用原版视距 3、Voxy 48、FOV 70°、手动 EV 0、4 spp、4 次反弹，DLSS-RR 427×240 至 854×480。[第三阶段机位、截图及路线](../archive/2026-11-24-render-voxy-water/verification.md)

历史双塔用例观察到两塔、拆黄塔后单塔、新 JVM 中恢复单塔。关闭采集后已有红塔仍可见，新区在卸载后未出现 Voxy 页。[第四阶段实机记录](../archive/2026-11-24-verify-voxy-live-ingest/verification.md)

## 本轮定位与修复

- A 在 128、256 档的 JFR 发现每次读取 Voxy 页都会复制 32768 个体素并逐个查询颜色。提交 `627cad8` 在原有读取锁内复用缓冲，按方块 ID 缓存颜色。两版实际解码全部 17832 页，键、长度、颜色逐页对照一致。读取线程分配由 9.820 GB 降为 1.008 GB，累计解码时间由 5.827 秒降为 2.819 秒。飞行帧耗时以下面的整机测量为准。[快照与路线](evidence/performance/coverage.md)
- B 在原生 1080p 观察到高楼拉远时第 82→83 帧整排窗格由 L2 跳到 L3，靠近时第 241→242 帧跳回。提交 `144da5e` 在交界区混合相邻层级的已记录样本，使三类射线使用同一份几何。[原始裁图、相机参数与路线](evidence/visuals/README.md)
- C 在基线实际看到双塔、拆塔后单塔及新 JVM 恢复单塔。关闭采集后原有塔仍在，新区域未增页。正式岛屿副本移除 Voxy 与 Sodium 后，近水和海床仍在。另在主世界切到末地时观测到旧地形已退出驻留，但屏幕还残留淡红塔影。提交 `1b63f29` 在切维度时重置 DLSS-RR 历史，并把已请求的地形清场提前到下一次渲染前。只加历史重置的中间诊断包在最早取样中仍有微弱塔影。[基线及局部修复复拍](evidence/compat-baseline/baseline.md)

三个产品提交在 `96eb28e` 首次合入同一本地版本。最终候选结果按后续整机测试填写。

## 首个集成候选 96eb28e

标准 Gradle 离线构建成功，83 项 JUnit、35 项生产 Slang 视差测试通过。安装包 `build/voxy-integration/caustica-96eb28e.jar` 与构建输出逐字节一致，361 项 ZIP CRC 通过。水体与玻璃、天气脚本均返回 1，此版本的完整输出分别与本轮重新测得的基线日志逐行相同，保存在 `build/voxy-integration/`。

第一轮无 JFR、无录屏配对中，128 区块 P95 为 11.979 → 12.354 ms，256 区块为 12.167 → 12.408 ms。四次均完整覆盖 96 秒路线，无窗口恢复、失败提交或超过 50 ms 的帧间隔。该轮没有观察到要求的 P95 降幅；正式结论需逐次中位数与同包画面验证。

高楼双向层级渐变在该包未通过。DLSS-RR 去回程各出现 18 个目标计划，846 张连续原始帧里已发布的权重均为 310。[同机位原帧、录像与队列记录](evidence/visuals/a1-publication.md)

C 组在该包全项通过。两次切维度复测从首张可见末地画面起均无红塔残影，分别保留 286 和 87 张连续原始帧。建塔、拆塔及完全重启均拍到正确地标；关闭采集没有新增目标页；无可选模组时近景光追、水面和海床正常。[按场景的截图与复现参数](evidence/compat-96eb28e/result.md)

## 第二个集成候选 19a8166

提交 `815aeb9` 将瓦片层级更新单独排队、合并等待中的新计划，允许已完成的中间网格发布。标准构建、84 项 JUnit 和 361 项 JAR CRC 通过，阶段包为 `build/voxy-integration/caustica-19a8166.jar`。

## 2026-11-25 用户暂停时的交接

保留三个侧栏会话及工作树。候选 JAR 的代码提交为 `19a8166`，快照为 `build/voxy-integration/OSHACRA-performance-a1.zip`。以下场景尚未完成最终验收。

- **A** 已保存首轮正式配对。单独跳过无水、无遮挡瓦片 any-hit 的诊断变体，使 256 档 P95 从 11.821 升到 12.510 ms，12 个 8 秒分段均未改善。A 分支已用 `7cd2e85` 撤回该诊断产品改动。三档最终配对中位数、128/256 档三次冷启动及 256 档十分钟往返待测。
- **B** 在 `19a8166` 原生复拍中，运动期间首次观察到中间权重，回程仍观测到跳过计划权重以及多排窗格同时变化。原生与 RR 的原帧、录像按本组本地证据路径保留。续做从已有图像和已发布的网格判断，再安排独占显卡；近景接管、全层级、岸线、遮挡、旧内外倒影与阴影仍需在最终包上完成。
- **C** 完整通过的版本是 `96eb28e`，证据提交 `73ec966`。最终包确定后以相同起始存档复测。
- **总控** 续做时先读取三个会话的暂停交接、核对已保存分支和 JAR，再安排下一时段。各组原始证据和测试实例保留在本地；本轮未发布至远端。

三组已确认暂停，所有测试客户端和启动队列均已退出。A 分支检查点 `52c8964` 保留未启动的 33 个实例清单与未编译的分段计时探针草稿。B 分支 `c0a7bd7`，最新原生与 RR 往返分别保留了 737、299 张连续原图，两种模式的双向移动均看到中间形态；原生回程第 730→731 帧仍须判读。[19a8166 原始取证位置及暂停交接](evidence/visuals/19a8166-pause.md) C 分支检查点为 `73ec966`。

## 恢复后追加的远景马赛克复现

用户观察到一定距离内画面正常，超过后会骤然变成大块马赛克。B 负责用红桥与窗列复现并验收。C 负责原版至 Voxy 细分段的交接，D 接手遮挡、水岸、倒影与投影。A 继续测量大视距性能，所有组由总控分配独占显卡时段。

在 `19a8166` 的细分段路径中，即使逐方块 L0 页已经就绪，内部实心位置仍可优先取 L1。实心方块转换为地图色后失去了原来的表面纹理。另在已保存的原生高楼回程第 730→731 帧，观察者只前进约 0.2 格，楼体中部多排窗格同时从横带变为分列。此处实际发布的是两个 L2/L3 混合网格，分别为权重 452、373。以上是两个不同交界的证据，用户所见的具体距离有待同地物双向复拍核对。[高楼镜头与原始帧路径](evidence/visuals/19a8166-pause.md)

用户确认是在之前的测试截图中看到了马赛克。256 档旧全景下沿可见带纹理的灰绿树冠，紧邻远侧是一大片亮绿方块；远岛上的建筑也已简化为成片色块。近侧树冠、中段红桥和高楼窗列分别用于验收原版接管、宏瓦片稳定外观和层间交接。E 负责远景实心面的材质，B 统一复拍。原版视距 8 的红桥相机在 `(-27229.5,79,36277.5)`，朝向 111°、俯角 9°；同帧近段为原版，中段 `(-27388,64,36248)` 为 Voxy 细分段，远段为 L2。[原始 256 档全景](evidence/performance/observer-256.png)

## 2026-11-26 集成进展

- B 的 `444f1c5` 按父格位置错开实心与空气的切换，并对积压后跨度过大的首次发布补上中间网格。原生高楼复现还需同时记录窗玻璃与外墙所在的两个原版区块；同一栋楼并不保证两个探针在同一帧换层。B 的 `7585289` 让远景实体面和占据过渡共用同一子格顺序。
- A 的 `42dc7da` 为主射线的天空未命中使用现有轻量记录；最终天空颜色仍从间接阶段计算。在 256 档 12 个连续路段内，主射线阶段均有改善，中位数 1.303 → 1.134 ms。该次诊断配对的整帧 P95 为 10.073 → 10.110 ms，P99 为 11.170 → 10.662 ms；尚未达到整帧目标。两轮平均整卡功耗分别为 82.33 W 与 78.48 W。
- 阶段候选 `877ff8b` 含上述 B 的首项修复与 A 主射线优化，86 项 JUnit 通过。`build/voxy-integration/caustica-877ff8b.jar` 与构建输出逐字节一致，361 个 ZIP 条目校验通过，SHA-256 为 `150a18f64fa115b43d1473c21691ef56e7d199432acbc35ca9936b7b24743514`。窗列和树冠的材质修复另行集成、实测。

## 首个含近远景材质的统一包 60d5d78

`3f5e271` 让有 L0 记录的 Voxy 细分段复用原版方块模型、精细表面和生物群系着色。`617125c` 在已选宏瓦片的可见实心面取同一世界坐标的细层材质，相同材质可以合面。冻结高楼 `(-27640,160,36328)` 的 +Z 立面，L3 为灰混凝土，L1 提供白、灰、黑三色混凝土和黑色染色玻璃板。[逐格采样、网格测试和复现机位](evidence/distant-surfaces/result.md)

合入后的 `build/voxy-integration/caustica-60d5d78.jar` 为 21,449,822 字节，369 项 ZIP 校验通过，与标准离线构建输出逐字节一致。91 项 JUnit、35 项生产 Slang 视差检查、生产 Slang 云层时序测试及 OpenSpec 严格校验均通过。云层脚本使用本机的 `D:/biancheng/Vscode/mingw64/bin/g++.exe` 编译同一份测试源码。旧水与玻璃、天气脚本的完整失败日志分别与 `d97a729` 的归档逐字节一致。实机首拍与最终候选验收分开记录。

逐帧证据可用 [配对复算脚本](evidence/performance/paired_stats.py) 从各轮 `route-intervals.csv` 或 `.csv.gz` 重算；输入参数 `--base` 和 `--candidate` 后面分别列实际实例目录。每轮按相邻成功提交的时间差计算百分位，再比较各轮中位数。首轮的 128 档 P95 由原始时间戳重算为 11.9794 → 12.3538 ms，256 档为 12.1670 → 12.4083 ms。

256 档稳定机位首次实拍，五处地标实际驻留为 L3、L3、L4、L4、L4，已连续两秒；相机、FOV、DLSS 输入输出、曝光与基线一致。图中树冠已经恢复叶片与坡面关系，近端大片亮绿色分界消退。远岛获得了更多表面材质，但高楼和屋顶的外轮廓仍呈粗台阶，稳态轮廓继续标为**未通过**，由 E 追查细层可恢复的几何。两张整图都在进入固定观察点后约 30 秒取得，树冠原尺寸裁区为 `[300,816,940,988)`、远岛裁区为 `[630,448,1270,620)`。[全景与两个原尺寸局部对照](evidence/visuals/observer-256-d97a729-60d5d78.png)

屋顶地标 `(-27896,184,36328)` 所在的一个 16³ 粗格，B 对照原版区域与 Voxy L0 记录，4,096 格中有 4,094 格为空。用粗格中心查询时 L0、L1、L2 均为空，L3、L4 均返回方块编号 103。E 以该处核对细记录如何修正实心外缘，同时保留原来的距离档位。

D 完成 `d97a729` 的原生及 DLSS-RR 实拍。原版近墙可挡住仍驻留的远景；东岸窄水线已录的两端分别为 L1 水和 L2 石；旧上限内外均能观察到远楼离屏倒影和低太阳投影。基线在浅滩移动时仍有成片切换，保留作最终候选对照。报告附 8 段往返录像的逐帧时间与原图目录。[基线机位、对照图和录像](evidence/rt-regression/d97a729/baseline.md)
