# 原版近景与 Voxy 细分段交接

## 已复现的差异

2026-11-25，B 组在产品 `19a8166` 的两份 OSHACRA 实例中，将原版视距分别设为 3 和 8 区块。两次均使用 Voxy 128 区块、原生 RT 1920×1080、1 spp、4 次反弹、FOV 70°、手动曝光，关闭 DLSS-RR 和采集。相机眼位为 `(-27680.5, 123.6199999, 36412.5)`，yaw 为 `-165.4034`，pitch 为 `-16.2315`。两次画面的右侧有同一面原版书架，来自回放脚本的临时放置。

![同一机位原帧裁切，左为视距 3，右为视距 8](tower-v3-v8.png)

并排图取两张原始 PNG 的同一矩形 `x=894..1523, y=330..679`，保留原像素。左图阳台出现整片亮绿色，黑窗框断开，右图可以逐个辨认窗格，前景两边都可辨认书脊。取左列阳台矩形 `x=955..1007, y=401..421`，满足 `G>120, G−R>18, G−B>18` 的像素占比分别为 71.07% 和 0.18%。书架矩形 `x=1360..1459, y=501..634` 的对应占比为 5.04% 和 4.72%。原生单样本画面含路径追踪噪声，这组数用于标识亮绿横条。

完整原帧及各自的 `logs/latest.log` 位于以下实例。原帧文件均为 `screenshots/mosaic-control.png`。

- `D:\biancheng\game\Caustica-fork\build\voxy-visuals-b\a1-19a8166-mosaic-v3`。PNG SHA-256 为 `3b47b512951980578aa192df7c57c5df8bee3746b4d9243e12f411297574a3bd`。
- `D:\biancheng\game\Caustica-fork\build\voxy-visuals-b\a1-19a8166-mosaic-v8`。PNG SHA-256 为 `74ab1ae4caf0f78a27c586162d0d0b80cfedc3a2cef186d074d703bcd824fb0a`。

两份日志在该静止机位分别报告原探针 `(-27656,152,36316)` 为 `voxy-fine` 和 `native`。它是空气，本身也在立面以北一列区块。书架探针 `(-27671,126,36402)` 两次均报告 `native`、`minecraft:bookshelf`。下一次复拍应直接查询下列立面方块的归属。

## 实物与记录

从视距 8 原帧选像素，以眼位、朝向及 FOV 遍历射线，读取原版区块中经过的首个非空气方块。窗格和树叶有透明部分，像素给出定位范围，方块坐标用来复核具体材质。另从 A 组冻结库导出的页和映射表解码 L0–L4。 [逐点记录](blocks.txt)

- 阳台树叶在像素 `(974,420)`，方块 `(-27657,164,36328)`。L0 到 L3 都保存了桦树叶，L0 还保存了平原生物群系、天空光 14 和方块光 9。
- 阳台玻璃板在 `(984,430)`，方块 `(-27656,162,36328)`。L0 是浅灰色染色玻璃板，L1、L2 为白混凝土。该方块位于 16³ 区段内部，旧细分段选择了 L1。
- 黑色窗框在 `(1020,400)`，方块 `(-27652,167,36329)`。L0 是黑混凝土，L1–L4 都为灰混凝土。
- 书架对照在 `(1390,554)`，方块 `(-27672,126,36402)`。冻结库在此处 L0–L4 均为空气，符合书架由回放在原版近景放置且采集关闭的设置。

## 产品修复

修复提交为 `3f5e271`，基于 `f2a4871`。细分段原来的 `VoxyWorldTerrain.mesh` 在有 L0、L1 两种数据时使用 L1 内部体素。即使选到了正确的树叶，随后仍通过 `getMapColor` 将方块降为单色。贪心面没有方块模型 UV，命中着色器按同一种粗糙不透明材质处理。树叶、窗格和窗框在这两步失去不同的细节。

有 L0 页时，新路径复制本区段及一格邻域的原始记录，用 Voxy 映射表恢复方块状态，把该视图交给原版近景同一个 RT 建模器。模型朝向、真实 UV、表面材质、裁切、玻璃、流体和发光面由现有路径处理。生物群系颜色及雨面曝光来自记录。区段无 L0 页时沿用已有 L1 粗几何。原版区块加载半径和存档格式沿用原设置。

宏面使用 E 提供的可见面采样。C 提供 `VoxyRecords.voxel`、`VoxyRecords.face`、按材质快照缓存的模型面查询和着色标志位 32。着色器每世界方块重复一次 sprite，按未包裹的 UV 梯度计算 mip，在选定 sprite 的范围内采样。同一粗面可跨许多方块，覆盖掩码仍通过原地址传递。宏面保留实心占据，玻璃和叶片在这一级按原 sprite 的颜色近似。

## 复现与验证

1. 在项目根目录，使用 Python 3 与 `zstandard` 运行以下命令，可从冻结页重取前述状态。两份输入的 SHA-256 分别为 `d7cb45e203dd915db6dc68b2943e59eb5d547194b7c3296da42f395759794ec6` 和 `f7c4e673753c2324146b015f4e01204ef9a0e1ec2c12764b0967e16e091a9c05`。

   ```powershell
   $dump = 'C:/Users/13099/.codex/worktrees/67a9/Caustica-fork/build/voxy-performance'
   python openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/compat-material/probe.py "$dump/expanded.bin" "$dump/idmap.bin"
   ```

2. 分别使用正式冻结包 `D:\biancheng\game\Caustica-fork\build\voxy-integration\OSHACRA-performance-a1.zip` 的独立副本，保持上述设置，游戏内时间设为 6000。先传送 `/tp @a -27680.5 122 36412.5 -165.4034 -16.2315`，执行 `/fill -27672 125 36402 -27670 127 36402 minecraft:bookshelf`，地形稳定后保存 PNG。检查上述三个立面点和书架的归属及画面。相同实例中的 `mosaic-near.replay.txt` 给出双向飞行路线。
3. C 工作树的独立构建输出在 `C:\Users\13099\.codex\worktrees\65ba\Caustica-fork\build\voxy-compat\material-handoff`。9 个新增或修改的 Java 类用 JDK 25.0.2 编译通过，`world.rchit` 用项目的 Slang 参数生成 SPIR-V，`spirv-val --target-env vulkan1.2` 通过。这里的实机原帧属于诊断版本 `19a8166`。合并 E、B 后的清晰度和性能，以及同一最终包的存档、维度、移除模组回归，等总控分配实机时段。
