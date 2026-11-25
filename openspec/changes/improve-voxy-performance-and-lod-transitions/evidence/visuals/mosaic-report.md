# 高楼、红桥与全景树冠的距离对照

在冻结快照的阶段包 `19a8166` 上，近处与远处退化有两组可分别重现的证据。原版视距从 3 改为 8 后，同一楼面和树群在同一机位恢复纹理；另一次较远的 L2/L3 穿越中，已经属于 Voxy 宏瓦片的两列六层窗格随同一帧缩进。以下保留原始地物、整张画面、近景参照和实际驻留信息。

## 实机和数据来源

- 世界 SHA-256 为 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`，来源 `D:\biancheng\game\Caustica-fork\build\voxy-integration\OSHACRA-performance-a1.zip`。
- 证据实例根为 `D:\biancheng\game\Caustica-fork\build\voxy-visuals-b`。以下实例名相对于此根，每个实例有独立存档。每次运行保留 `suite-*.log` 中的实际截图机位，`*.replay.txt` 保存相机输入，`*.tsv` 逐帧保存单调时间、相机、实际发布来源和局部混合权重。
- 原图来自游戏主渲染目标。原生输出 1920×1080，RR 内部分辨率 960×540、输出 1920×1080。1 SPP、最多四次反弹、FOV 70°，晴天正午，关闭 Voxy 采集。客户端为 Minecraft 26.2、Fabric Loader 0.19.3、Voxy 0.2.19-beta，RTX 4060 Laptop。
- 正式基线 `d97a729` 的保留 JAR SHA-256 为 `866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba`。故障定位阶段包 `19a8166` 为 `0d94129d92532df74075080bb7f9d5d23c0225896ef19fcb998595243f8c43e5`。整合 B/C/E 修复的 `60d5d78` 为 `9c08f0eb74829e46743a499cd681c270cf85eb4129fa1b880cdc3e52cc197bff`。这些包位于 `D:\biancheng\game\Caustica-fork\build\voxy-integration`，`d97a729` 位于 `build\voxy-phase4\phase3-caustica-0.5.jar`。

## 近景交接与地物材质

固定玩家坐标 `(-27680.5,122,36412.5)`，yaw −165.4034°、pitch −16.2315°。楼体探针 `(-27656,152,36316)` 的中心距相机水平 99.2 格。原版 3/8 两组都使用 Voxy 128。为检查同一图内的纹理，仅在本组独立世界里放置 3×3 原版书架，中心 `(-27671,126,36402)`。固定图中两个版本的书脊均清楚，右侧书架由原版驻留。原版视距 3 时，楼体由 Voxy 细分段提供，窗面呈大块绿色；视距 8 时，楼体由原版驻留，窗栏、阳台分层和树叶细节可分辨。

- 两张原图分别为 `a1-19a8166-mosaic-v3\screenshots\mosaic-control.png` 与 `a1-19a8166-mosaic-v8\screenshots\mosaic-control.png`。原尺寸并列及窗面、树叶、书架裁区存于 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork\build\voxy-visuals\pairs\19a8166-tower-v3-v8`。
- 以约 8 格/秒行经同一立面。单个历史探针所在区段从原版出让给宏瓦片的位置，视距 3 为第 1078→1079 帧的 Z=36432.268，视距 8 为第 1190→1191 帧的 Z=36512.316，相差 80.05 格。该点在楼面外侧；正面窗格横跨相邻区段。
- 视距 8 的第 **1244→1245** 帧，Z 从 36527.996 变为 36528.132，间隔 17.11 ms。数层窗栏随正面区段同时变为黑白、绿色长条。相机距立面参考点 `(-27657.5,36327.5)` 水平约 201.9 格。书架两帧均为原版。原始探针两帧都已在宏 L2、权重 177。可见前排几何位于 Z=36323…36331，跨过 `Z=36528` 后与相机所在区块的 Z 差从 12 变为 13。该次原始探针只记录单个历史位置；后续队列已同时记录前排两侧和第二层窗格的驻留。
- 视距 3 的回程第 **2233→2234** 帧，Z=36379.884→36379.620，多层立面恢复细节。较远的第 **1408→1409** 帧，Z=36510.012→36510.140，宏 L1 向 L2 的局部权重从 69 跳到 129，可见多处窗格同时改变。
- 原帧可在相应实例 `screenshots\mosaic-near-001244.png` 等位置复核。`C:\Users\13099\.codex\worktrees\bd81\Caustica-fork\build\voxy-visuals\mosaic\visible-v8-switch-1245.png`、`visible-v3-switch-2234.png`、`visible-v3-switch-1409.png` 为各自连续四帧的原尺寸立面裁区。两次全程分别记录 2,448 帧 / 2,156 原图、2,097 帧 / 1,859 原图。

冻结快照的原版区块中，历史点 `(-27656,152,36316)` 是空气。复拍新增的正面样本分别为浅灰玻璃板 `(-27658,152,36323)`、黑色玻璃板 `(-27642,152,36331)`、浅灰玻璃板 `(-27630,152,36328)` 和白色混凝土 `(-27658,168,36328)`。较低的 `(-27660,136,36328)` 是金合欢树叶，后方一格为云杉木栅栏。

![原生视距 8 下高楼窗面于第 1245 帧变为宽色条](mosaic-v8-1245.png)

红桥的玩家坐标为 `(-27229.5,79,36277.5)`，yaw 111°、pitch 9°，原版 8 / Voxy 128。`a1-19a8166-mosaic-v8\screenshots\mosaic-bridge.png` 及 `mosaic-bridge-source.tsv` 最后两帧记录了三段桥面。

- 桥墩 `(-27278,64,36248)` 在水平 56.1 格，由原版提供。
- 桥体 `(-27388,64,36248)` 在 160.6 格，由 Voxy 细分段提供。冻结的原版区块在邻近 Z=36251、Y=69 有铁栏杆，在 Z=36250、Y=72 有玻璃板。
- 远桥 `(-27542,64,36248)` 在 313.3 格，由稳定宏 L2 提供，权重 256。原尺寸裁区分别检查桥墩旁近栏杆、中间重复栏杆间隙、远端桥台、左侧林线。

## 宏瓦片窗列

`a1-19a8166-terrain-native\tower-traverse.tsv` 第 **730→731** 帧的 38.49 ms 内，相机仅移动 0.274 格。楼体样本在 L2/L3 混合带的局部权重由 452 到 373，整排窗列同步收缩。实际发布计划的九个锚点打包值分别为 `10180631151120`、`9079975428624`。原生保留 849 个渲染帧、737 张原图。RR 对应 `a1-19a8166-terrain-rr`，329 个渲染帧、299 张原图，往返出现多个在动发布权重。

使用同一快照导出的 Voxy 记录重放两次已发布计划，沿 Z 观察左立面的 48 条有占据采样线。第 730→731 帧有 13 条最前占据位置改变，其中 12 条位于 X=−27660 和 −27652 两列，各自六层，Y 从 128 到 168，每隔 8 格同时由 Z=36332 缩至 36328。`444f1c5` 改用世界父格打散八个子格的占据阈值，并为滞后的局部计划插入中间发布；同一对计划的两次中间更新分别改变 9、5 条。此计数只描述冻结地形上的正面占据，最终视觉由实机原帧判读。

- 原始帧在 `a1-19a8166-terrain-native\screenshots\tower-traverse-000730.png` 和 `tower-traverse-000731.png`，原尺寸连续裁区在 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork\build\voxy-visuals\19a8166-native\switch-731.png`。
- 原生、RR 两个实例的 `tower-traverse-part1.mp4` 已由连续游戏原帧编码。包含两端停稳段的墙钟时长分别为 30.340、29.940 秒。每段解码九个去程、折返与回程位置，均与对应源帧和相机吻合，记录在视频旁的 `tower-traverse-part1.video-check.json`。
- RocksDB 导出为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\expanded.bin`，SHA-256 `d7cb45e203dd915db6dc68b2943e59eb5d547194b7c3296da42f395759794ec6`。用 `python facade_replay.py <导出> <tower-traverse.tsv>` 可得到每一条改变的世界坐标。

![原生 L2 至 L3 返回时窗列同步变化的前后帧](mosaic-730-731.png)

## 正式同画面对照

![256 档同机位原尺寸树冠裁区](60d5d78-observer-tree.png)

![256 档同机位原尺寸远岛裁区](60d5d78-observer-island.png)

A 的三张正式全景基线位于 `D:\biancheng\game\Caustica-fork\openspec\changes\improve-voxy-performance-and-lod-transitions\evidence\performance\observer-{48,128,256}.png`。30 秒静止，创意飞行、原版 8、DLSS-RR，脚部 `(-29120,166,36416)`、yaw −90°、pitch 4°。256 档原图前景能看出灰绿色原版叶纹过线成为亮绿色方块；最远岛上仍有较大单色面。B 的 `observer.py` 复用 A 的角色 NBT、选项、测试 fixture、出生位置与观察时间，给候选另解压存档。`pair.py` 同时生成两幅完整 1920×1080 画面和预先指定坐标的未缩放裁区，并记录输入图片 SHA-256。

A 已在同机位实拍 `60d5d78`，原始 1920×1080 图在 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\trials\material-60d5d78-256\screenshots\observer-2.png`。B 保存的整幅并列、树冠与远岛原尺寸裁区位于 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork\build\voxy-visuals\pairs\observer-256-60d5d78`。近侧树冠、坡面出现与原版相连的纹理。远岛前沿、屋顶和旁边的树冠仍有规则大台阶。

A 的屋顶标记 `(-27896,184,36328)` 所在 L4 单元覆盖 X=−27904…−27889、Y=176…191、Z=36320…36335。在冻结原版区块中只有 `(-27889,186,36332)` 的绊线和正上方一格白色地毯为非空气。Voxy L0 对应 4,094 个空气、1 个编号 339 和 1 个编号 103。单元中心在 L0、L1、L2 的记录均为空，L3、L4 的记录均为 103。队列中两张近照沿 A 的观察方向推进至距实际地毯 96 格，一张保持原 yaw −90°、pitch 4°，另一张升高看结构平面，同时查实际驻留。

完整高楼、林线和水岸正常往返及四处慢速交界见 `suite.py`。冻结存档的 `d97a729` 原生、RR 高楼窗列基线沿用 `a1-publication.md` 中的原帧。红桥中段的独立动态路线在 X=−27349.5…−27141.5 往返，每程 208 格，保持玩家 Y=79、Z=36277.5，镜头跟踪同一铁栏杆，两个端点各停 5 秒。红桥、带书架的高楼和树林对照在正式基线副本单独填写。每项以同机位远端稳态、运动中的真实变化和停稳结果分别判读。

```powershell
$b = 'openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/visuals'
$q = 'build/voxy-visuals/mosaic-60d5d78-queues'
$r = 'D:/biancheng/game/Caustica-fork/build/voxy-visuals-b'
python -B "$b/mosaic.py" $q
python -B "$b/observer.py" prepare 60d5d78 256 128 48
# 取得显卡时段后
python -B "$b/observer.py" capture 60d5d78 256
python -B "$b/suite.py" run $q "terrain=$r/a1-60d5d78-terrain-native" --first mosaic-bridge --last tower-traverse
python -B "$b/suite.py" run $q "light=$r/a1-60d5d78-mosaic-v3" --first mosaic-bridge --last mosaic-near --radius 128
```
