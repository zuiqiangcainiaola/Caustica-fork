# 342a531 原生高楼常速往返

2026-12-01，Asia/Shanghai。B 组只执行 `tower-full`。客户端于 16:32:02 存盘退出，随后在独立 CPU 时段编码和逐帧核对。未触发抓帧限额，写盘失败为 0。

## 包、路线与实际机位

- 正式包 `342a531` SHA-256 `49b0db6ce93a3b9eb68d6c7793a2a4ea9224ee5cba983ff87808c6692fbb93a8`。探针 SHA-256 `d300ee770d46264f8871abb0887bb23f3a0c143a1e75df18b4956af1b45c33c4`。独立 OSHACRA 副本通过 814 项世界文件 CRC 校验，冻结 ZIP SHA-256 `4c486ba996b2b891394f1c9b6f99dd162270ed2a860770bce01486ec272b76bd`。
- 原生 1920×1080，1 SPP、4 次反弹、手动 0 EV、原版视距 8、Voxy 128。景深、RR、帧生成、帧统计和 Voxy 写入关闭。路线设为白天 `time set 6000`，起点日志的 `sunAngle=0.0`。日夜证据来自起点与时间命令。
- 出发 F000000、返回 F002199 的实际眼位相同，XYZ 为 (-27680.5, 123.61999988555908, 36351.5)，yaw -144.4623，pitch -33.8792。 [出发原图](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/screenshots/tower-full-000000.png) · [返回原图](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/screenshots/tower-full-002199.png)
- 折返 F001798 实际眼位 (-27680.5, 123.61999988555908, 37218.476244852885)，yaw -178.4124，pitch -1.8332。原始去、回段分别为 23.746、23.752 格/秒。 [折返原图](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/screenshots/tower-full-001798.png)
- 路线源 SHA-256 `0d0f60c4e834ba0423d535b349d4c460448e5a876032d4d4cae35f74b37cd2e3`，固定 1,764 tick 和 50 ms 视频取样时槽。 [路线](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/final-02c929e/terrain/07-tower-full.video) · [启动收据](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full-preflight.json)

## 启动与编码复现

使用同一冻结 ZIP 预置未启动的独立实例，核对普通包和探针 SHA-256。以下为已执行的参数，复拍时把 `$instance` 改为新副本。

```powershell
$instance = 'D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower'
$queue = 'D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/final-02c929e'
$probe = 'D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/342a531-tower-budget-probe/visualflight.jar'
$suite = 'D:/biancheng/game/Caustica-test-outputs/worktrees/B/openspec/changes/improve-voxy-performance-and-lod-transitions/evidence/visuals/suite.py'
python -B -u $suite run $queue "terrain=$instance" --first tower-full --last tower-full --radius 128 --probe $probe --max-video-png 2000 --max-video-bytes 11000000000
```

编号 PNG 为 1,353 张、3,016,498,888 字节，在途账面峰值为 3,051,130,037 字节。按 TSV 的 `mono_ns` 生成 FFconcat，每个原始 PNG 对应一个视频帧。MPEG-4 q3、YUV420P、两个 CPU 编码线程、1/1000 秒时间基。末帧以容器时长保留 73 ms 的实际显示间隔。视频长 88.158 秒、241,538,824 字节，1,353 张解码帧的最大时戳误差为 1.052 ms，F1075→F1077 的原始 397.264 ms 保留为 397 ms。31 张解码图与同机位源 PNG 核对，96×54 RGB 平均绝对误差的最大值为 2.105/255。 [MP4](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full-wallclock.mp4) · [FFconcat](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full-wallclock.ffconcat) · [逐帧 TSV](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full.tsv) · [写盘回执](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full.video-writes.json) · [逐项核对与原图路径](/D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/tower-full-wallclock.video-check.json)

## 实际发布与取样

以下均针对高楼观测点 (-27656, 152, 36316)。宏瓦片按实际驻留相位和该点的混合权重定位，名义 LOD 保留在核对数据中。每条先列真实相邻发布帧，再列成片中核对的原图帧。

- 原版/Voxy。去程发布 F668→669，最近样本 F667→669。回程 F2149→2150 为严格相邻原图。细网格与宏瓦片另有去程 F716→717 和回程 F2132→2133，成片分别用 F716→718 和严格相邻的 F2132→2133。
- L1/L2。去程 F760→761，权重 87→147，最近样本 F760→762。回程 F2128→2129，权重 147→87，严格相邻。
- L2/L3。去程 F1080→1081，权重 343→392，最近样本 F1079→1083。回程 F2047→2048，权重 392→343，严格相邻。
- L3/L4。去程 F1647→1648，权重 592→656，最近样本 F1646→1648。回程 F1886→1887，权重 656→624，严格相邻。

本条完成原生常速高楼往返和源图对照。两种模式的四处慢速连续帧、交界前中后停稳原图，以及 RR 常速成片仍待录制。

## 下一窗口的高楼最小切分

复用 `tower-edge-0/192/384/768` 的既有 X、Y、朝向和 4 格/秒路线。每处慢速双向完整过界，只在观测发布附近持续留原始渲染帧。头尾各至少 3 张相邻原图，并保留实际中间形态。每处用现成路径姿态在前、中、后各停 6 秒后留原图。以下 Z 是从本条发布估出的首轮机位，慢速真实发布偏移时以慢速实测重新定窗。

- 原生批 1 连跑 `tower-edge-0`、`tower-edge-192` 后存盘交接。覆盖原版/细网格/宏面，以及 L1/L2。建议停点 Z 为 36430、36468、36495 和 36479.9993、36501.9993、36523.9993。预算编号原帧 4,500,000,000 字节，固定图和其他文件 500,000,000 字节，合计上限 5,000,000,000 字节。
- 原生批 2 连跑 `tower-edge-384`、`tower-edge-768` 后存盘交接。建议停点 Z 为 36671.9997、36698.9997、36725.9997 和 37054.9998、37079.9998、37105.9998。预算编号原帧 3,300,000,000 字节，固定图和其他文件 700,000,000 字节，合计上限 4,000,000,000 字节。
- RR 常速单批先复拍同一 `tower-full`。建议编号原帧上限 7,000,000,000 字节及 2,000 张；预留新实例、锚点和日志 1,000,000,000 字节，单批最多新增 8,000,000,000 字节。独立编码窗口另预留 1,500,000,000 字节。录像原帧保留时，常速与编码合计上限为 9,500,000,000 字节。
- RR 慢速使用 RR 自己的常速驻留轨迹先定位，再沿上述两批和相同机位待核。两批分别预算 5,000,000,000 和 4,000,000,000 字节。两批与 RR 常速、成片一并保留的上限为 18,500,000,000 字节。应逐批按实际余额放行。

慢速预算按每次各方向 ±6 格、约 3.25 秒的连续窗估算。近侧六窗约 19.5 秒，远侧四窗约 13 秒。常速双上限已实拍通过。慢速 `raw` 路径暂未受双上限控制，以上慢速数字是拟配置的明确预算，开跑前须复用在途记账保护 `raw`，并把同批两条慢速路线各自分配上限。有一侧未拍到真实发布时按其遥测补拍小窗，默认长窗与自动重试不计入这两批。
