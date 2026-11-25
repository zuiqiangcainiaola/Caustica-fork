# 256 区块观察点的宏瓦片遮盖

产品 `60d5d78`，JAR SHA-256 为 `9c08f0eb74829e46743a499cd681c270cf85eb4129fa1b880cdc3e52cc197bff`。使用 A 组已完成的 `material-60d5d78-256` 试跑与同一 OSHACRA 冻结库。原版视距 8、Voxy 视距 256 区块。

## 观察点

玩家位于 `(-29120,166,36416)` 时，细分窗口 25×25 列内完整容纳 72 个有记录且会产生几何的 64³ 宏瓦片。它们占据六乘六个水平位置，每处有 Y=0、64 两层，原点 X 从 −29312 到 −28992、Z 从 36224 到 36544，步长均为 64。全部 72 张 L1 页及所含的 576 张 L0 页都存在。其内有 32 块同时完全落入原版 8 区块的几何范围。 [逐瓦片坐标、页数、距离与三角下界](observer-surface-planes.csv)

固定规划下，72 块的宏网格至少包含 **8,468 个三角形**，其中内圈 32 块至少包含 **5,864 个**。按瓦片中心到玩家的水平距离分组如下。

| 水平中心距（格） | 宏块数 | 已证三角下界 |
| ---: | ---: | ---: |
| 45.255 | 8 | 1,500 |
| 101.193 | 16 | 3,426 |
| 135.765 | 8 | 938 |
| 163.169 | 16 | 1,784 |
| 186.590 | 16 | 528 |
| 226.274 | 8 | 292 |

截图邻近的实际 WORK 样本（`20784428532300 ns`）为 resident 4,405、planned 746、pendingUnique 1、publishedLights 13,224。同一位置预热结束前的 WORK（`20814085840000 ns`）为 resident 4,405、planned 746、pendingUnique 0、inFlight 0、active 0、publishedLights 13,237。现有日志只记录五个远地标各自的一个位，无法给出这两个时刻逐实例的 64 位掩码或精确宏网格三角总数。

## 路线

对 96 秒路线内实际写出的 93 个 WORK 坐标，以及出发前最后一个观察点，使用同一存档的 L4→L3→L2 子节点递归重建宏请求，再与圆形视距及方形细分窗口求交。94 个位置的全部请求数都与日志的 planned 一致。路线的完整窗口候选为 35–72 块，中位数 53；连同观察点总共涉及 132 个不同的宏瓦片。移动时，等待替代宏网格发布的旧细列还可能暂留，某个位置的窗口计数并不直接给出该帧遮盖数。 [逐次窗口统计](window-samples.csv) · [各位置对应的宏瓦片](window-tiles.csv)

## 计数方法

- `RtTerrain.syncVoxyWindow` 在此试跑采用水平半径 8+4 区块。一个 64³ 瓦片包含 4×4×4 个 16³ 子段，掩码位序为 `(sx&3) + 4*(sz&3) + 16*(sy&3)`。原版或细分网格发布、已知空段完成等状态会更新覆盖位。实际宏实例在发布时取得掩码，之后还可在表更新时改变。
- 三角下界使用 `VoxyLodTile` 的九个锚点、网格间距及两次取样选择。按原始记录寻找确定的实心→空气相邻对，包含内部切片和宏块底面。只要插值会用到两级，两端必须都能证明同一种占据状态才计入。相同轴、朝向与切片上的所有证据仅计一个矩形，即两个三角。不同切片或朝向在 `VoxySurface.mesh` 中分开合面。水、其他材质分割、外侧面和顶面仍可能增加实际三角数。
- `RtComposite` 取 `RtTerrain.staticInstances()` 交给 `RtEntities.beginFrame` 作为地形 TLAS 实例列表。`RtSectionTable.write` 将已发布宏瓦片的 `fineMask` 写入区段表。当前宏瓦片的全部三角都在 cutout 桶，`triBase[2]`、`triBase[3]` 都等于宏三角总数。命中着色器 `world.rahit` 在宏格已覆盖时执行 `IgnoreHit()`。可靠的实机统计应在同一次实例交付读取掩码和三角数。以上静态数字不能换算成帧时间。

在项目根目录可用 Python、NumPy 及 zstandard 复算。

```powershell
$perf = 'C:/Users/13099/.codex/worktrees/67a9/Caustica-fork/build/voxy-performance'
$ev = 'openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/compat-mask'
python "$ev/window.py" "$perf/trials/material-60d5d78-256" $perf 'build/voxy-compat/mask-audit/recheck'
```

## B 组单帧采样

已用 JDK 25.0.2 编译独立探针，保存在 `C:\Users\13099\.codex\worktrees\65ba\Caustica-fork\build\voxy-compat\mask-audit\probe\maskedtiles.jar`，SHA-256 为 `47103c2bdbfa434e5201ab6b2e3d452214c4d9f76a65591b53f0e249a5a4c46c`。本次只在 CPU 上构建与复算。该探针的客户端运行结果待取。

1. 在独立的非正式测帧实例启动前，将探针放进 `mods`。用同包、同快照、原版 8 与 Voxy 256 到观察点停稳。
2. 在该实例根目录执行 `Set-Content mask-audit.request observer`。探针在 `staticInstances()` 返回时按列表的 customIndex 定位实际槽位，核对实例索引后，保存每个宏实例的原点、中心水平距、掩码十六进制、置位数和三角数。
3. 日志行 `MASK_AUDIT` 给出帧序、玩家位置、`full/partial/unmasked` 和 `fullTris/macroTris`；同实例中的 `mask-tiles-<ns>.csv` 可与上述 72 个原点逐一比对。将请求文件内容改为另一标签，可在路线转向处再取一帧。正式测帧使用原有性能实例。
