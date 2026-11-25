# B 组画面与光追

正式冻结快照的三组实机对照、原始帧、录像和发布调度修复见 [高楼窗列正式复拍](a1-publication.md)。高楼整面退化、红桥、全景树冠的具体机位与逐帧归因见 [距离与材质对照](mosaic-report.md)。

## 原快照已复现的基线问题

在原快照的 1920×1080 原生渲染中，已记录高楼左侧的多排绿白窗格随瓦片一次性合并。目标为 `(-27656,152,36316)`，Voxy 128、原版 8 区块。保持玩家 X=-27680.5、Y=122、yaw=-176°、pitch=-4°，沿 Z=36670.5 → 36742.5 → 36670.5 往返。每段 200 刻，设定速度 7.2 格/秒。以游戏主渲染目标逐帧取图，同时记录相机、单调时钟和实际发布网格。

- 拉远的第 82 帧，Z=36708.60，左侧多排窗格仍可分别辨认，已发布样本为 L2。第 83 帧，Z=36709.32，相隔 100.66 ms，同侧变为大色块，实际网格切为 L3。反向第 241→242 帧，Z=36697.70→36696.98，实际 L3 切回 L2。两个方向切换时都在有数据的视距内。
- 下图从左到右为原始帧 81、82、83、84 的相同裁区，无缩放。取证读回会影响帧间隔，性能组另采正式帧时间。

![高楼左侧窗列在原生基线单帧合并](baseline-switch.png)

- 同一机位的另一轮 RR 窄幅预热后往返，Z=36722→36686→36722，保存阶段 533 帧、约 19 秒。探针跟踪到的已发布网格全程 L3。原生冷进档的窄幅重复还在两端各停 8 秒，仍为 L3。独立传送到内侧并停稳可拍到 L2。该窄幅路线本身不足以证明两个层级已经交接。后续对照用已预热、两端均查过驻留的完整路线，另存目标计划和发布信息。
- RR 桥梁静帧使用 `/tp @s -27229.5 79 36277.5 111 9`。近段 `(-27278,64,36248)` 为原版灰色混凝土桥墩，中段 `(-27388,64,36248)` 为 Voxy 细分段，远段 `(-27542,64,36248)` 为 Voxy 瓦片，稳定计划 L2。图上近处栏杆与桥墩可分辨，远处仍有连续红桥面。1920×1080 图中建议固定近 ROI x=950–1370、y=550–800，中 ROI x=785–855、y=470–540，远 ROI x=720–780、y=430–490。相邻桥墩的实际间距约 22 格，已从原版区域文件核过。该图仅作基线。

## 路径和版本

- 本组根目录 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork`。本页与脚本均位于其下的 `openspec\changes\improve-voxy-performance-and-lod-transitions\evidence\visuals`。以下本地原始数据均在 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork\build\voxy-visuals`。
- 共同起点 `b6302e4`，与代码基线 `d97a729` 的差别为 OpenSpec 文件。保留基线 JAR 来自 `D:\biancheng\game\Caustica-fork\build\voxy-phase4\phase3-caustica-0.5.jar`，SHA-256 `866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba`。Minecraft 26.2，Fabric Loader 0.19.3，Fabric API 0.156.0+26.2，Voxy 0.2.19-beta，Sodium 0.9.1，JDK 25.0.2，RTX 4060 Laptop GPU。驱动日志报 32.0.16.2101。
- 上述诊断使用 `D:\biancheng\game\Caustica-fork\build\voxy-phase4\coast-p3\saves\island` 的独立副本。两个实例启动前均为 813 个文件。按相对路径排序，用 UTF-8 路径、零字节和该文件的 SHA-256 原始摘要串接后再做 SHA-256，来源与两个副本均为 `f8f52d7096c8a24f63c1cbb2b882a88dd3c679e56b5987823a16933a8ee72a77`。
- 正式配对改用 `D:\biancheng\game\Caustica-fork\build\voxy-integration\OSHACRA-performance-a1.zip`，SHA-256 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`。已准备 `a1-base-native`、`a1-base-rr`、`a1-visual-native`。三个独立世界分别有 814 个文件，同法得到 `c118237c68dcf41d80687d9eefbd79b7496af325821506d64eb430ddda5b9db9`。
- B 的局部候选产品提交 `144da5e`。本地 `visual-candidate.jar` 在保留基线 JAR 中替换了 JDK 25 编译出的 VoxyLodTile、VoxyWorldTerrain 及其内部类。SHA-256 `acc88704080b29c01e87093dcdef1e43aa8da3f653fd2a8701eaaa3dfa2a9a10`。VoxyLodTileTest 与 VoxySurfaceTest 两类 JUnit 共 12 项通过。正式结论须取自总控指定的同一整合候选。
- `baseline-native\tower-traverse.tsv`、`baseline-native\screenshots\tower-traverse-*.png`（199 张）、`baseline-native\tower-traverse-part1.mp4`（离开）、`baseline-native\tower-traverse-part3.mp4`（靠近）是已复现双向替换的证据。`baseline-native\diagnostic.log` 的 P3 OWNER 是另一条独立读取链，显示目标计划。
- `baseline-rr\screenshots\bridge.png`、`tower-inner.png`、`tower-outer.png` 和 `baseline-rr\bridge.log` 记录固定机位。`baseline-rr\tower384.tsv`、`baseline-rr\screenshots\tower384-*.png`、`baseline-rr\tower384-part1.mp4` 记录本轮 RR 窄幅往返。`history\` 的 11 张原图来自第二至四阶段，仅供机位参照。

## 正式快照的连续队列

队列位于 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork\build\voxy-visuals\a1-wallclock-queues`。三份 `order.json` 指定相同版本间复用的输入。地形 22 项，有 Voxy 的光追 17 项，移除 Voxy 和 Sodium 的静态对照 6 项。

- 地形先站稳在已知 L2 高楼机位，复拍诊断时第 82→83 帧所在的双向路径。帧号以各次实际发布时刻重定位。随后拍红桥三段、建筑/林线/岸线的完整往返、三条路线各自的近景接管及 L1/L2、L2/L3、L3/L4，再做微动、转头和停稳。
- 旧内反射在 4° 与 39°、时间 6000，投影在时间 0；比较 Voxy 48 和无可选模组。旧外三处角度分别对 20、48 和无可选模组。每对均使用相同机位、时间、接收面和等待。另拍东岸两水点、近墙和低太阳下的遮挡物交接。
- `.video` 项沿整条路线，在每个 50 ms 的单调时钟区间取第一个实际完成的游戏主渲染目标，另取结束帧。每个渲染帧的时间、相机和来源均写入 TSV。结束后按实拍间隔导出一段 VFR MP4，保留起步、去程、折返点和返程。每程实速在 `*.capture.json`。编码器解码去程与回程各四分位以及两端的画面，对齐原图、相机位置和时间戳，并比较 MP4 容器时长与真实显示区间。结果写入 `*.video-check.json`。
- 慢速往返保持完整路径和 4 格/秒设定，只在预期边界前后各 16 格留下每一张主目标 PNG。确认过的失败段和微动段保留连续原图；东岸和低太阳另跑边界片段。每项慢速路线按 TSV 标明双向实际发布链、成对 PNG 帧号与 Z 坐标。若实际发布落在窗口外，记录中列出其 Z，以该实测位置重拍。原生与 RR 及不同 JAR 复用相同路线。回程或原始帧不足的场景须保留待验状态。

**首轮正式配对。** `formal.ps1` 固定 a1 快照摘要、`d97a729` 基线和总控的统一候选 `96eb28e88264f9494c83f1422ed3aaa977b3a98a`。候选为 `D:\biancheng\game\Caustica-fork\build\voxy-integration\caustica-96eb28e.jar`，SHA-256 `6645d0d652bc9111ad01c6791cc329efb3d2fc7b89aadebfdbe1693ab7398a4c`。正式实例使用 `D:\biancheng\game\Caustica-fork\build\voxy-visuals-b\a1-{d97a729,96eb28e}-{terrain,light,off}-{native,rr}`，两个安装包的 SHA-256 与锁定值一致；高楼原生及 RR 配对均已完成。其余正式实例在各自时段由同一入口从冻结快照准备。队列需重建时从工作树根运行 `python -B "$b/suite.py" make $q`。先前准备的 `c21c1e3` 实例专供阶段诊断。

**运行次序。** 在 B 获得显卡后，从本工作树根运行以下命令。第一条正式执行命令只跑原生模式两版的已知失败段，便于立即核对关键差异并归还显卡。脚本先核对归档和两个安装包摘要，随后逐个启动客户端，等指定 PNG 和 TSV 写完并正常退出，再切下一个版本。

```powershell
$b = 'openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/visuals'
$q = 'build/voxy-visuals/a1-wallclock-queues'
& "$b/formal.ps1" -Batch priority -Mode native -Candidate 96eb28e -Take rerun
```

后续获准的时段可分批运行。只准备正式副本可加 `-PrepareOnly`。重拍用 `-Take r2` 生成新文件名。任意单项可用 `suite.py run` 的 `--first`、`--last`。采集结束后用 `suite.py encode <实例路径>` 编码与核对。正常飞行导出 `*-wallclock.mp4`，慢速取证每个连续原帧区间各导出一个 `*-partN.mp4`。

```powershell
& "$b/formal.ps1" -Batch terrain-after-priority -Mode native
& "$b/formal.ps1" -Batch terrain -Mode rr
& "$b/formal.ps1" -Batch light -Mode native
& "$b/formal.ps1" -Batch light -Mode rr
```

慢速任务在名义交界与同次完整飞行中观测到的发布交界保留连续帧。高楼路线同时跟踪正面窗列所在的区段。过往原生数据在此判读器下重现第 82→83、241→242 两处替换，双向实速分别为 7.187、7.180 格/秒。原快照 RR 的窄幅数据双向均未发生替换。已将冻结快照上 `d97a729`、`96eb28e` 的四段原生及 RR 高楼录像逐一解码核对，每段九个位点，详见 [高楼录像记录](a1-publication.md)。

## 单机位手动复现与诊断

1. 在本工作树根的 PowerShell 设 `$b='openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/visuals'`。执行 `python "$b/prepare.py" a1-run1 native`，或以 `rr` 准备另一独立实例。用新标签及 `--jar <候选绝对路径>` 准备候选。默认正式快照、原版 8 / Voxy 128、采集关。东岸、墙与光追旧机位加 `--view 3 --radius 48`。旧快照诊断显式加 `--original`。
2. 独占 GPU 的画面取证窗口中执行 `& "$b/compile-probe.ps1"`、`& "$b/start.ps1" a1-run1 visual1`。正式测帧时全组停止录屏与编译。测试探针只装在本组副本，生产 JAR 可单独启动。等日志报 `P2 ready` 与 RT 已启用，再固定 `cmd time set 6000` 或投影用 `0`。测试探针进入观察者模式并冻结晴天与游戏时间。命令逐行写入实例目录的 `queue.next`，写完后重命名为 `queue.txt`；旧队列消费完再发下一组。`cmd tp @a ...` 定位，`inspect x y z` 查 L0–L4 数据，`owner x y z` 查覆盖，`shot 文件名` 取静帧，`exit` 正常退档。
3. 固定 FOV 70°、手动 EV 0、1 spp、4 次反弹，关闭景深、帧生成、垂直同步和限帧，平面云、水波关闭，雾效配置延用原实例。原生 1920×1080；RR 日志须显示 960×540 → 1920×1080。通过基线和候选同配置比较重复结构，并检查截图尺寸、近景清晰度和远端轮廓。
4. `$i='build/voxy-visuals/a1-run1'`。例如 `python "$b/route.py" $i warm-tower tower full --warm` 只走路线和记录驻留。收到 `FLIGHT DONE` 后，查预选目标已经出现。正式完整录像用上方队列的 `tower-full.video`。依次把 site 换成 `trees`、`shore`。正常完整往返每秒约 24 格（以 TSV 实测为准），慢速交界约 4 格/秒。每个 site 分别执行 `slow --edge 0`、`192`、`384`、`768`，检查每一处双向。如果两端实际网格相同，先在完整路线中找实际交接坐标，再传 `--center <世界 Z>` 重拍。原生和 RR 使用同一套坐标。
5. 导出 `python "$b/encode.py" $i tower-traverse`。驱动在每次 GameRenderer.render 尾部保存无文字叠加的游戏主目标 PNG，同时写单调时间、帧序号、相机位置、朝向和发布来源。来源由 worker 实际使用的 plan 与最终进入 resident 的 material 对象关联，读取已发布的 fineMask。局部候选还记录该观测格的细粗混合权重；缺页回退另用同点 `inspect` 核查。视频按相邻原始渲染帧的实际时间戳编码，原始 PNG 断号则停止。每段连续取证区独立生成 MP4。跳过的预热或停留区间不会拼成快速过场。正式测帧使用 A 的显示提交采样，无本探针。
6. 精确复现本轮窄楼体跳变时，先传送到 `-27680.5 122 36685.5 -176.2 -4`，等 L2 和窗格稳定。将本目录 `tower-traverse.txt` 以临时文件写入实例后原子更名为 `flight.txt`。该回放约定先近再远后再靠近，两端停住。对照同名 TSV、相邻原图和两段 MP4。名称在同一实例内须唯一。

## 路线与观察点

- 静止三段用上述红桥，`route.py … bridge still`。长路线建筑目标为上述高楼，玩家固定 X=-27680.5、Y=122；林线目标为 `(-27648,107,36348)`，原版区域文件与历史 L2 表高数据均定位到林冠，玩家固定 X=-27636.5、Y=120；水岸目标为 `(-27504,62,36316)`，固定 X=-27490.5、Y=91。三条路线均从目标 Z+35.5 到 Z+902.5 再返回，镜头跟踪各自目标。建筑的名义三处交界 Z≈36512、36704、37088。原版接管依据实际发布来源；HUD 时间或数学阈值不足以标定已发布的交界。林线和水岸后续须用画面确认近端没有前景挡住指定目标。
- 微动用 `micro --edge 384 --center <实测 Z>`。围绕交界做 ±2 格往返、左右各转 5°，随后固定镜头 125 刻（正常约 6.25 秒，以 TSV 核对 ≥5 秒）。逐帧比较同一窗格和附近屋顶的亮度、轮廓。
- 近墙原版 3 / Voxy 48，`route.py … wall full`，玩家从 `(-27760.5,115,36435.5,-90,9)` 沿 Z 横移 20 格、转头后原路返回。核对墙遮住远景，移出时远楼和树林恢复。
- 东岸原版 3 / Voxy 48，固定正视 `(-27234.5,126,36316.5,90,13)` 和斜视 `(-27252.5,118,36392.5,88,13)`。分别对连续水 `(-27413,62,36316)`、窄岸 `(-27504,62,36316)` 做 `inspect`、`owner`。需要网格上表面时，在站稳后分别执行 `surface x y z`。动态用 `route.py … coast full`，X=-27400.5，Y=94，Z=36548.5→36338.5→36548.5，追踪连续水，两个采样点同时写入 TSV。与固定 90° 朝西的第二条路线互补：用历史探针 `travel` 从 X=-27204.5 向 -27390.5 再后退，原版接管、连续水位及窄岸 L1 水/L2 石分别检查。历史 `travel` 自带每三刻采样，只作辅助。
- 旧范围内倒影用 `(-27832.5,66,36504.5,-136.89,4)`，低头至 pitch 39° 使本体出画。旧范围外用 `(-27708.5,66,36744.5,-173.07,4)`，再变 39°。时间 6000，原版 3，分别在 48、20 区块稳态取景。旧范围内可用 Voxy 关闭的配对实例作无楼参照，20 区块仍覆盖旧范围内高楼。旧内、外距楼水平约 258.23、431.70 格。
- 低太阳时间 0，旧范围内机位 `(-27856.5,153,36294.5,-90,89)`；白色受光面 `/fill -27877 121 36263 -27835 121 36325 minecraft:white_concrete`。旧范围外用 `(-28056.5,113,36272.5,-90,89)`，受光面 `/fill -28077 81 36241 -28035 81 36303 minecraft:white_concrete`。在本组副本执行，太阳方向冻结。用 20/48 区块对照新增范围，核对中央与两侧及远楼实际驻留。动态 `route.py … sun full` 固定朝下，同一遮挡楼经历 L2/L3；为使整个拍摄行程均有近地接收面，动态副本将该白色地面沿 X 延至 -28089…-28020。动态中保留可见的同一块地面作参照，旧静态机位仍按原尺寸。
- 以上墙体、两水点、两个范围的光追、全层级以及微动给出了待测机位。旧阶段帧仅用于核对路线；正式新快照的基线/候选尚待实拍。原版接管是否存在额外跳变，以及是否需要改动发布路径，留待实际对照。
