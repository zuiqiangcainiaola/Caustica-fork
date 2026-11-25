# B 组暂停交接 · 2026-11-26 01:00

B 的测试队列已结束，GPU 已释放。候选 RR 于 00:57:42 保存全部维度，00:57:43 完成 Voxy 关闭。基线 RR 在 00:59:53 完成全部维度存盘和 Voxy 关闭。正在采集的高楼近景往返中途退出，最后一次截图回调在工作池关闭后触发 `RejectedExecutionException`，客户端返回非零。未继续验证或启动后继场景。终止后检查到 B 无测试 Java 进程、无队列运行器，残留的 `exit` 命令已归档。

## 已归档的结论

- `60d5d78` 原生、高楼观测点 X=−27658、Y=152、Z=36323 的浅灰玻璃板，离开时第 894 帧开始需要 Voxy 细分网格。重提取队列等到第 1089 帧，196 帧中没有构建令牌。第 **1089→1090** 帧，相机 Z=36528.05→36528.79，101.89 ms。整列从需求窗口移除，玻璃板所在区段直接由原版转宏 L1、权重 11。楼面右侧黑色玻璃板的区段也同帧交接，窗栏和竖框大范围改变。回程重新进入窗口，直到近端停稳仍未发布细分或原版网格。[连续四帧](60d5d78-native-handoff-1090.png)
- 同一包、原生红桥，铁栏杆 `(-27388,69,36251)` 在第 645 帧、水平距 161.4 格时由原版交给细分段，前后栏杆可连续辨认。第 769 帧、206.6 格时由细分段交给宏 L1，桥台和桥下轮廓明显改变。返回近端 46.0 格并停稳后仍由宏 L1 提供。[原版至细分](60d5d78-native-bridge-645.png) · [细分至宏](60d5d78-native-bridge-769.png)
- 高楼 72 格往返的原生候选回程在第 672、745 帧先后发布 403、373，旧包一次由 452 降至 373。候选两个时点的主要变化分布在不同窗格，第二处左侧数层仍有可见变化。位于 `build\voxy-visuals\60d5d78-native\switch-672.png` 和 `switch-745.png`。
- 正式原生红桥同机位已配对，近中远三处来源均为原版、Voxy 细分、宏 L2。`d97a729` 使用 `mosaic-bridge-source-000073.png`，`60d5d78` 使用 `mosaic-bridge-source-000071.png`。候选最早的 14 秒静帧远段尚未驻留。已驻留配对图中近段栏杆两版都清楚，中段上缘和栏杆间隙在候选中更连续，远端桥台仍有块状轮廓。
- 256 档全景的树冠材质改善、远侧体素轮廓及同一 L4 单元仅含两格非空气的实存参照，见 [距离与材质对照](mosaic-report.md)。两张贴近该屋顶的实机原图已保存于基线、候选原生实例的 `screenshots\mosaic-roof-aligned.png` 与 `mosaic-roof-above.png`。

## 证据位置

- 工作树为 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork`，分支 `codex/voxy-visuals`。前一份完整证据提交为 `7a376a7`，B 产品提交为 `444f1c5`、`7585289`。上述两处新发现的近景交接问题仍待产品修复。
- 实机证据根为 `D:\biancheng\game\Caustica-fork\build\voxy-visuals-b`。正式冻结快照、客户端和各 JAR 摘要见 [复现记录](mosaic-report.md)。原图、每帧位置和发布来源分别保存在对应实例的 `screenshots` 和 `*.tsv`，输入在 `*.replay.txt`。
- `a1-60d5d78-terrain-native` 完成红桥静态与双向、书架参照、高楼窗列往返、高楼近景往返、屋顶近照。依次保存高楼窗列 906 帧 / 816 原图、近景 1,904 / 1,755、红桥双向 1,671 / 1,379。`a1-d97a729-terrain-native` 完成对应缺失机位，已有高楼窗列基线沿用此前录制。
- `a1-60d5d78-terrain-rr` 完成红桥静态与动态、高楼窗列与近景路线。高楼窗列 969 帧 / 879 原图、近景 1,904 / 1,755、红桥双向 1,923 / 1,564。RR 的新证据尚待逐帧判读。
- `a1-d97a729-terrain-rr` 已落盘红桥、书架固定机位以及高楼近景的部分 TSV、1,214 张编号 PNG。`mosaic-near` 缺完成标记。红桥双向尚未启动，已有的 RR 高楼窗列基线仍可复用。退出报告为 `D:\biancheng\game\Caustica-fork\build\voxy-visuals-b\a1-d97a729-terrain-rr\crash-reports\crash-2026-11-26_00.59.54-client.txt`。
- 正式红桥整图及原尺寸裁区在 `C:\Users\13099\.codex\worktrees\bd81\Caustica-fork\build\voxy-visuals\pairs\bridge-d97a729-60d5d78-native-v8`。256 档配对在同级 `observer-256-60d5d78`。各目录的 `sources.json` 含原图绝对路径、哈希与裁区坐标。

## 用户恢复后

先从已落盘 RR 资料核对用户原场景。基线缺少的 `mosaic-near` 和 `mosaic-bridge-pass` 用新 take 后缀续录，保留这次中断片段。B 的产品修改从 `RtTerrain.syncVoxyWindow`、`dispatchReextract` 和 `dispatchMissingBuilds` 入手，分别验证原版至细分、细分至宏瓦片的双向发布及停稳结果。总控已合入 E 的粗层几何改动，版本 `2412657`。本次暂停前 B 尚未取得该版本的交接实拍。原版视距 3/8 的全套正式对照、正常飞行与四处边界最终验收继续保留为待验。
