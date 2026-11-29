# c8acd08 原生时域历史切换复核

实测包源提交 `c8acd08`，基线为锁包 `02c929e`，诊断 JAR SHA-256 为 `050ec2cafd05122ae999ea2e5a49da763b6c7298335a74d01a4a1ac64e5ded8b`。相对锁包只替换 `RtComposite.class`。三个有效客户端均用这同一份包，未启用性能统计器。原始目录为 `D:/biancheng/game/Caustica-test-outputs/native-temporal-c8acd08`。主世界塔档从通过 C1–C4 的 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/65ba/build/voxy-compat/final-c1-c4/candidate-off` 独立复制。固定玩家坐标 (1048.5,3.0,1272.5)、yaw 180°、pitch 0°、1920×1080、1 SPP、手动 EV 0。原生段关闭 RR、景深和 FG。

## 开启确证

`dimension-short/launch.args` 与 `camera-rr-short/transition-on.args` 均有 `-Dcaustica.rt.nativeTemporalDiagnostic=true`。相机探针按 JVM 运行时属性为截图写入 `native-on-` 前缀。PID 55356 正常退出后，PID 50076 用 `camera-rr-short/restart-control.args` 启动，唯一诊断开关为 `false`，帧名为 `native-off-`。两个 JVM 各保存 36 张成功 RT 合成原帧，再正常存盘退出。B 同包、同机位 1 SPP 静止窗区的帧间亮度平均绝对差由 19.03 降至 4.39，停转初段略软，约半秒收敛。B 原始统计为 `D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/native-temporal-diagnostic/temporal-measurements.json`。

## 首帧与残影

- 主世界 → 末地。前两张 PNG 为加载画面，首张世界图为 `dimension-short/screenshots/dim-frame-01-0002.png`，RT 569，距首回调 33.4 ms。红塔选区 x=904..920、y=483..512 中，切换前有 492/510 个红色像素，末地首张为零，区域相对两边天空的最大通道均值绝对差为 0.07/255。首帧未见旧红塔。
- 末地 → 主世界。前三张为加载画面，首张世界图 `dimension-short/screenshots/dim-frame-02-0003.png`，RT 1164，距首回调 41.1 ms。和切换前末地停稳图整帧不相同，未见旧维度地形轮廓。主世界塔随后按当前驻留恢复，返程停稳图相同红塔选区为 483/510。两序列连续落盘 159、176 张 PNG。
- 第一人称 → 第三人称背视 → 第三人称前视 → 第一人称。每个切换保留旧帧和六张连续的成功 RT 帧。探针在渲染开始设置相机选项，实际眼位下一张才更新，所以三个真正换眼位的首帧均为 `after-1.png`。开启组 RT 932、1176、1420，关闭后新 JVM 的对照为 930、1174、1418。前视首帧的旧塔选区红色像素为 0，两组同区域平均 RGB 一致。回第一人称后，先前人物所在选区两组色差小于 0.01/255，均未见遗留人物轮廓。背视的首帧保留当前世界原本可见的红塔和新的第三人称人物，与关闭组一致。
- 原生 → RR → 原生。开启组的第一张 RR 图为 `native-on-rr-on-after-0.png`（RT 1663），日志确认创建 960×540 → 1920×1080 的 RR 特性。第一张回到原生图为 `native-on-rr-off-after-0.png`（RT 1901），与关闭组的对应 RT 1891 相比，红塔区域 8 位 RGB 平均值每通道最大差 0.75，红色像素两组均为 469/510。画面未见 RR 历史留下重影。两组 RR 均真实初始化，日志无 RR 或合成执行失败。

以上相机原图均在 `camera-rr-short/screenshots/` 内，保留前帧的文件后缀为 `before.png`。逐项实际帧号、相机位置、RR 状态、ROI 数据和原帧绝对路径见 `live-transition-result.json`。渲染成功由只读测试探针挂在 `VanillaRenderController.markRtCompositeResult(true)` 确认。首次探针构建的共享状态误放在 Mixin 包，触发取证探针加载失败，失败日志为 `camera-rr-short/initial-probe-failure.client.log`。该次未纳入结论，随后只修取证探针并重拍，产品 JAR 始终相同。

## 复现、边界与成本

维度实例队列为 `queues/dimension-short.txt`，相机与 RR 的固定机位队列为 `queues/camera-rr-short.txt`。实际相机选项与 RR 设置由测试探针在同一 JVM 内切换，源码留在 `transition-probe/`，使用 `build_transition_probe.py` 独立编译。有效三次运行均正常存盘，最后一次为 23:42:15。

仅在原生同尺寸、RR 配置关闭、景深与调试画面关闭、当前帧有新相机数据时尝试复用历史。旧历史必须来自相邻成功帧的同一世界、同一相机类型和实体。单帧位置跳变超过 4 格或视轴变化超过 45°时拒绝历史。这组短用例验证了上述固定相机切换和维度驻留，快速飞行、方块编辑或所有反射类型不在本回归覆盖内。B 的短时软化仍需作为默认路径的画像记录。

复用已有显示计算、深度和两个 RGBA16F 历史图。1080p 的两图合计约 31.6 MiB，启用前后均已分配。完全接纳历史的像素逻辑上最多多读 4 个 RG16F 运动向量、4 个 RGBA16F 历史像素、5 个 RGBA16F 当前邻域像素，未计缓存和编译优化时为 88 字节/像素。拒绝时跳过后续读取。没有额外 pass 或历史写入，GPU 时间和实际带宽成本未在本功能时段测量。

