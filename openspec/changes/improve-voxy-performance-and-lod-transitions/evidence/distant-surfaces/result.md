# 宏瓦片实心面的离线核对

本页记录材质候选 `617125c`，已集成于 `60d5d78`。后续实心轮廓候选、冻结参照及整瓦片工作量见[轮廓回放](shape.md)。

冻结存档为 `build/voxy-integration/OSHACRA-performance-a1.zip`。旧的 256 区块[观察点原图](../performance/observer-256.png)中，靠近 HUD 的灰绿树冠在远侧变成大片亮绿块。[高楼基线连续帧](../visuals/baseline-switch.png)中，同一立面左侧多排绿白窗格随切换合并。两图均拍摄于本次材质修复之前。

## 冻结记录

以高楼 L3 单元 `(-27640,160,36328)` 的 +Z 面为样本。L3 记录为灰色混凝土，+Z 邻格为空。沿同一投影列从外向内读 L1，16 个子面分别命中 6 个白混凝土、5 个灰混凝土、3 个黑混凝土、2 个黑色染色玻璃板。每个子面宽高各 2 格。用 A 的冻结导出可重读四行原始材质。

```powershell
$e = 'openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/distant-surfaces'
$a = 'C:/Users/13099/.codex/worktrees/67a9/Caustica-fork/build/voxy-performance'
python "$e/frozen_face.py" "$a/expanded.bin" "$a/idmap.bin"
```

林线 `(-27648,107,36348)` 的 L0 至 L4 均记录为橡树叶。读取 Minecraft 26.2 原版资源得橡树叶第一帧 16×16 像素，172 个像素有非零 alpha，含 4 种 RGB。云杉叶有 160 个非零 alpha 像素，含 6 种 RGB。橡木横截面有 9 种 RGB，侧面有 6 种。宏面使用实际烘焙面材质、面方向及记录的生物群系 tint，沿方块尺度重复采样。宏瓦片的外形仍由所选几何层级决定。

## 网格验证

`VoxyMacroFacesTest` 用冻结高楼的数据核对正反面取样、凹入表面、窗墙位置，并检查缺页回退、已录空气、水高、六面的材质 ID、局部层级过渡及合面。高楼夹具使用四个独立材质 ID 表示四种已录表面，8×8 的立面从原先一个矩形变为八个，每个子面恰覆盖一次。同材质同 tint 的相邻几何格仍合成一个矩形。该计数是网格夹具结果，实际模型解析和画面使用下面的客户端复测。

E 的采样和网格实现与 B 的 `7585289`、C 的读页及面材质接口在 JDK 25.0.2 下完成定向 Java 编译。`VoxyMacroFacesTest`、`VoxySurfaceTest`、`VoxyLodTileTest` 共 20 项通过。稳定 L1/L2/L3/L4 的实心面分别用 1/1/2/4 格采样间距，每个已暴露的几何面最多 4×4 个采样列。带覆盖掩码的瓦片按命中位置投影 UV，上传只需 4 字节占位，原来每片三角形上传 24 字节零值 UV。

## 实机复现

- 读取 B 的[高楼路线和固定画质](../visuals/README.md)，使用冻结世界、Voxy 128、原版 8，X=-27680.5、Y=122、yaw=-176°、pitch=-4°。在 Z=36670.5 与 36742.5 间往返，分别以原生分辨率和 DLSS-RR 在两端停住，对照窗列及实际发布层级。
- 用 A 的[256 档观察点](../performance/residency.txt) `(-29120,166,36416)` 复拍树冠、远岛和岸线，检查原版接管处的颜色与方块尺度。稳定截图、倒影、阴影及三档性能由同一集成包验证，本组未占用显卡。
