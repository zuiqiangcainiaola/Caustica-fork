# 高楼和红桥双向交接 · CPU 复核

产品提交 `85cbdc4`，基础 `2412657`，原始录像版本 `60d5d78`。本记录使用冻结的 OSHACRA 存档、原版视距 8、Voxy 视距 128、1920×1080 原生模式的旧相机轨迹。原始故障及图片见[暂停记录](60d5d78-pause.md)。

旧录像的高楼浅灰玻璃板在第 894 帧请求细分，随后 196 帧一直排队，第 1090 帧与黑玻璃所在区段一同转成宏瓦片。候选将离开原版的已发布覆盖保留至细分构建给出结果。在原版窗口外侧四个区块内，各 16³ 区段的交还距离由其世界坐标决定，只有宏瓦片就绪才交还。回程从相同位置开始请求细节。调度按视线与距离排序，重提取与首次填充共享名额，离屏区段仍参与。

将真实相机位置逐行送入候选的 `RtTerrain.keepFine` 后得到以下**距离判定**。实际发布还受构建和上传时间影响。

- 黑玻璃 `(-27642,152,36331)` 去程第 944 帧到达交接位置，回程第 1390 帧重新请求细分。
- 浅灰玻璃 `(-27658,152,36323)` 对应第 1056、1286 帧。两区段去程的请求位置相隔 36 格，时间约 4.52 秒。
- 红桥铁栏杆 `(-27388,69,36251)` 对应第 698、1186 帧。旧录像第 769 帧整段交接，回到近端仍显示宏 L1。

## 复现

工作树为 `D:/biancheng/game/Caustica-test-outputs/worktrees/B`。在该目录运行以下 PowerShell 命令可重编本组两项产品类，重放两条轨迹并执行两组 JUnit。使用本地 JDK 25.0.2 和已归档的 2412657 JAR，18 项测试通过。

```powershell
& D:/biancheng/game/Caustica-test-outputs/B-handoff-cpu/check.ps1
```

- 输入目录为 `D:/biancheng/game/Caustica-fork/build/voxy-visuals-b/a1-60d5d78-terrain-native`，轨迹为 `mosaic-near.tsv` 与 `mosaic-bridge-pass.tsv`。原帧在同一实例的 `screenshots`。
- CPU 重放代码、编译脚本和日志在 `D:/biancheng/game/Caustica-test-outputs/B-handoff-cpu`。正式测试实例根为 `D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b`。
- 实拍复核使用已迁移队列 `D:/biancheng/game/Caustica-test-outputs/2026-11-26/bd81/build/voxy-visuals/mosaic-60d5d78-queues` 的 `mosaic-near`、`mosaic-bridge-pass`。沿用 `suite.py run` 与冻结快照的独立原生、RR 实例。待总控给出统一包及显卡时段，核对两个方向的队列、在途令牌、发布来源、连续原图及停稳结果。两处窗格和红桥栏杆在实机中的轮廓连续性仍待验证。
