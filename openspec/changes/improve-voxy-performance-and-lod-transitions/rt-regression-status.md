# D1/D2 岸线、遮挡与光追回归

## 暂停与恢复条件

2026-12-02，D 已存盘退出并释放 GPU。A 的短前台探针及其通过后的单趟正式计时优先。A 本批明确退出前，D 暂停客户端、编译、编码、批量渲染和重算，只做轻量源码分析及文档整理。收到 A 本批退出确认后恢复离线准备，下一次 D 实拍按总控 GPU 排期执行。

总控已排定 A 本批明确完成并释放 GPU 后，D 独占跑一条 `a097df5` RR 逆向窄岸短线，全批新增不超过 400 MB。沿用已准备的窄岸镜头和探针，保留去、回程实际发布、相邻捕获帧及原速片段。达到字节上限、任一切点缺原帧或路线未走完，均按实况写入验收记录。

## 最新实机结果与显卡交接

**2026-12-02，无 Voxy 原生旧内 4° 精确机位通过。D 已释放 GPU，A 的短前台探针可接手。** 本批只启动一趟客户端。00:27:56 首次截图即命中目标，未触发补拍。00:27:59 开始正常退出，00:28:00 三维度保存完成，启动器退出码 0；已完成本批编码，复核 Java、javaw、FFmpeg 均已退出。[客户端日志](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/1c73570/off-native/session-a097df5-inner1.log) · [真实姿态收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/1c73570/off-native/inner-reflection-context-off-a097df5-inner1.pose.json)

- **机位与画面。** 冻结 OSHACRA，1920×1080 原生光追，无 Voxy/Sodium，时间 6000。实拍眼位 `(-27832.5, 67.6199998856, 36504.5)`，yaw −136.89°、pitch 4°，太阳角 0°。与 `d97a729` 精确同位图相比，两岸台阶、右岸树干、中央桥洞和水中暗部位置对应，两图均无目标远楼窗列。此项补齐旧内环境负对照，39° 与 RR 须另取新包证据。[前后对照](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/a097df5-off-inner/exact-inner-4deg-pair.jpg) · [1920×1080 原图](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/1c73570/off-native/screenshots/inner-reflection-context-off-a097df5-inner1.png)
- **录像。** 从同一客户端主渲染目标取 12 张带单调时间戳的原始帧，12 次眼位和角度一致。原时长 1.415617 秒，成片 1.417 秒，5 个位置解码校验通过。这段记录固定机位，窄岸逆向移动仍待实拍。[MP4](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/1c73570/off-native/inner-reflection-context-off-a097df5-inner1-clip-part0.mp4) · [逐帧 TSV](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/1c73570/off-native/inner-reflection-context-off-a097df5-inner1-clip.tsv) · [解码核对](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/1c73570/off-native/inner-reflection-context-off-a097df5-inner1-clip-part0.video-check.json)
- **容量。** 复用了原产品槽为空的 `1c73570/off-native`，运行前重新核对全部 814 个冻结文件。实例与本次独立结果目录完成后共 433,455,538 字节，相对准备前的 330,216,690 字节净增 **103,238,848 字节**。另有少量 D 工作树源码和此状态页，均在 400 MB 批额内。已存盘的现状及候选 JAR 保留在该实例，原始冻结快照可经输入收据定位。

**接续。** 新包 RR 的近墙、连续水与窄岸逆向实际交界，以及有模组的旧内外离屏楼影、低太阳正逆向投影仍待实机。窄岸短线过历史返程端点再走 16 格并停 80 tick，沿用两组共 12 个观测点，按同一位置两侧相邻原帧和真实发布来源判读。D1、D2 继续开放。

## 已完成的离线验证与开跑入口

2026-12-02，A 已于北京时间 00:18:56 退出，采样器及队列已停。D 对大气组的 [a097df5 正式包](D:/biancheng/game/Caustica-test-outputs/integration/caustica-a097df5.jar) 独立复算得到 `8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec`，21,499,756 字节。单客户端准备入口已验证新装 JAR、旧命令探针、无 Voxy/Sodium、原生画质、依赖、完整冻结世界和唯一队列项。测试录像探针已用该实例 classpath 编译。既有客户端净增 21,502,771 字节，独立准备目录 18,463 字节，低于 100 MB。[新包输入收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/a097df5-off-inner/inputs.json)

- 将原有三条真实截图日志送入新校验，`342a531` 错位样本被拒，`d97a729` 同位 4° 与 `342a531` 同位 39° 分别通过其实际目标。用同一批真实日志行离线驱动重试路径，首次错位后成功和两次均错位两种情况均按预期保存原图名、观测值和原因。
- 以实际 TSV 和对应两张 PNG 验证窄岸切点定位。原生同时找到 #305→306 和 #1260→1261，旧 RR 只找到 #372→373 的去程，回程正确保留为缺证。短路线保留原 12 个点、固定 Y/Z、yaw/pitch 与 0.5 格/tick，344 个录制 tick（名义 17.2 秒）含返程延伸和停稳；尚未实拍。[短路线](D:/biancheng/game/Caustica-test-outputs/worktrees/D/openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/rt-regression/23-bank-return-raw.flight) · [相邻原帧检查](D:/biancheng/game/Caustica-test-outputs/worktrees/D/openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/rt-regression/bank_crossings.py)

本次只运行 `run.py a097df5 --instance-set off-inner --profile off --mode native --first inner-reflection-context-off --last inner-reflection-context-off --take a097df5-inner1`。大气与 C 退出后，开跑前总量为 194,003,085,013 字节，加上 3 GB 预留低于 200 GB。重新取证须使用独立 take 名和恢复到冻结状态的实例。

## 已核验的旧证据

- `342a531` 原生已拍近墙遮挡及恢复、连续水面、窄岸接管、旧内外 39° 离屏倒影及固定低太阳投影，五条录像合计 131.649 秒。该包在移动楼影路线的目标楼全程为 L3，低太阳遮挡点只拍到 L2→L3。这些有模组场景均待新包复测。[原生报告与录像](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/native-regression.md)
- 从实际截图日志复核，无 Voxy 的旧内 4° 眼位正确，实拍 yaw/pitch 为 −140.34°/2.5500371°，目标为 −136.89°/4°。同场 39° 正确，`d97a729` 原生基线同位 4° 也正确。旧夹具对无模组机位只等待完整 PNG。修补入口是 D 工作树的 `rt-regression/run.py`。[错位与正确离屏记录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/off-native/session-formal1.log) · [基线截图日志](D:/biancheng/game/Caustica-fork/build/voxy-rt-d/d97a729/off-native/session-base1.log)
- 逐行读取四格路线的窄岸中心点 `(-27504,62,36316)`。原生 `342a531` 的 L2→L1 在 #305→306，回程 L1→L2 到 #1260→1261 才发生，当时 X 已回到 −27294.5。`02c929e` RR 同路线有 L2→L1，原帧区间返回终点仍缺 L1→L2；其低太阳另有双向实测。首批优先补 RR 窄岸反向实际发布，原帧、时间戳和折返点必须同趟。[原生逐帧 TSV](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/light-native/coast-cells-raw-formal1.tsv) · [RR 逐帧 TSV](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/02c929e-full/light-rr/coast-cells-raw-final2.tsv)
- `1c73570/light-native`、`1c73570/off-native`、`6dabc1b/off-rr` 现存世界各 814 个文件，逐文件路径与内容组成的 SHA-256 均为 `c118237c68dcf41d80687d9eefbd79b7496af325821506d64eb430ddda5b9db9`。部分旧模板已移除产品 JAR，`6dabc1b-full` 的四个副本均已移除世界文件，`342a531-full` 只含两份原生实例。新批须从已核实的冻结世界、同机位配置和锁定产品包组装。[原生输入收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/inputs.json)
