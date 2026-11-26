# A 组扩录快照与性能机位

工作树为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork`，分支为 `codex/voxy-performance`，起点 `b6302e4`。基线为 `d97a729`，留存包 `D:\biancheng\game\Caustica-fork\build\voxy-phase4\phase3-caustica-0.5.jar` 的 SHA-256 为 `866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba`。运行栈为 Minecraft 26.2、Fabric Loader 0.19.3、Fabric API 0.156.0+26.2、Voxy 0.2.19-beta、Sodium 0.9.1 和 JDK 25.0.2。测试机为 RTX 4060 Laptop GPU，驱动 621.01，显存 8188 MiB。

## 复用冻结副本

使用 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork\build\voxy-performance\OSHACRA-performance-a1.zip`。SHA-256 为 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`，241,112,942 字节，815 项 CRC 全部通过。解压到各自的独立目录，包含 `saves/island` 和 `config/voxy-config.json`。归档内采集已关闭。每个测试实例单独设定 Voxy 半径。

1. 总控指定的源为 `D:\biancheng\game\Caustica-fork\build\voxy-phase4\coast-p3\saves\island`。独立复制整个存档。对复制出的主世界 RocksDB 用 `tools/voxy-performance/ExportSections.java` 以 RocksDB JNI 10.2.1 的 `openReadOnly` 遍历逻辑存活记录。八字节大端键、四字节大端长度后紧随 Voxy 原压缩页。第三个参数可另存四字节键的 ID 映射。
2. 使用 `python tools/voxy-performance/coverage.py <导出文件> --observer -27760 36438`。解压全部页并核对内部页键与调色板长度，依照 SaveLoadSystem3 和 Mapper 的记录布局，把同一 XZ 列的非空气方块去重。初始快照共 508,416 个 L0 水平列，全部在这个视点的 768 格半径内。原始导出在工作树内 `build/voxy-performance/world_sections.bin`。
3. 原版主世界含不同年代的 Anvil 区块。用 26.2 发布版客户端 classpath 运行 `UpgradeStrip.java <复制存档的 dimensions/minecraft/overworld/region> <新输出目录> -29568 -26113 36224 36607`。转换使用 Mojang DataFixTypes.CHUNK，维度与生成器取自主世界配置。导出了官方 Voxy 导入器可接受的 4,322 块，其中 `minecraft:full` 1,630 块，升级后的 `minecraft:empty` 2,692 块。其他状态没有导入。原始日志为 `build/voxy-performance/strip-export.log`。
4. 导入器、注册表运行环境与实际启动参数保存在 `build/voxy-performance/import-runtime`。工具源码为 `ImportLauncher.java`、`HeadlessImport.java`。对新的独立副本运行相同的 `import.args`，其中最后两行为该工作副本存档路径和第 3 步生成的目录。Fabric 加载对应版本的发布模组，Minecraft 的本地测试服提供原版注册表。Voxy 的 WorldImporter 从转换后的真实区块生成和保存各层地形。存档种子计算出的 Voxy 维度目录与原有记录一致。导入进程报告 4,322 块，正常关闭实例及 RocksDB，全程没有启动游戏渲染器。完整日志为 `build/voxy-performance/import-runtime/second.log`。源与新存档的 Voxy 目录以外文件名及内容哈希逐一相等。
5. 对关闭后的派生库再次运行 `ExportSections.java` 和 `coverage.py --observer -29120 36416`。归档解压副本的全量逻辑页导出 SHA-256 为 `d7cb45e203dd915db6dc68b2943e59eb5d547194b7c3296da42f395759794ec6`。结果见同目录的 `coverage-east.json`、`expanded-coverage.json`、`materials.txt` 和 `route-coverage.txt`。L0 面积单位为水平格数。L4 的每个样点代表一列 16×16 格的粗单元。

## 实测路线与已记录地标

观察点脚部为 `(-29120, 166, 36416)`，朝东，yaw −90°、pitch 4°，FOV 70°。静候 60 秒后，以 10 格/秒向东飞 44 秒，做 4 秒半圆转向，再向西飞 44 秒和转向 4 秒，回到起点。256 档长跑取 7 圈，共 672 秒。飞行脚本以单调时钟驱动。各版独立解压相同快照并预置测试角色在机位。

- 48 档内有 374,784 个 L0 列，1,464 个 L4 样点。
- 128 档新增外圈有 582,144 个 L0 列，2,274 个 L4 样点。浅蓝、白色楼体屋顶 L0 参照为 `(-27880, 187, 36323)`，相邻 L4 屋顶单元原点为 `(-27904, 176, 36320)`。沿同方向另有云杉树冠 `(-27320, 104, 36664)`。
- 256 档新增外圈有 314,368 个 L0 列，1,228 个 L4 样点。峰顶 `(-26472, 129, 36540)` 在 L0 为雪、L1 至 L4 为石，其 L4 单元原点为 `(-26480, 128, 36528)`。该外圈在最东的转向处仍有 183,487 个 L0 列。
- 原东岸检查点 `(-27504, 62, 36316)` 仍是 L1 水、L2 石。水域检查点 `(-27413, 62, 36316)` 从 L0 至 L4 均为水。

三档同机位全景和实际驻留层级已用客户端核对。地标在画面中的位置、对应的驻留记录、单轮加载与性能数据见 [基线诊断](baseline.md)。

## 运行与原始数据

在工作树执行 `python tools/voxy-performance/trial.py build` 准备独立测试工具。以 `python tools/voxy-performance/trial.py prepare <新目录名> --radius 256` 准备正式基线实例。候选用 `--jar <候选文件>`，实际运行用 `python tools/voxy-performance/trial.py run <目录名>`。诊断用 `--profile`，单独视觉试验用 `--images --load`，长跑用 `--laps 7`。正式测帧须独占显卡且停止录像和重编译。

逐次原始输出在 `build/voxy-performance/trials/<目录名>`。FG 关闭，独立 Java agent 在真实的 LWJGL vkQueuePresentKHR 返回时采集纳秒和 VkResult。路线起止与采样使用同一 JVM 时钟。用 `python tools/voxy-performance/summarize.py <实例目录>` 导出完整跨界区间和单次统计。PresentMon 另外采集同一 PID 的显示事件，是否获得有效扫描输出须按每次 CSV 核对。nvidia-smi 采样的是整块独占测试 GPU 的显存，并包含驱动与系统占用。
