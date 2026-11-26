# C 组 · d97a729 存档与兼容性基线

证据目录为 C:\Users\13099\.codex\worktrees\65ba\Caustica-fork\build\voxy-compat。原始 PNG 在各实例 screenshots 子目录，原始标准输出在对应阶段的 *.stdout.log，进程号在 baseline-processes.txt。各步骤的实际命令和等待时间见 queues。本文时间为测试探针单调时钟，方块变化按约 0.25 秒采样，塔截图约每秒一张，报告的是首次采到该状态的时间。

## 版本与机位

- Git 代码 d97a729，共同工作树提交 b6302e4，Caustica 0.5 基线 SHA-256 为 866e0b4dc0dbe3d62e4182be9e4568779d8514ccde4dfd69428de189b618ebba。Minecraft 26.2、Fabric Loader 0.19.3、Fabric API 0.156.0+26.2、Voxy 0.2.19-beta、Sodium 0.9.1+mc26.2、Java 25.0.2、RTX 4060 Laptop / NVIDIA 621.01。Vulkan，854×480，DLSS-RR 427×240，4 spp，最多 4 次反弹，手动 EV 0；FOV 70°，原版 3 区块，Voxy 48 区块。新档开启采集，关闭采集与 OSHACRA 场景另有各自的配置副本。
- 总控正式快照 D:\biancheng\game\Caustica-fork\build\voxy-integration\OSHACRA-performance-a1.zip，SHA-256 为 4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd。四个 OSHACRA 实例启动前均逐文件核对 814 个世界文件。归档另有配置文件；C 组兼容性按要求保留 48 区块。原 coast-p3 诊断副本在各实例 saves/island-original-coast-p3。正式实测使用 saves/island。见 official-island.json。
- 塔用种子 421904 的新建超平坦世界。观察点 (1048.5,3,1272.5)，yaw 180°，pitch 0°，塔身 (1032,12,1036)、(1064,12,1036)，水平距离约 237 格。实际坐标、飞行、两次建造与拆除的完整命令见 queues/live.txt。seed 阶段正常退出后，把同一个种子存档分别复制给两个版本。新档 level.dat SHA-256 为 9715bdefa6446d95a49fe4d55e4b42deccffc4c0a1ae2dd4579d270e47938ee6。

## 首次采集与卸载 · 通过

seed 和 baseline-live 首次进塔区前都确认两处原版区块未加载、两处 L0/L2 磁盘页均不存在，全库 228/28 页。引擎在黄塔坐标返回过 L2 空气，独立磁盘枚举仍为无页。建造黄塔的指令时间 t=33.626，t=39.774 首次读到双方 L0/L2 的红/黄混凝土，此时两区块都还在原版。t=40.144 和 40.147 依次发生卸载。t=46.126 回到观察点，t=50.624 采到 L2 驻留并由宏瓦片覆盖两塔，t=51.328 的截图首次同时见双塔，距到达 5.202 秒。两处随后都枚举到 L0/L2 磁盘页，全库 612/44 页。

原图 baseline-live/screenshots/baseline-live-double-005.png、baseline-live-double.png。采样核对用图中两处固定的 7×7 像素区域，中心 (405,231) 和 (446,231)。双塔首现时的中位 RGB 为 (214,133,131) 和 (235,235,163)。前一张两处均为背景色。

## 同次进档拆除黄塔 · 通过

相对拆塔指令 t=104.938，0.366 秒后，L0/L2 都读到原黄塔位置为空气、红塔仍为红混凝土。5.578 和 5.680 秒后分别卸载两个原版区块。10.650 秒后采到两个位置均由驻留 L2 负责，11.485 秒后返回观察点，11.585 秒的第一张固定机位截图只剩红塔。在随后约 45 秒的同机位序列中也未再检出黄塔。原图 baseline-live/screenshots/baseline-live-single-000.png、baseline-live-single.png。

## 全新进程恢复 · 通过

基线双塔进程 8076 正常保存所有维度并关闭 Voxy。冷启动 PID 42700 在同一存档直接恢复于观察点，红黄两处原版区块均未加载。探针 READY 后 5.507 秒首次采到 L2 驻留，5.608 秒时图片只显示红塔；塔区未被再访。详见 baseline-live/cold.stdout.log 和 baseline-live/screenshots/baseline-live-cold-cold-002.png。

## 关闭采集 · 通过

关闭采集的独立副本从旧页直接恢复 L2 红塔。未访问点 (1320,-62,1288) 出发前、在场、返回后均无 L0/L2 磁盘页，全库始终为 612/44 页。在场时原版区块已加载，原版方块为泥土；返程后原版已卸载，GPU 无对应远景。回到原机位仍见红塔。原始事件见 baseline-off/off-dimensions.stdout.log，原图见 baseline-off/screenshots/baseline-off-saved.png 和 baseline-off-saved-after.png。

## 主世界 → 末地 → 主世界 · 基线失败

在关闭采集的副本中从相同坐标进入末地。t=113.827 发送传送命令，t=114.339 已采到末地两个塔位均无驻留，日志显示已创建新的 WorldEngine；末地的磁盘枚举全库 L0/L2 都为零。在 t=114.858 的原图 baseline-off/screenshots/baseline-off-to-end-001.png，成就提示已经出现，原主世界红塔的位置仍有淡红色矩形。横向相邻天空的 7×13 区域颜色均值约 (166,187,192)，塔身同高区域约 (170,181,185)。t=115.957 的下一张两区域已相同。t=116.158 游戏命令确认维度为 minecraft:the_end。正常返回主世界后已有 L2 红塔恢复。这个现象持续约一秒量级的取证窗口，截取的首尾图无法给出局部残影的准确持续帧数。

产品调用链：Caustica 在切换世界时清理地形驻留，Voxy 按世界标识选择新引擎。DLSS-RR 的 NGX feature 在同分辨率下继续使用，原 RtDlssRr.resetHistory 只在创建 feature 时置位。修复接入 Fabric 26.2 的 ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE，使新世界首次 evaluateDlssd 使用已有 reset 参数；无需重建 feature 或等待 GPU idle。

## 移除 Voxy 和 Sodium · 近景 RT 与水

两组都使用正式快照、同相机与相同 RT 设置。旁路实例 mods 只有 Caustica、Fabric API、截图探针。两组日志均显示 Vulkan RT composite 激活，DLSS-RR 427×240 → 854×480。俯角 39° 时两组均看到相同的近海水体和阶梯状海床；仅有 Voxy 的组能看见远楼离屏倒影。抬高到俯角 4°，远楼和岸线一起从无可选模组的画面消失，近景水仍正常。原图 baseline-island/screenshots/near-water.png、near-water-raised.png 与 baseline-no-mods/screenshots 同名图片，对照总图 baseline-water-pair.png。东岸固定点 (-27504,62,36316) 实际采样 L1 水、L2 石；有 Voxy 的远景瓦片驻留于 L2。

无可选模组实例的 classload.log 共 38,352 行，加载成功记录中 Voxy、Sodium 实现包以及 Caustica 的 VoxyWorldTerrain 均为零；标准输出中没有 ClassNotFoundException/NoClassDefFoundError，标准错误为空。两实例均完成正常存盘退出。正式快照载入时有 Terralith 旧结构标识提示，未阻断进档或近海测试。

## 局部修复复拍与待验部分

第一步仅替换基线包中的 RtDlssRr.class，其他 JAR 条目逐一比对相同，诊断包 SHA-256 为 dd8996a14be0192a0afd1ff42a58defe06b57620eb67e075b27af5045d5b437e。独立客户端 PID 38892，使用同一单红塔存档副本与关闭采集的设置，等待主世界 L2 红塔稳定后，同机位同方向传送到末地。测试命令见 queues/fixed-dimension.txt，原始 50 张按客户端 tick 取样的 PNG、完整日志和返回主世界的截图见 world-change-fix/replay；游戏 tick 可能取到重复渲染帧。区域测量由 world-change-fix/measure.py 产生，原始数据见 world-change-fix/roi.csv。

t=42.434 发出主世界→末地命令，t=42.572 当前末地已无红塔记录和驻留。与基线出现淡红塔影的约 1 秒位置相比，局部修复同一时刻已是均匀天空。密集采样仍在 t=42.590/42.593 观测到少量先前塔形色差（红、绿、蓝通道相对邻近天空约 +1.64、−2.79、−3.20）。从 t=42.634 起，后续 47 张样本已看不出该轮廓。原版早期画面与局部修复最早几张并非同频率取样，不能据此声称修复后的每帧均已清空。新世界无页，回到主世界后红塔仍由 L2 恢复，进程正常退出。

第二步将待处理的地形清场请求也放到每帧流式处理前消费。原先仅在 tick 处理，当切换在两次 tick 之间发生时，重置后的首个 RT 帧仍可能取得旧地形。这是从调用链发现的时序缺口，尚未实测它是否足以消除最后两张残影。局部 javac 验证第二步时使用普通 Minecraft 运行类路径，未包含 Fabric Loom 注入的 TextureAtlas.spriteFinder()，在既有代码处停止。该版本待统一构建与实机复测；第一步单类已编译且已实机运行。独占时段已结束，最后的 PID 38892 已正常退出，显卡交 A。

仓内随附[双塔时序对照](tower-sequence.png)、[有无模组水面对照](baseline-water-pair.png)、[基线末地残影原图](baseline-off-to-end-001.png)、[单类修复早期残影原图](fixed-end-tick-001.png)、[局部颜色测量](partial-fix-roi.csv)和[按实例筛选的实机事件](events.txt)。完整序列、全部实例配置、原始日志与命令队列保留在本报告首行的本地路径。
