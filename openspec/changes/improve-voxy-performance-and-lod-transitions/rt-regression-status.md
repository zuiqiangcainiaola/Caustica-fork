# D1/D2 岸线、遮挡与光追回归

### 当前接手点

总控已授权按 A 的 256 七圈 → 大气末地首拍 → C 修正 ROI → D 的顺序交接 GPU。A 客户端和测帧退出后恢复离线验证、核对大气组正式 `a097df5` 的 SHA。D 实机额度为新增 400 MB，首选单趟无 Voxy 原生旧内 4°，保留原始截图、同位实录和真实姿态。窄岸 RR 短程保留为后批。本批尚未启动游戏。

D 工作树已接入固定姿态校验。若首张偏离超过 0.01 格或 0.01°，保留被拒原图、重新定位并最多补拍一次，记录每张图对应的日志名和实测姿态。窄岸短线保留原始 12 个观测点、朝向、速度和去程停点，回程从历史终点再向外走 16 格、停 80 tick；以同一目标的双向实际发布及各自相邻原帧判读。夹具编辑已落盘，离线执行等 A 退出。

2026-12-02，D 工作树 `codex/voxy-rt-raw-budget`。总控准备启动 A 的 256 档 672 秒正式基线。本组已结束冻结存档读取，仅继续轻量源码与文档工作。新包 SHA 和 D 的实机时段待总控确认。

## 已核验的旧证据

- `342a531` 原生已拍近墙遮挡及恢复、连续水面、窄岸接管、旧内外 39° 离屏倒影及固定低太阳投影，五条录像合计 131.649 秒。该包在移动楼影路线的目标楼全程为 L3，低太阳遮挡点只拍到 L2→L3。新包 D1、D2 均待实测。[原生报告与录像](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/native-review/native-regression.md)
- 从实际截图日志复核，无 Voxy 的旧内 4° 眼位正确，实拍 yaw/pitch 为 −140.34°/2.5500371°，目标为 −136.89°/4°。同场 39° 正确，`d97a729` 原生基线同位 4° 也正确。旧夹具对无模组机位只等待完整 PNG。修补入口是 D 工作树的 `rt-regression/run.py`。[错位与正确离屏记录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/off-native/session-formal1.log) · [基线截图日志](D:/biancheng/game/Caustica-fork/build/voxy-rt-d/d97a729/off-native/session-base1.log)
- 逐行读取四格路线的窄岸中心点 `(-27504,62,36316)`。原生 `342a531` 的 L2→L1 在 #305→306，回程 L1→L2 到 #1260→1261 才发生，当时 X 已回到 −27294.5。`02c929e` RR 同路线有 L2→L1，原帧区间返回终点仍缺 L1→L2；其低太阳另有双向实测。首批优先补 RR 窄岸反向实际发布，原帧、时间戳和折返点必须同趟。[原生逐帧 TSV](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/light-native/coast-cells-raw-formal1.tsv) · [RR 逐帧 TSV](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/02c929e-full/light-rr/coast-cells-raw-final2.tsv)
- `1c73570/light-native`、`1c73570/off-native`、`6dabc1b/off-rr` 现存世界各 814 个文件，逐文件路径与内容组成的 SHA-256 均为 `c118237c68dcf41d80687d9eefbd79b7496af325821506d64eb430ddda5b9db9`。部分旧模板已移除产品 JAR，`6dabc1b-full` 的四个副本均已移除世界文件，`342a531-full` 只含两份原生实例。新批须从已核实的冻结世界、同机位配置和锁定产品包组装。[原生输入收据](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full/inputs.json)
