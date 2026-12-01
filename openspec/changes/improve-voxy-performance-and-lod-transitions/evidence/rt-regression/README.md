# D 组近墙、水岸与光追回归

## 迁移后续跑

工作树为 `D:/biancheng/game/Caustica-test-outputs/worktrees/D`。D 组新实例、队列、原帧和临时文件位于 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d`。原基线在 `D:/biancheng/game/Caustica-fork/build/voxy-rt-d/d97a729`，已按原路径复核 8 个短片和两种模式的逐帧记录。`observe.py` 可直接读取这些基线。

迁移后的 `19a8166` 四个实例已离线校验，存档、队列和画质与基线相同。各模式有模组 21 项、无模组 6 项。实例内的 `tmp` 为 Java 临时目录。下列准备命令需要总控给出的最终提交、JAR 和 SHA-256。运行命令需要 D 的独占 GPU 时段。

```powershell
Set-Location -LiteralPath 'D:/biancheng/game/Caustica-test-outputs/worktrees/D'
$d = 'openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/rt-regression'
python -B "$d/prepare.py" $revision --jar $jar --sha256 $sha256
python -B "$d/run.py" $revision --take final1
```

首命中诊断交给 A 成对测帧。两个包均按原 SHA-256 核对，362 个条目仅普通 primary、普通 indirect 和 SER indirect 三个 SPIR-V 不同。迁移后从包内核对模块字节并重新通过 Vulkan 1.2 验证。

- 控制包 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/guide-miss/caustica-19a8166-guide-miss-stages.jar`
- 诊断包 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-first-hit/caustica-19a8166-guide-stages-camera-hit.jar`
- 迁移复核记录 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/migration-preflight.json`，含两包完整 SHA-256 和差异条目。

## 基线采集时的离线准备

工作树从 `f2a4871` 建立。已在 `D:\biancheng\game\Caustica-fork\build\voxy-rt-d` 准备 `d97a729` 和 `19a8166`。每版下有 `light-rr`、`off-rr`、`light-native`、`off-native` 四个可写实例。`off` 移除 Voxy 和 Sodium。实例内的存档均从冻结 ZIP 独立解包。配置和测试驱动取自 B 的只读副本。

- `OSHACRA-performance-a1.zip` SHA-256 为 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`。逐一读取八个实例的 814 个存档文件，按排序后的相对路径、零字节、文件 SHA-256 串接所得摘要均为 `c118237c68dcf41d80687d9eefbd79b7496af325821506d64eb430ddda5b9db9`。
- 基线 JAR 位于主树 `build/voxy-phase4/phase3-caustica-0.5.jar`，SHA-256 为 `866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba`。暂存 JAR 位于 `build/voxy-integration/caustica-19a8166.jar`，SHA-256 为 `0d94129d92532df74075080bb7f9d5d23c0225896ef19fcb998595243f8c43e5`。各版 `inputs.json` 包含世界、产品和探针的来源或摘要。
- 两版的 `queue/light` 有 20 项，`queue/off` 有 6 项。按 `order.json` 和其中每个文件的文件名、零字节、完整字节计算，两版队列摘要相同，分别为 `226aa472de2f12a233159a06cb93d6e7a43ca6f6052dc7c82dfe4527be14001b` 和 `4a493cb9cec3d2a9c98a7f8fb4fb7a06d6024ed72e6722ea4a5193d5deb8af3b`。已核对 3 条录像路线与各自原图路线的坐标、朝向、刻数和观察点逐项相同。
- 固定画质为 1920×1080、FOV 70°、1 spp、4 次反弹、手动 EV 0，关闭景深、水波、平面云、帧生成、垂直同步与采集。原版视距 3，Voxy 视距 48，旧上限外另拍 20。RR 使用 quality 0，目标内部为 960×540。实际追踪或重建尺寸从本轮客户端日志核实。

## 1c73570 普通包回归

四个实例和输入收据位于 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/1c73570`。普通包 SHA-256 为 `cc324f3acbda3461ba8edc27fa87d6083c90668a65284a898a2697604d708737`。准备最终包时加 `--cell-handoff` 可复用本轮 4 格单元探针和路线。运行 `run.py 1c73570 --mode rr --take stage1` 依次取有模组、无模组两份对照，原生用 `--mode native`。

[东岸单元往返](22-coast-cells-raw.flight) 在原 21 项有模组机位之后执行。从 X=−27294.5 走至 −27462.5，再原路返回，固定 Y=92、Z=36316.5、yaw=90°、pitch=19°、时间 6000。两程均在 X=−27332.5 和 −27416.5 各停 3 秒。两水点各跟踪 6 个相隔 4 格的占用位置。以原版视距 3 和两网格均驻留为前提，连续水、窄岸两个停点各自预计为 4 个细网格单元和 2 个宏网格单元。实际发布来源按主渲染帧 TSV 判定，原图按同一帧号关联。X=−27504、Z=36324 和 36328 在冻结区段 Y=62 分别是草方块和石头，可作为岸线参照。原机位和无模组队列均沿用基线。

## 6dabc1b 统一包与东岸短批

四个独立客户端、输入收据和队列均在 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b`。SHA-256 为 `bc764bd38da45be6496750282b9ef726bde521931e73fc430fa579842e10c7a2`。每份实例逐项核对了冻结存档的 814 个文件。有模组 22 项，无模组 6 项，队列文件与 `1c73570` 逐字节一致。[上一轮 RR 证据](1c73570-rr.md)

修正的 [命令探针](surface-probe/Owner.java) 在旧接口向 `meshTile` 传入当期材质注册表的水材质 ID。在新接口使用生产路径的 `VoxyFaceMaterials` 和已发布宏计划，垂直求交后记录高度、材质标志和网格计划。读数是依计划重建的宏网格高度，屏幕相同点的实际归属应同时核对 Flight TSV。近端由原版或记录细网格接手时，宏网格读数只作宏端对照。离线测试用基线和两个候选的实际类，各自验证分派和对存储接口的调用，水位与两个网格的画面仍待实机。[探针验证记录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/surface-probe/verification.json)

两种模式的全部 12 条高度和六张原图已保存，原生近端逐帧驻留已在 `shore2` 补齐。原生近端复现示例应换用新的取证名。原先为本候选准备的完整回归可从 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b-full` 的四份冻结副本跑整套回归。两组仍使用同一 JAR 和探针。旧上限内外倒影、阴影和东岸交接均复用原机位。[水位阶段记录](6dabc1b-shore.md)

```powershell
$d = 'openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/rt-regression'
python -B "$d/run.py" 6dabc1b --mode native --profile light --first bank-near --last bank-near --take shore3
python -B "$d/run.py" 6dabc1b --instance-set full --mode rr --take final1
python -B "$d/run.py" 6dabc1b --instance-set full --mode native --take final1
```

若替换统一包，将实际 JAR 和 SHA-256 传给 `prepare.py`，并传已经验证的 `--command-probe`、`--cell-handoff` 及对应的 `--flight-probe`。用 `--instance-set full` 把完整回归准备到各自的冻结副本，采集和 `observe.py` 均传同一个标签。可先用 `python -B "$d/surface-probe/build.py" --product $jar` 核对同一分派入口。


## 机位与读数

- **近墙。** 朝东从 `(-27760.5,115,36435.5)` 横移至 Z=36455.5 并返回。归档实例 `build/voxy-phase2/release-on` 在 X=−27753、Y=104..128、Z=36449..36462 有一面 350 块的实心石砖墙；在冻结世界逐块读取，同一区域全部为空气。进 D 副本后，队列按原位置填入石砖。末端视线先碰到 `(-27753,115,36455)` 的墙，墙后树林的观测点为 `(-27593,90,36455)`。观察中央树林被挡和移回后重现，同时读取墙段和后方地形的实际发布来源。画面左缘的高楼保留为参照。[归档近墙实测](../../../archive/2026-11-24-extend-voxy-lod-range/verification.md)
- **东岸。** 正视 `(-27234.5,126,36316.5,90,13)`、斜视 `(-27252.5,118,36392.5,88,13)`，另在窄岸线近机位 `(-27342.5,100,36316.5,90,13)` 停稳。取 `(-27413,62,36316)` 和 `(-27504,62,36316)` 的存储、驻留、上表面高度和材质。南北往返固定 X=−27400.5，Z=36548.5→36338.5→36548.5。归档窄岸线 L1 是 Y=62.8889 的水，L2 是 Y=64 的石岸。实测按当前 JAR 的发布结果定位切点。[东岸水面](../../../archive/2026-11-24-render-voxy-water/verification.md) · [窄岸线端点](../../../archive/2026-11-24-verify-voxy-live-ingest/verification.md)
- **近水远楼倒影。** 同一楼体参考点为 `(-27656,152,36316)`。时间 6000，旧内水面机位 `(-27832.5,66,36504.5,-136.89)`，旧外水面机位 `(-27708.5,66,36744.5,-173.07)`。水平距离分别为 258.23 和 431.70 格。两处均先拍 4° 的楼体与水面，再拍低头 39° 的离屏倒影。旧内做 48/移除模组对照，旧外做 20/48/移除模组对照。低头时按归档 854×480 的裁区 (385,43)–(525,120) 比较新增范围倒影，同步核对近水段和楼体网格。[归档倒影与投影机位](../../../archive/2026-11-24-extend-voxy-lod-range/verification.md)
- **低太阳近地投影。** 时间 0，旧内机位 `(-27856.5,153,36294.5,-90,89)`，旧外 `(-28056.5,113,36272.5,-90,89)`。水平距离为 201.65 和 402.86 格。白色混凝土接收面分别在 Y=122 和 Y=82。移动段沿 X=−28042.5→−28079.5→−28042.5 观察同一投影与遮挡物的实际发布变化。按归档矩形复算旧外中央/右侧 RGB 中位数，移除模组和视距 20 的旧图中央均为 (192,183,181)，视距 48 的旧图中央为 (89,112,134)、右侧为 (191,183,181)。新图按实际分辨率等比取样，并核对阴影轮廓、方向与双影。

南北路线经过近水点时，远楼移出侧边。为连续核对楼体倒影，完整客户端队列还会读取[沿海面向西再返回的归档机位](21-coast-reflection-raw.flight)，从 X=−27204.5 到 −27390.5 再返回，Y=92、Z=36316.5、yaw=90°，沿途调俯角，时间 6000。同步记录两水点和楼体三处实际发布。包括这份共享回放后，有模组的完整队列为 21 项。基线两种模式在原 20 项完成后独立补拍此段，以 `direct1` 保留。

## 运行与证据

每个安装组合使用一个客户端。全部机位完成并退档后，再启动下一组合。

版本目录下 `queue/{light,off}/order.json` 记录执行次序。每个实例内 `session-<take>.log` 保留实际机位、太阳角、设置、原版方块、存储体素和 CPU 查询。`screenshots/` 为主渲染目标原图。`*-resident.tsv` 与对应连续 PNG 记录固定机位实际上传的地形，每帧按时间与序号关联。各移动段另存实际回放 `*.replay.txt`、逐渲染帧相机和发布来源 `*.tsv`、两程实测速度 `*.capture.json`。海岸、墙和投影各跑两趟，`*-pass` 记录正常速度和驻留，`*-raw` 用相同路线和速度设置保存每一张移动帧。用原图的单调时钟时长生成变帧率 `*-raw-<take>-part1.mp4`，两趟各自报告实际墙钟速度。

基线 RR 首轮的 Windows GDI 海岸录像在 0、15、23、29、36、46 秒重复起点画面。下一场的窗口预览也停在海岸，游戏内部截图已到近墙。保留失败的 `*-base1-wallclock.mp4` 和窗口 PNG 供复查。正式录像统一取游戏主渲染目标，避免把陈旧的窗口缓存算作通过。海岸 RR 原图趟去回实测为 15.533/15.532 格每秒，同时段独立速度对照为 15.544/15.546。

完整时段结束后，在两个模式下分别运行以下命令，读取实际发布链、帧号、混合权重和阴影亮度，按每帧 `mono_ns` 编码原图。视频和原图需要同机位目视判读，尤其是离屏楼体、遮挡区域、倒影突然消失和双影。已有采集使用独立 `--take` 名称保留；单场复拍可指定 `--mode`、`--profile`、`--first` 和 `--last`。

```powershell
python -B "$d/observe.py" d97a729 --mode rr --take base1 --motion-take wall=base1r2 --motion-take sun=base1r2 --motion-take coast-reflection=direct1
python -B "$d/observe.py" d97a729 --mode native --take base1 --motion-take coast-reflection=direct1
```

在新一轮采集第一次生成视频时给 `observe.py` 加 `--encode`。对于完整队列连续跑完的取证，只需传相应的版本、模式和 `--take`。

## 342a531 RR 分批与编号 PNG 限额

使用两份独立 RR 冻结副本和同一支 `342a531` 产品包。测试探针从现行 `visuals/driver` 源码构建，安装于有模组 RR 副本，更新该实例集 `inputs.json` 里的探针 SHA-256。此流程等待另行放行的构建和显卡时段。既有 `342a531-full` 原生世界、录像和原图不参与换包。

每行只启动一个客户端，结束后正常存盘退出。执行前按当下 `game` 实测余量核对本批的编号 PNG 额度和总控预留的存档、缓存、日志、固定图与锚点空间。第一个固定批的原图预算为 1,700,000,000 字节，两组移动批各为 6,600,000,000 字节。无模组固定批没有编号 Flight 原帧。每次单独确认开跑，沿用原始队列的相机、采样与 `--first`、`--last` 边界。

```powershell
$d = 'D:/biancheng/game/Caustica-test-outputs/worktrees/D/openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/rt-regression'
python -B "$d/run.py" 342a531 --instance-set rr --mode rr --profile light --take rr-fixed-light1 --first inner-reflection-context-48 --last bank-near --max-numbered-png-bytes 1700000000
python -B "$d/run.py" 342a531 --instance-set rr --mode rr --profile off --take rr-fixed-off1
python -B "$d/run.py" 342a531 --instance-set rr --mode rr --profile light --take rr-moving-front1 --first coast-raw --last sun-raw --max-numbered-png-bytes 6600000000
python -B "$d/run.py" 342a531 --instance-set rr --mode rr --profile light --take rr-moving-back1 --first coast-reflection-raw --last coast-cells-raw --max-numbered-png-bytes 6600000000
```

编号 PNG 在发出读回前逐张预留 9,000,000 字节，成功回调按文件实长结算。额度在整个客户端批次共享，静止驻留序列也属于同一批。旧探针缺少限额启动回执时，队列在首个机位前停止。触顶后保留当趟原帧和 TSV，并记录 `*.video-incomplete` 与 `session-<take>.incomplete.json`。后者列出未完成机位和实际进程退出码。恢复时先重算容量，再用新的 `--take` 重跑待验证机位。
