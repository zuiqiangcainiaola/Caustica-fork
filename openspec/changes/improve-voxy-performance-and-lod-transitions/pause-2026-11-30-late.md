# 2026 年 11 月 30 日晚间暂停交接

用户于 23:52 后要求暂停。已取消各组的测试接力。主机进程核查时没有 Minecraft 客户端、PresentMon 或本轮编码任务。D 两个原生实例日志分别在 23:50:45 和 23:53:10 记下全部维度已保存。

## 集成包

本地分支为 `codex/voxy-integration`，候选代码 `342a531e71a15f141065210f077f9841d0d345a5`。安装包 21,490,787 字节，SHA-256 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。标准构建、106 项 JUnit、382 项 ZIP CRC、3 项 OpenSpec 严格校验通过。相对 `d577541`，JAR 条目内容只有 `RtFrameStats.class` 不同。[安装包](D:/biancheng/game/Caustica-test-outputs/integration/caustica-342a531.jar) · [构建日志](D:/biancheng/game/Caustica-test-outputs/integration/build-342a531.log) · [验收任务](tasks.md)

## 场景与证据

- A 的 `d577541` 在 48、128、256 档各有一对完整的 96 秒基线和候选飞行。P95 依次为 11.3739 → 12.1754、10.1471 → 10.9064、10.5449 → 11.0388 ms。P99 依次为 12.2100 → 13.2210、10.7034 → 12.4746、11.0703 → 12.4271 ms。六趟超过 50 ms 的帧均为零。三档首对均越过各自相应帧耗门槛。`342a531` 的正式飞行、首显与连续往返均待验证，从 128 档首对恢复。其全部 18 趟测帧已有未启动的独立冻结副本。[旧包逐次](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-d577541-progress.json) · [新包清单](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal-342a531-reuse-plan.json) · [运行入口](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/resumed-256/formal_342a531.py)
- B 的 `d577541` 原生 1080p、1 SPP 高楼静止取证中，F1126 窗区相邻帧亮度差为 4.375/255，较关闭时域混合的诊断对照低约 77%。高楼短程接管和薄玻璃已有原图。全程的正常速度录像、各处慢速交界和 DLSS-RR 待验证。`342a531` 的取证夹具已在 B 工作树保存 2,000 张的原帧请求上限，尚待编译和实机启动。[短程报告](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-d577541-handoff-native-bfirst/bfirst-report.md) · [取证探针](D:/biancheng/game/Caustica-test-outputs/worktrees/B/openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/visuals/driver/Flight.java)
- C1–C4 在 `d577541` 通过。双塔拆除及新 JVM 恢复、关闭采集、新区无记录、切维度首帧、移除可选模组后的光追和立面均有实拍。`342a531` 实机开启帧统计后，晴天 602 帧、雨天 537 帧持续走 Vulkan 光追，两段分别记录到光源发布。此包的 C1–C4 完整回归待验证。[功能回归](evidence/compat-d577541/result.md) · [帧统计实机](evidence/compat-stats-342a531/result.md)
- D 已在 `342a531` 原生模式完成有模组 19 项、无模组 6 项采集，含近墙、东岸、离屏倒影和低太阳角阴影。有模组 3,224 张、无模组 6 张原图，以及两份退出日志均保留。画面逐项判定、正常速度编码及同一包的 RR 待验证。[原生证据根目录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/342a531-full)
- E 核实视距 8 时，子格中心到相机的水平棋盘距离不超过 144 格可直接判为细网格，大于 179 格可直接判为宏网格。隔离补丁已保存，尚未编译或实测帧耗。[隔离补丁](D:/biancheng/game/Caustica-test-outputs/ownership-distance-342a531/ownership-distance.patch)

## 空间

暂停时 `D:/biancheng/game` 实测 188,571,017,142 字节，低于 200,000,000,000 字节，剩余约 11.43 GB。本次没有删除测试文件。B 目前按 20 GB 预留全程取证，恢复运行前须重新核验可用空间。保留最终候选、基线、冻结地图，以及实际画面交界前后的原帧和正式逐帧数据。
