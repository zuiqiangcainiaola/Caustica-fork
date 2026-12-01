# 大气画面检查点 · 2026-12-01

## 2026-12-02 正式安装候选 a097df5

**可独立安装的 Windows x64 Fabric 客户端模组包**位于 `D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar`，21,499,756 字节，SHA-256 为 `8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec`。包内声明 Caustica 0.5、Minecraft 26.2、Java ≥25 和 Fabric Loader ≥0.19.3，依赖 Fabric API。一次只装一个 Caustica 版本。[下载候选 JAR](D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar) · [正式构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-a097df5.log)

- **源码与构建。** 实际 HEAD 为 `a097df54185462bb7d21ec32f170cf792cf89daa`，开跑前核过源码、着色器、资源和构建输入。复用主库 Gradle 缓存、既有集成输出、JDK 25.0.2、Vulkan 与 DLSS SDK，运行集成入口的离线标准 `build`。耗时 1 分 25 秒，12 个可执行任务中 9 个本次执行、3 个为最新。具名候选与 `D:/biancheng/game/Caustica-test-outputs/integration/gradle-build/libs/caustica-0.5.jar` 逐字节相同。[Gradle 输出](D:/biancheng/game/Caustica-test-outputs/integration/gradle-build/libs/caustica-0.5.jar)
- **JUnit。** 本次执行 `:test`，25 个 XML 测试套件合计 106 项通过，失败、错误、跳过均为 0。[JUnit 报告](D:/biancheng/game/Caustica-test-outputs/integration/gradle-build/reports/tests/test/index.html)
- **JAR 完整性。** 全量解压 CRC 校验 382/382 通过，含 358 个文件和 24 个目录，条目名唯一。包内有 22 个 SPIR-V 模块、3 个 Windows 原生 DLL、Fabric 元数据声明的 2 个嵌套依赖 JAR。中英文资源与提交内容一致。旧 `caustica-342a531.jar` 校验仍为 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。
- **包内变化。** 相对 `342a531` 增大 8,969 字节，条目名无增删，15 个条目内容有变化。两份语言资源为 `en_us`、`zh_cn`；五个类为 `RtComposite`、其三个嵌套类 `CelestialUv`、`PushSlot`、`SkyPush` 以及 `RtPipeline`；八个 SPIR-V 为 `shadow.rmiss`、`world.rahit`、`world.rchit`、`world.rgen`、`world.rmiss`、`world_guide.rmiss`、`world_primary.rgen`、`world_ser.rgen`。着色器源码差异集中于 `world_common.slang`、`world.rgen.slang` 和 `world.rmiss.slang`；各模块按字节统计，未据此推断帧耗。
- **OpenSpec。** `openspec validate --all --strict --no-interactive` 为 3/3 通过，包括本变更、`voxy-distant-terrain` 和 `vulkan-pipeline-construction`。
- **容量与交班。** 正式预检计入隐藏文件和 Git 对象，跳过重解析点，193,170,525,694 字节已用，余 6,829,474,306；包括本批 1.2 GB 在内的 5.8 GB 预留可容纳。构建后复核为 193,191,902,223 字节，余 6,808,097,777，两次扫描错误均为 0。全目录净增 21,376,529 字节，包含同时进行的其它工作。编译 CPU 已交还；候选待总控放行 GPU 后按下列机位做末地、体积云、雾和光的实机对照。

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
