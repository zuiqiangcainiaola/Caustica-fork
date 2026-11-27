# 2026-11-27 晚间暂停交接

用户再次暂停，已取消下一轮显卡排程。最后运行的 D 组原生客户端于上海时间 19:44:28 保存全部维度，19:44:29 关闭 Voxy。A–E 开发工作树均在 `D:/biancheng/game/Caustica-test-outputs/worktrees/`，现有原帧、日志、夹具和候选包留在 game 目录。上一轮交接见 [11 月 27 日凌晨记录](pause-2026-11-27.md)。

## 本地候选

本地分支为 `codex/voxy-integration`。产品提交 `cbe2cce` 合入对回程细网格发布顺序的修复，并从当前帧的 TLAS 中省去已由宏面完全覆盖的细网格。离线 Gradle 构建成功，105 项 JUnit、375 项 ZIP CRC 和 OpenSpec 严格校验 3 项通过。留存 JAR 为 21,473,744 字节，与 Gradle 产物逐字节一致。该包还需实机复拍。[阶段 JAR](D:/biancheng/game/Caustica-test-outputs/integration/caustica-cbe2cce.jar) · [构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-cbe2cce.log)

## 已保存成果和恢复点

- **A 性能，`e7b5fc5`。** `6dabc1b` 256 档飞行 96 秒，P95 11.055 ms、P99 12.353 ms，超过 50 ms 为 0。首次基线在飞行中恢复窗口并出现一次失败呈现，整程配对无效；两版起飞前后指定地标均驻留。独立基线复测实例已预装。恢复后先测新基线，再跑局部灯表、天空与共同对照包。[配对及原始实例索引](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/ordinary-6dabc1b-comparison.json)
- **B 画面，`6b21dd6`。** `6dabc1b` 在原生和 DLSS-RR 的实机同机位、同相位图中恢复高楼窗带。RR 回程定位到普通细网格抢占已发布宏面的竞态，修复已进 `cbe2cce`，两种模式的候选实例已预装且未启动。恢复后用原路线复拍，检查原生屋顶开口、实际 TLAS 提交和后续层级路线。[同机位、连续帧与复现参数](evidence/visuals/6dabc1b-windows.md)
- **C 存档和兼容，`ea4f1c7`。** 已在固定机位采得 `1c21512` 第 144 代的 10,644 条灯记录。全局抽样直接命中率 55.37%，离线选中记录逐位相同，诊断包等待 GPU 对照。最终候选的双塔、重启、关闭采集、跨维度和移除模组仍待检测。[灯表及诊断文件](D:/biancheng/game/Caustica-test-outputs/global-alias-column)
- **D 水岸和光追，`c90a28d`。** `6dabc1b` 原生和 RR 各取得三个东岸机位的六条读数。连续水点 `(-27413,62,36316)` 均为 Y=62.8889。窄岸点 `(-27504,62,36316)` 的正视、斜视均读到 L2 实心顶 Y=64，近端为 L1 水面 Y=62.8889。三种机位的两套原图已落盘，暂停时原生近端的独立逐帧驻留采集尚未开始。完整移动及光追回归需随统一候选验收。[原生日志](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/session-shore1.log) · [RR 日志](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-rr/session-shore1.log)
- **E 远景轮廓，`f094fe1`。** 绊线导致的立面误差已有独立候选，尚未合入。原生 F985→F986 屋顶开口定位为 `(-27630,173,36326)` 的浅灰玻璃板，跨过归属阈值时由细网格切到宏网格。对应冻结瓦片及两处水岸已导出，屋顶尚无产品改动。恢复后从该玻璃板与宏面比对继续。[独立凹窗诊断文件](D:/biancheng/game/Caustica-test-outputs/macro-windows)

正式三档性能、冷启动和长跑，以及同一最终 JAR 的完整画面和既有功能结果均待验收。所有远端仍由用户决定。
