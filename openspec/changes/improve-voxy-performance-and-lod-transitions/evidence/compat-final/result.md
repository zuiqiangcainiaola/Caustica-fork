# 02c929e 存档兼容性与材质回归

C 组于 2026-11-27 使用普通统一锁包 `02c929e`。七份独立实例的 Caustica JAR SHA-256 均为 `49afb075bd069c52e1b7e01e77729ce6a542595cabd0c8a96d19685a0e6f3380`。源包位于 `D:/biancheng/game/Caustica-test-outputs/integration/caustica-02c929e.jar`。与 `4332496` 逐条对照，382 个条目中只改了普通和 SER 的两个 raygen SPIR-V，归档 CRC 全部通过。

原始实例、启动参数、队列、日志与原帧留在 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/65ba/build/voxy-compat/final-c1-c4`。下文的实例和文件名均相对于该绝对目录。测试环境为 Windows、Java 25.0.2、Minecraft 26.2、Fabric Loader 0.19.3、RTX 4060 Laptop 与 Vulkan。使用 Voxy 的实例装 Voxy 0.2.19-beta 和 Sodium 0.9.1。C1–C3 为 4 spp、4 次反弹、DLSS-RR 427×240 → 854×480。C4 同为 4 spp、4 次反弹，DLSS-RR 960×540 → 1920×1080。OSHACRA 实例从 SHA-256 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd` 的冻结快照独立创建。

## C1 双塔采集、拆除与新 JVM 恢复

**通过。** 独立 `towers` 种子存档的两个目标 `(1032,12,1036)`、`(1064,12,1036)` 起初都未记录 L0/L2 页。探针在进入后 23.792/23.798 秒核对该状态。当时数据库已有种子准备区的 228/28 页。PID 14600 创建红黄混凝土塔，t=43.402/43.409 两目标原版区块卸载。随后两目标 L0/L2 页都存在，全库 612/44 页，t=94.746 的固定机位正式原帧仍有双塔。

t=108.253 发出拆除黄塔命令，t=113.729/113.735 两区再次卸载，t=164.933 的同机位原帧只剩红塔。23:25:52 正常保存全部维度。新 JVM PID 5676 用 `restart.args` 直接重开同一存档，期间没有再次前往塔区。READY 后 0.274 秒，两个位置由 L2 宏瓦片接管，原版区块均未加载。重启后的 L0/L2 分别读到红混凝土与空气。正式恢复原帧 t=59.584 仍只有红塔，此进程于 23:27:00 保存全部维度。

同机位玩家坐标 `(1048.5,3,1272.5)`，眼高约 4.62，yaw 180°（重启后记为 −180°），pitch 0°。双塔原帧两个塔位的 7×7 RGB 中位数分别为 (210,118,119)、(239,219,146)。拆除后为 (209,117,118)、(180,193,190)，重启后为 (209,117,118)、(180,193,191)。原始证据为 `candidate-live/{live,cold}.stdout.log` 和 `candidate-live/screenshots/{candidate-live-double,candidate-live-single,candidate-live-cold-cold}.png`。

## C2 禁止采集与往返维度

**通过。** 关闭采集的独立副本从上述正常退出后的单红塔存档复制，由 PID 36316 打开。新地点 `(1320,−62,1288)` 在到访前、在场和离开后三次无目标 L0/L2 页，总量始终为 612/44 页。在场读到原版泥土，离开后该区块卸载且无远景几何。旧红塔在原观察位仍可见。

以玩家 `(1048.5,3,1272.5)`、yaw 180°、pitch 0° 切到末地再返主世界。末地记录 77 张连续原帧，回主世界 90 张，全部保存。末地序列前两张是加载界面，首张世界画面 `dim-frame-01-0002.png` 位于切换首个回调后 90.937 ms，RT 帧 6372。该帧未见塔形残影。在全部 75 张末地世界原帧中，旧塔区域相对两侧同高天空的 RGB 平均通道最大绝对差为 0.23（8 位通道）。末地 L0/L2 总页均为零。回到主世界后红塔重新出现，原版两塔区块仍未加载。回程正式同机位原帧 t=170.586。

原始证据为 `candidate-off/off-dimensions.stdout.log`、`candidate-off/{the_end,overworld}.csv` 和 `candidate-off/screenshots/` 下的 `candidate-off-saved.png`、`candidate-off-saved-after.png`、`dim-frame-01-0002.png`、`candidate-off-end.png`、`candidate-off-returned.png`。

## C3 移除可选模组后的近景 RT 与水

**通过。** 冻结 OSHACRA 对照 PID 23612 装 Voxy/Sodium，无模组 PID 30972 为独立冷启动，只装 Caustica、Fabric API 与截图探针。两次运行均启用 Vulkan RT 与 DLSS-RR 并正常保存退出。无模组实例类加载日志共 38,476 行，Voxy、Sodium 和 Caustica 的 VoxyWorldTerrain 实现类加载均为零，标准错误为空。

两次均在白天 6000 tick、近水眼位 `(−27708.5,67.62,36744.5)`、yaw −173.07°，分别以 pitch 39° 和 4° 拍摄。无模组的近水帧实际时间为 23:32:56、23:33:02，同机位仍有水面和阶梯海床，超出近景范围的建筑倒影随可选远地形移除而消失。东岸眼位 `(−27234.5,127.62,36316.5)`、yaw 90°、pitch 13°，无模组画面摄于 23:33:37。原始证据为 `{candidate-island,candidate-no-mods}/screenshots/{near-water,near-water-raised,horizon}.png`、各自 `island.stdout.log` 和 `candidate-no-mods/classload.log`。

## C4 近景与细分段的立面材质

**指定立面用例通过。** 两份独立冻结 OSHACRA 的取景眼位均为 `(−27680.5,123.62,36412.5)`、yaw −165.4034°、pitch −16.2315°、白天 6000 tick。视距 3 于 23:34:47 拍摄，视距 8 于 23:35:58 拍摄。三个检查点分别为桦树叶 `(−27657,164,36328)`、浅灰玻璃板 `(−27656,162,36328)`、黑混凝土 `(−27652,167,36329)`，在视距 3 的区段探针均报 `voxy-fine`，视距 8 均报 `native`。书架 `(−27671,126,36402)` 在两次均为原版近景。

两张原帧均保留白色阳台边沿、黑色窗框及可辨认的窗格和树叶。此前亮绿横条所在 x=955..1007、y=401..421 矩形中，阈值 G>120、G−R>18、G−B>18 命中率两次均为 0%。立面裁区 x=894..1523、y=330..679 的平均绝对通道差为 6.49/255，可见窗格轮廓与远近采样仍有差异。区段探针和这对原帧的结论仅覆盖本站位，4 格子单元的动态交接由 B 的逐帧用例取证。原图为 `{facade-v3,facade-v8}/screenshots/c4-facade.png`，相机与锚点日志为两实例的 `facade.stdout.log`。

## 光源回归与交接

补跑独立 256 区块路线 PID 33672。Voxy 256、原版 8、1920×1080、60 秒预热与 96 秒观察航线，固定点 `(−29120,166,36416)`、yaw −90°、pitch 4°，随后东移到 `(−29056,166,36416)` 再返回。探针确认以 `activeLights()` 为实际来源，前后 74 个样本均为零残留输入、零缺失。原位、东移停稳、返回停稳的真实与已发布发光面分别均为 9,524、9,683、9,633。原始文件为 `light-route/client.log`、`light-route/screenshots/mask-{observer,east,return}.png` 及独立诊断 JFR。该路线的 JFR 对 1,323 次主线程 request 记录 P95 0.067 ms，对 1,323 次 publish 记录 P95 0.363 ms。方法追踪用于功能诊断，不参与正式测帧。

23:39:42 最后一个实例保存全部维度并关闭 Voxy，客户端、夹具与批跑均已正常退出，显卡交回总控。复现入口为 `run-cases.ps1`，其 `processes.txt` 留有 C1–C4 七阶段 PID。补充光源路线入口为 `python -B light_route.py run`。

