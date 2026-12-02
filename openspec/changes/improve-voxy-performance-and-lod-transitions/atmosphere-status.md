# 大气画面检查点 · 2026-12-01

## 2026-12-02 主世界体积云首批实拍

**晴天固定机位开关对照通过。** `a097df5` 开启体积云后，两个仰视机位出现有缺口的低云底，云上俯视时有大片云面遮住红塔和平台。关闭后，两处仰视恢复开阔天空，俯视可见塔和平台。对照图四幅图的 1280×720 RGBA 像素均与对应原图一致。[云底和云顶开关对照图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/clouds-on-off-a097df5.png)

- **机位与配置。** 两趟分别复制同一份 C2 冻结存档的 94 个文件。实际眼位 X/Z 均为 `(1048.5, 1272.5)`。两处仰视眼高 97.62，偏航 / 俯仰分别为 −180° / −22°、90° / −10°。俯视眼高 266.62，偏航 / 俯仰为 −180° / 28°。两组的六次实际相机姿态逐项一致。两趟均验证了原生 Vulkan RT 1280×720、晴天和主世界时间锁 6000、手动 EV 0。使用 1 SPP、4 次反弹、10 FPS 截图上限。两份队列、配置文件和正式包哈希一致，渲染参数只切换 `caustica.rt.planarClouds`。[开云收据](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-on/result.json) · [关云收据](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-off/result.json)
- **画面差异。** 每组每机位取两张停稳图并对 RGB8 取均值。向北仰视、向西仰视、向北俯视的全图平均绝对差分别为 **12.079、8.993、33.338 / 255**。对应有 **59.96%、44.71%、66.25%** 的像素达到每通道平均绝对差 12 / 255。开云和关云组各自两张重复图的全图平均差均低于 0.08 / 255。[仰视开云原图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-on/screenshots/a097df5-clouds-on-under-north-a.png) · [仰视关云原图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-off/screenshots/a097df5-clouds-off-under-north-a.png) · [俯视开云原图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-on/screenshots/a097df5-clouds-on-above-north-a.png) · [俯视关云原图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-off/screenshots/a097df5-clouds-off-above-north-a.png)
- **存盘与交班。** C/B 完成存盘并明确释放后启动本批。开云于 01:00:17 保存全部维度、01:00:19 退出。关云于 01:01:10 保存全部维度、01:01:12 退出。两趟退出码均为 0，12 张原 PNG 的完整性和尺寸检查通过，原存档的 94 个文件哈希复核一致。启动前目录用量为 195,780,984,452 字节，合计预留 650,000,000 字节。测试输出含对照图共 **146,694,543 字节**，低于 300 MB。GPU 已于北京时间 **01:01:12** 交还。[开云日志](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-on/client.stdout.log) · [关云日志](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds/a097df5-clouds-off/client.stdout.log)

体积云剩余晴雨与雷暴、穿云、动态稳定性、独立云影和 GPU 帧耗。主世界空气雾与低太阳光柱仍待各自场景。末地空气雾读数对应末地固定机位。

## 2026-12-02 性能计时期间暂停

00:31（北京时间），D 已保存退出并释放 GPU。A 的短前台探针和通过后的单趟正式计时优先。大气组上一批三个客户端均已退出，原图、对照图、日志和三份测试存档已归档。A 本批明确退出前，大气组暂停客户端、编译、批量渲染和重算。退出后恢复离线工作，下一次实拍随总控排期。[D 的退出记录](rt-regression-status.md) · [C2 对照图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/end-sky-342a531-vs-a097df5.png)

### 主世界首批复现

GPU 顺序为 A 的当前短探针及正式批、D 的追加 RR 逆向窄岸、C/B 的追加高楼慢速，随后是大气组。以 C/B 保存退出且明确释放为本批入口。新批上限为 300,000,000 字节，启动前复核在途总量与 `game` 十进制 200 GB 上限。[A 的正式计时记录](formal-status.md) · [D 的逆岸接力](rt-regression-status.md) · [C/B 的高楼接力](voxy-regression-status.md)

首选 `a097df5` 的主世界体积云开关对照。以已归档的 C2 小存档为只读源，独立工作副本固定 X/Z 为 `(1048.5, 1272.5)`，锁定晴天和主世界 6000。原版 26.2 主世界云高是 192.33 格，当前晴天低云从约 184.33 格至 230.33 格。计划在脚位 Y=96 从偏航 −180°、俯仰 −22° 拍仰视全景，在 Y=265 用相同 X/Z、偏航 −180°、俯仰 28° 拍上方俯视。另存 Y=96、偏航 90°、俯仰 −10° 的开阔视角。三个机位都在开、关两组复用。

两组均锁定手动 EV 0、原生 1280×720、1 SPP、4 次反弹，关闭空气雾、体积光、景深与帧生成，云风速固定为 0，默认中等质量、两层、采样预算 24。只切换 `caustica.rt.planarClouds`，保存实测眼位、配置、原图、包哈希和退出凭据。根据同一区域对照确认云层覆盖和云上俯视，再核对原图的完整性。主世界空气雾、低太阳光柱和三项 GPU 帧耗另需各自场景；末地雾的读数只对应前一批末地机位。

00:40:58，A 的 128 档候选已退出，计时批已交还 GPU。大气组随后复用 C2 启动器核对两份队列。C/B 报告退出后，本批在主工作区顺序执行下列两条命令。产物位于 `D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-overworld-clouds`。各趟使用独立名称保护已有存档和截图。[启动器](../../../build/atmosphere-c2-tools/run_c2.py) · [A 的计时与退出记录](formal-status.md)

```powershell
python -B build/atmosphere-c2-tools/run_c2.py a097df5-clouds-on
python -B build/atmosphere-c2-tools/run_c2.py a097df5-clouds-off
```

末地纹理的静态核对留下两处待验证。着色器先用 `40/255` 乘原始纹理，再转线性 RGB，满白纹素在这一步的线性值约为 0.0212。RR 重建之后才经过手动曝光、AgX 和 SDR 8-bit 输出，暗部量化可能压低细节。末地纹理在每面 16 次重复，现有 RR 输入为 427×240，子像素细节也可能在重建中变平。后续用同一画面位置对比线性缓冲和 SDR，或用更高分辨率的原生对照确认主因。[天空纹理取样](../../../shaders/world/world.rmiss.slang#L352) · [RR 与显示顺序](../../../src/main/java/dev/comfyfluffy/caustica/rt/RtComposite.java#L1145) · [SDR 输出](../../../shaders/display/display.comp#L495)

## 2026-12-02 C2 首批实机复拍

**末地进出和天空类型切换通过。末地空气雾的远近差异可测。** 三趟均保存主世界、下界和末地后退出，最后一趟于北京时间 **00:23:27** 退出，GPU 已释放给接续批次。

### 末地首帧、地平线、仰视与返回主世界

- 两版分别从同一份关闭了采集的 C2 存档复制 94 个文件，合计 18,838,908 字节。各趟逐文件核对输入和原目录退出前后的 SHA-256。原脚位为 `(1048.5, 3, 1272.5)`，实拍眼位为 `(1048.5, 4.619999885559082, 1272.5)`，平视偏航 −180°、俯仰 0°。两版均实走 Vulkan RT、DLSS-RR 427×240 → 854×480，4 SPP、4 次反弹、手动 EV 0、视距 3、关闭云和帧生成。本批两个包同设 10 FPS 上限以限定截图体积。主世界用晴天并锁定 6000，冻结天气和时间变化。[存档文件收据](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/c2-frozen-world.json) · [同机位队列](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/queue.txt)
- **进末地。** 两版都记录到加载图 `#0000` 和首张实际世界帧 `#0001`，首张末地世界帧的 RT 序号均为 86。旧版出现蓝天和灰白地平线，候选首帧已为暗紫色，停稳后没有灰白带。首帧上方选区平均 8-bit RGB 从约 (106.51, 142.39, 164.90) 变为 (16.00, 12.00, 21.04)，地平线选区从 (175.97, 183.96, 176.49) 变为 (16.00, 12.00, 20.09)。对照图两侧的 854×480 RGBA 像素与原图逐像素相同。[版本对照图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/end-sky-342a531-vs-a097df5.png) · [342a531 原图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/342a531-fog-on/screenshots/dim-frame-01-0001.png) · [a097df5 原图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/screenshots/dim-frame-01-0001.png)
- **停稳和仰视。** 在偏航 135°、俯仰 −15° 的斜向机位，以及偏航 −180°、俯仰 −75° 的仰视机位，候选仍显示暗紫色天空。手动 EV 0 下，天空纹理很淡，岛屿背光侧接近黑色。关闭空气雾后，平视天空的上方选区均值约为 (17, 13, 24)，该选区的亮度分布仍几乎平坦。纹理辨识度、全六面接缝与地表亮度待进一步验收。[平视停稳](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/screenshots/a097df5-fog-on-end-steady.png) · [斜视](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/screenshots/a097df5-fog-on-end-diagonal.png) · [仰视](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/screenshots/a097df5-fog-on-end-up.png) · [关闭雾的平视原图](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-off/screenshots/a097df5-fog-off-end-steady.png)
- **返回主世界。** 旧包 RT 294 和候选 RT 292 均为返回后的首张实际世界帧，同一上方选区的平均 RGB 为 (113.95, 147.02, 168.86) 和 (113.95, 147.02, 168.87)。候选停稳后仍为晴天蓝天。两个包进、出方向各保存 31 张连续原图。加载画面到首张世界帧的本次取样间隔为旧包 118.860 / 107.762 ms，候选 126.849 / 122.163 ms，使用截图探针和 10 FPS 上限。[旧版返回首帧](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/342a531-fog-on/screenshots/dim-frame-02-0001.png) · [候选返回首帧](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/screenshots/dim-frame-02-0001.png) · [候选返回停稳](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/screenshots/a097df5-fog-on-overworld-returned.png)

### 末地空气雾

用两块距视点约 16 和 41 格的海晶灯标记，从同一 C2 机位比较旧版开启空气雾、候选开启空气雾、候选关闭空气雾各两张停稳原图。截图左上角为坐标原点，近面板取 `(343, 198)–(414, 268)`，远面板取 `(440, 210)–(511, 265)`，右和下边界不含。对两张图的 RGB8 加权亮度分别取均值。

- 旧版开启雾时近、远亮度为 **227.88 和 229.63**，候选开启雾时为 **179.57 和 188.74**。版本间同时改变了末地的日月直射和天空照明。
- 同一候选关闭雾时近、远亮度为 **180.26 和 190.47**。候选开启雾后分别下降 **0.69 和 1.73 / 255**。两张独立截图均为远标记降幅较大。[旧版开雾](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/342a531-fog-on/screenshots/342a531-fog-on-end-fog-a.png) · [候选开雾](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/screenshots/a097df5-fog-on-end-fog-a.png) · [候选关雾](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-off/screenshots/a097df5-fog-off-end-fog-a.png)

### 包、存盘与容量

- `D:/biancheng/game/Caustica-test-outputs/integration/caustica-342a531.jar` 的 SHA-256 为 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。`D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar` 的 SHA-256 为 `8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec`。每趟实际安装包的启动和退出校验一致，归档 C2 实例保留原包、原存档和原图。[旧版开雾收据](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/342a531-fog-on/result.json) · [候选开雾收据](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/result.json) · [候选关雾收据](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-off/result.json)
- 旧版开雾于 00:22:14 保存、00:22:16 退出，候选开雾于 00:20:58 保存、00:20:59 退出，候选关雾于 00:23:25 保存、00:23:27 退出。三个 JVM 的退出码均为 0，142 张原 PNG 全部通过完整性和尺寸检查。运行前 game 目录用量为 193,296,065,759 字节，在途预留合计 3.95 GB，包含本批 400 MB。本批产物约 240.41 MB。[旧版客户端日志](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/342a531-fog-on/client.stdout.log) · [候选开雾日志](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-on/client.stdout.log) · [候选关雾日志](D:/biancheng/game/Caustica-test-outputs/atmosphere-a097df5-c2/a097df5-fog-off/client.stdout.log)

### 主世界体积效果待验

- **体积云。** 末地批结束后，已追加本页首段的晴天云下仰视与云上遮挡实拍。雨雷天气、穿层、动态云边缘、云影和 GPU 耗时待测。
- **体积雾。** 本轮测了末地介质和回主世界后的晴天外观。主世界近远遮挡、日夜、晴雨雷和水下切换的实拍组及 GPU 耗时待测。
- **体积光。** 低太阳的有遮挡、无遮挡、封缝及移动场景待测，需记录光柱稳定性和 GPU 耗时。
- **末地后续。** 待测主岛地表、原生 1080p、天空纹理辨识度、六面连续性、反射与折射、闪光事件和资源包重载。

## 2026-12-02 正式安装候选 a097df5

**可独立安装的 Windows x64 Fabric 客户端模组包**位于 `D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar`，21,499,756 字节，SHA-256 为 `8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec`。包内声明 Caustica 0.5、Minecraft 26.2、Java ≥25 和 Fabric Loader ≥0.19.3，依赖 Fabric API。一次只装一个 Caustica 版本。[下载候选 JAR](D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar) · [正式构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-a097df5.log)

- **源码与构建。** 实际 HEAD 为 `a097df54185462bb7d21ec32f170cf792cf89daa`，开跑前核过源码、着色器、资源和构建输入。复用主库 Gradle 缓存、既有集成输出、JDK 25.0.2、Vulkan 与 DLSS SDK，运行集成入口的离线标准 `build`。耗时 1 分 25 秒，12 个可执行任务中 9 个本次执行、3 个为最新。具名候选与 `D:/biancheng/game/Caustica-test-outputs/integration/gradle-build/libs/caustica-0.5.jar` 逐字节相同。[Gradle 输出](D:/biancheng/game/Caustica-test-outputs/integration/gradle-build/libs/caustica-0.5.jar)
- **JUnit。** 本次执行 `:test`，25 个 XML 测试套件合计 106 项通过，失败、错误、跳过均为 0。[JUnit 报告](D:/biancheng/game/Caustica-test-outputs/integration/gradle-build/reports/tests/test/index.html)
- **JAR 完整性。** 全量解压 CRC 校验 382/382 通过，含 358 个文件和 24 个目录，条目名唯一。包内有 22 个 SPIR-V 模块、3 个 Windows 原生 DLL、Fabric 元数据声明的 2 个嵌套依赖 JAR。中英文资源与提交内容一致。旧 `caustica-342a531.jar` 校验仍为 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。
- **包内变化。** 相对 `342a531` 增大 8,969 字节，条目名无增删，15 个条目内容有变化。两份语言资源为 `en_us`、`zh_cn`；五个类为 `RtComposite`、其三个嵌套类 `CelestialUv`、`PushSlot`、`SkyPush` 以及 `RtPipeline`；八个 SPIR-V 为 `shadow.rmiss`、`world.rahit`、`world.rchit`、`world.rgen`、`world.rmiss`、`world_guide.rmiss`、`world_primary.rgen`、`world_ser.rgen`。着色器源码差异集中于 `world_common.slang`、`world.rgen.slang` 和 `world.rmiss.slang`；各模块按字节统计，未据此推断帧耗。
- **OpenSpec。** `openspec validate --all --strict --no-interactive` 为 3/3 通过，包括本变更、`voxy-distant-terrain` 和 `vulkan-pipeline-construction`。
- **容量与交班。** 正式预检计入隐藏文件和 Git 对象，跳过重解析点，193,170,525,694 字节已用，余 6,829,474,306。包括构建批 1.2 GB 在内的 5.8 GB 预留可容纳。构建后复核为 193,191,902,223 字节，余 6,808,097,777，两次扫描错误均为 0。全目录净增 21,376,529 字节，包含同时进行的其它工作。编译 CPU 已交还，随后完成上文的末地首批复拍。

## 2026-12-01 源码与轻量验证

首批修补末地天空。在 `342a531` 的末地首张世界帧里，画面上方为蓝天、地平线为灰白色，左下角同时出现进入末地的进度提示。旧 C2 验收检查的是切换后旧塔是否消失。本次在集成工作区 `20f3eed` 上修改源码并通过轻量离线验证，候选实拍和帧耗待测。[旧包末地原帧](D:/biancheng/game/Caustica-test-outputs/compat-342a531/candidate-off/screenshots/dim-frame-01-0001.png) · [原 C2 记录](evidence/compat-342a531/result.md)

## 四项效果与设置

- **体积云已存在。** 设置页「云层与云影」通过 `RtComposite.recordFrame` 写入位 9、质量、层数、预算、覆盖率、密度和风速。天空 miss 步进到云层远界；Pass A 在相机射线命中地物时只步进至命中点。低云、高云均有厚度和随高度变化的密度，地表定向照明另取云影透射率。晴天基础厚度分别为 46 和 18 格，雨雷增加厚度和覆盖率。本批使末地停用这条云及云影路径，并纠正中英文菜单里的「平面云」和「视线不再做体积步进」。沿用旧配置键 `composite.planar-clouds`。默认开启，质量中、两层、预算 24、覆盖率/密度/风速均为 1。默认预算下低云 8 步，高云 6 步。[云体采样](../../../shaders/world/cloud_volume.slang) · [地物前的云](../../../shaders/world/world_primary.rgen.slang) · [设置默认值](../../../src/main/java/dev/comfyfluffy/caustica/CausticaConfig.java)
- **体积雾已存在。** 「雾气与体积光 → 空气体积雾」控制位 6。Pass A 与 Pass B 在相应空气段使用按高度指数衰减的解析积分，基准海拔 64 格，每段积分上限 512 格。主世界密度按基础系数、强度、天气、太阳高度组合；默认基础与强度各 1，降雨和雷暴倍率参数各 1.5，低太阳参数 1、正午 0.18。末地改用当前环境探针的雾色和中性的天气、时段系数 1，仍受开关、基础密度和强度控制。[密度组装](../../../src/main/java/dev/comfyfluffy/caustica/rt/RtComposite.java) · [空气积分](../../../shaders/world/air_volume.slang)
- **体积光已存在。** 「体积光」默认开启，吸收默认 1。Pass A 在空气中沿相机射线前 96 格内按四段估算太阳或月亮的散射，向光源查询地形遮挡，并乘云影透射率。后续间接射线的空气积分不重复取这四条光柱射线。雾和光柱可独立开关，光柱密度按雨雷和时段缩放。本批在末地关闭日月光柱、日月直射及其地表/粒子/透射叶片阴影查询，保留方块发光与环境照明。[相机段](../../../shaders/world/world_primary.rgen.slang) · [间接段、表面与粒子直射](../../../shaders/world/world.rgen.slang)
- **末地原先缺少专属 RT 天空。** 原版 26.2 的末地维度类型为 `Skybox.END`。现在按每帧实际维度类型选择天空，也适用于声明相同天空盒的数据包维度。RT miss 在 set 0 binding 10 读取游戏资源管理器提供的 `textures/environment/end_sky.png`。方向映射复用原版六面朝向、每面 16 次平铺和 40/255 着色，再转线性 RGB。主视线、反射、折射和漫反射逃逸光线共用这一路径；主世界继续从 binding 9 取日月图集。末地随维度自动启用。下界使用 `Skybox.NONE`，本批只补 `END` 分支。末地天空闪光事件仍待补。[纹理绑定与维度选择](../../../src/main/java/dev/comfyfluffy/caustica/rt/RtComposite.java) · [描述符布局](../../../src/main/java/dev/comfyfluffy/caustica/rt/pipeline/RtPipeline.java) · [天空着色](../../../shaders/world/world.rmiss.slang)

## 离线证据

- JDK 25.0.2 针对本地 Minecraft 26.2 与现有依赖编译 `RtComposite`、`RtPipeline` 及所需源码成功。使用项目 Slang 的 `spirv_1_5`、列主序、调试信息和警告策略编译 `world.rmiss`、`world_primary.rgen`、`world.rgen`、`world_ser.rgen`，四份均通过 `spirv-val --target-env vulkan1.2`。中英文语言文件各保留原来的 133 个键。
- 以本地游戏类 `SkyRenderer.buildEndSky` 的原版四个顶点、UV 和六个正向旋转作为参照。在 CPU 执行生产 Slang 的逆映射，每面取 33 × 33 个面内方向，共 6,534 个；UV 最大绝对误差 0.000001156。另核对了实际资源为 128 × 128，编译后的天空着色器确有 set 0 的 binding 9 和 10。离线检查覆盖投影方向和绑定编号，画面亮度、接缝、材质包热重载及 GPU 描述符写入须实机确认。[可重跑的本机 CPU 检查](../../../build/atmosphere-end-offline-01/check_uv.py)
- 写前递归计入隐藏文件与 Git 对象，`D:/biancheng/game` 为 193,108,955,565 字节。离线目录 `build/atmosphere-end-offline-01` 共 3,883,935 字节，连同本批源码与记录低于 4 MB，预算为十进制 250 MB。编译只输出到独立目录。正式 JAR 前后 SHA-256 均为 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。本批未启动客户端、打包或编码视频。

## 待实机验收的机位

待总控另分显卡时段。新候选使用独立包名和测试实例。主世界用冻结 OSHACRA，先用原生 1920×1080、1 SPP、4 次反弹、手动 EV 0、关闭景深和帧生成。固定时刻和视角，开关对照一次只改一个参数。随后同姿态验证 RR，记录实际渲染与显示分辨率。下列坐标标明眼位或传送脚位。

1. **云层厚度与遮挡。** 高楼路线起点眼位 `(-27680.5, 123.62, 36351.5)`，yaw −144.4623°、pitch −33.8792°。晴天 6000，固定风速 0，开关体积云，再从同一 X/Z 升至低云底、中段和上方，用环境的 `CLOUD_HEIGHT` 定位。晴天基底为该高度减 8 格，向上延伸 46 格。向下看楼顶应能看到楼顶前的云，云顶上应能看到云盖；增加雨、雷后分别拍摄。[既有高楼机位](evidence/visuals/342a531-tower-video.md)
2. **空气雾与天气。** 东岸眼位 `(-27416.5, 93.62, 36316.5)`，yaw 90°、pitch 19°。关闭体积光与云，先在晴天 6000 切换空气雾，再固定雾开依次比较清晨 0、正午 6000、正午雨和雷暴，等天气过渡稳定。比较近岸与远岸对比度，近景应仍可辨，远岸的雾随天气和时段参数变化。[东岸来源](pause-2026-12-01.md)
3. **光柱与遮挡。** 单独的平坦测试档，传送脚位 `(0.5, 80, 0.5)`，yaw −90°、pitch 0°，晴天 0。为使遮挡可复现，在东侧 x=12 建一面横跨 z=−10…10、y=76…90 的不透光墙，中央留 z=−1…1 的贯通竖缝。锁定曝光并关闭云。以同机位切换体积光，再封住缝隙复测；验收空气中的明暗差能随竖缝和光源方向改变。若低太阳实际方向偏离墙，在记录太阳方向后调整墙与相机的共同朝向。此处是拟建机位。
4. **末地及返回主世界。** 复用旧 C2 测试档的传送脚位 `(1048.5, 3, 1272.5)`、yaw 180°、pitch 0°。先复拍旧蓝天方向，再扫过四个方位、天顶和脚下的虚空。须看到暗紫纹理，检查面交界和俯仰时纹理连续性；在末地切换日夜与云光开关，核对天空及地表均无主世界日月贡献。另在末地主岛脚位 `(0.5, 128, 0.5)` 俯视岛面，核对固定曝光下地表可辨性；用玻璃或反射面复测间接路径。返回主世界同坐标，检查首个世界帧及停稳帧，并分别在两维度重载资源包。旧包原帧仅证明修改前的表现。[原传送记录](D:/biancheng/game/Caustica-test-outputs/compat-342a531/candidate-off/off-dimensions.stdout.log)
