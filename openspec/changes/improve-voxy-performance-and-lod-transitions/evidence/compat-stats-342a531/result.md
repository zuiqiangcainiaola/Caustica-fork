# 342a531 可选帧统计实机烟测

2026-11-30 通过。产品包为 `D:/biancheng/game/Caustica-test-outputs/integration/caustica-342a531.jar`，SHA-256 为 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。运行实例及本节所有相对证据路径以 `D:/biancheng/game/Caustica-test-outputs/compat-stats-342a531` 为基准。世界是上次 d577541 统计小塔实例正常存盘后的独立副本。只运行 PID 21096。23:35:56 完成全部维度的保存，Voxy 正常退出，客户端与队列均清空。本次证据根目录新增 121,907,143 字节。

## 运行与取证

在新的实例目录使用已保存的 `frame-stats/launch.args` 和 `queues/frame-stats.txt`，按原启动器 `D:/biancheng/game/Caustica-test-outputs/compat-d577541/run_frame_stats.py` 的顺序运行。启动参数开启 frameStats 与 lightStats。输出 1920×1080，原生 1 SPP，关闭 RR 和帧生成，原版区块视距 3。`frame-stats/client.log` 第 170–180 行记录实际 Vulkan 后端、NVIDIA 驱动及 SDR 交换链。第 321 行确认 RT 输出替换世界目标。全程无未知计数器异常或 RT 回退日志。

眼位固定在 (1048.5, 4.62, 1272.5)，yaw −180°，pitch 0°。晴天首图后放置 (1047,3,1258) 至 (1049,3,1260) 的 3×3 萤石。雨天首图后原位清空。`frame-stats/screenshots/` 留存四张原图。`frame-stats-clear-end.png` 可见萤石与晴空，`frame-stats-rain-end.png` 可见雨线，萤石已消失。操作与相机记录在日志第 455、457、574、740、742、847 行。

## 实际 CSV

完整 `frame-stats/rt-frame-stats/frame.csv` 有 2,712 行。去掉每段标记前后各四帧后，晴天 602 个、雨天 537 个 RT 样本的主光线、次光线与天气阶段计时均为正值。`weatherColumnsCaptured` 晴天为零，雨天 537 帧均大于零，最大 441。`voxyFineInstancesOmitted` 在启动后第 144 帧为 1。

`terrain.lightGridPublishMs` 全程有 3 个正值。初始发布在第 125 帧。放萤石后的晴天区间在第 807 帧记录 0.30 ms，拆萤石后的雨天区间在第 2156 帧记录 0.23 ms。完整区间与统计量见 `frame-stats-result.json`，运行器输出见 `smoke.stdout.log`。

原始 CSV SHA-256 为 `e1f11213ba9b890117c13dd603336383774337a0227febc7cdcaad2edce6bf3f`，原始 `client.log` 为 `3941462bc291ee25c55727707df705254f5f47a5076e9adf3d17f2e64c58a55b`。旧 d577541 的失败 CSV 和日志原位保留，校验值与兼容性报告 `3dc7588` 一致。C1–C4 的证据来自 d577541，本次只复验 342a531 的可选统计路径。
