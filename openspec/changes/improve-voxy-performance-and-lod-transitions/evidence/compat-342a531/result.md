# 342a531 C1–C4 正式功能验收

2026-12-01 上海时间。七次 JVM 使用普通产品包 `D:/biancheng/game/Caustica-test-outputs/integration/caustica-342a531.jar`，SHA-256 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。首个启动日志 16:50:57，末次正常存盘 17:05:09，Voxy 17:05:10 退出。C 客户端和待启动队列均为零。退出时新批目录共有 2,199,278,250 字节，含 344 张原始截图（55,942,524 字节）。实拍统一使用 4 SPP。各目录保留实际启动参数、设置、日志、存档和命令记录。证据根为 `D:/biancheng/game/Caustica-test-outputs/compat-342a531`。

复跑使用 `run-stage.ps1`、分阶段的 `run-cases.ps1` 与 `queues/`。如记录于 `preflight.json`，当前冻结 OSHACRA 源为 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/OSHACRA-performance-a1.zip`，SHA-256 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`。C3 与 C4 各实例分别提取独立的岛屿副本。双塔从种子 421904 的未建塔档复制，源 `level.dat` SHA-256 `9715bdefa6446d95a49fe4d55e4b42deccffc4c0a1ae2dd4579d270e47938ee6`。C2 从本次 C1 完整重启正常退出后的塔档单独复制。C1–C4 的可选 frameStats 关闭，晴雨统计见此前独立烟测。

## C1 建塔、卸载、拆塔和完整重启通过

PID 16624 起始两个塔身坐标 (1032,12,1036)、(1064,12,1036) 均无 L0/L2 磁盘页，全库 228/28 页。40.466 秒两个原版区块卸载。91.600 和 91.607 秒两处 L0/L2 页均存在，全库 612/44 页，91.699 秒拍到双塔。161.945 秒拆除后的图只见红塔。眼位 (1048.5,4.62,1272.5)、yaw 180°、pitch 0°，输出 854×480。双塔红/黄选区 RGB 中位数 (210,118,119)/(239,219,146)，拆黄塔后 (209,117,118)/(180,193,191)。16:53:55 保存全部维度。

冷启动 PID 38052。20.575 秒 READY，20.852 秒在原版区块均未加载时，两塔位置由 L2 宏面接管。已录红混凝土仍在，黄塔旧位置已记录为空气。`candidate-live-cold-cold-002.png` 在 22.617 秒以完全一致的眼位和朝向拍到红塔，选区 RGB (209,117,118)/(180,193,191)。后段相机偏航漂移 0.15°，配对使用前段准确原帧。16:55:07 保存并关闭 Voxy。日志为 `candidate-live/{live,cold}.stdout.log`，证据图在 `candidate-live/screenshots/`。

## C2 禁止采集和往返维度通过

PID 24688，从本轮冷启动后单红塔档派生。关闭采集后，在 (1320,−62,1288) 到访前、原版已加载且能读到泥土、再次卸载后均无新增 L0/L2 磁盘页，全库保持 612/44。卸载后没有该点的远景驻留，旧红塔仍可见。

末地与主世界各有 73 张、90 张序号连续的原图。首帧 `dim-frame-01-0000.png` 与 `dim-frame-02-0000.png` 均为 Loading terrain。末地首张实际世界画面 `dim-frame-01-0001.png` 是 RT 6265，距加载图 632.5626 ms。回主世界首张实际画面 `dim-frame-02-0001.png` 是 RT 7066，距加载图 47.7578 ms。两个首张世界画面的旧塔中心与两侧选区均为背景色，最后 `candidate-off-returned.png` 只恢复红塔。首帧间隔为探针记录时间差。日志与 PNG 在 `candidate-off/`，16:58:34 保存全部维度。

## C3 移除 Voxy 与 Sodium 后的 Vulkan RT 和水通过

有模组 PID 3660，无模组 PID 38688。两端均进入 Vulkan RT，DLSS RR 实际 427×240 → 854×480。无模组的 38,390 行类加载日志中无 Voxy、Sodium 或 `VoxyWorldTerrain` 实现类。近水两个镜头均为眼位 (−27708.5,67.62,36744.5)、yaw −173.07°，分别 pitch 39° 与 4°。无模组仍见近水和阶梯海床，有模组的远处楼体倒影随远景移除消失。远岸两端眼位 (−27234.5,127.62,36316.5)、yaw 90°、pitch 13°，太阳角 0。无模组同进程固定相机取得的三张图都匹配。原图为 `candidate-island/screenshots/{near-water,near-water-raised,horizon}.png` 与 `candidate-no-mods/screenshots/` 同名对照。两个实例分别于 17:00:40、17:02:22 保存全部维度。

## C4 立面材质接管通过

PID 29412 和 41072 从独立冻结岛档起跑。视距 3 和 8 均为眼位 (−27680.5,123.62,36412.5)、yaw −165.4034°、pitch −16.2315°，Vulkan、RR 960×540 → 1920×1080。桦树叶 (−27657,164,36328)、浅灰玻璃板 (−27656,162,36328)、黑混凝土 (−27652,167,36329) 三处，视距 3 实测为 Voxy 细分段，视距 8 为原版。人工加入的书架在两档均为原版。两张同机位原图保留窗框、窗格和白色阳台，旧亮绿条未再出现。树冠边缘和窗格造型仍有可辨细节差别。原图在 `facade-v3/screenshots/c4-facade.png` 和 `facade-v8/screenshots/c4-facade.png`，归属和姿态见各自 `facade.stdout.log`。17:03:51 与 17:05:09 保存全部维度。
