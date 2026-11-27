# 6dabc1b 东岸水位阶段记录

2026 年 11 月 27 日在同一冻结 OSHACRA 存档上实测。原版视距 3、Voxy 视距 48、时间 6000。原生输出为 1920×1080，RR 由 960×540 重建至 1920×1080。RR 于 19:42:43 正常退出，原生于 19:44:29 正常退出，两个时间均为上海时间。[包与探针摘要](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/inputs.json) · [原始日志、相机、帧数和图像散列索引](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/shore1-summary.json)

## 两种模式的 12 条高度

连续水点位于 `(-27413,62,36316)`，窄岸点位于 `(-27504,62,36316)`。以下每个机位在 RR 和原生各取得两条读数，两个模式的高度、材质和宏网格 LOD 对应一致。探针按实机已发布宏计划重建网格并沿垂直方向求交，画面中采用的网格另由逐帧驻留确认。

- **正视。** 两种模式均为连续水 L1 水面 Y=62.8889、窄岸 L2 实心岸 Y=64.0000。两点均由宏网格接管，RR 的 49 帧与原生的 33 帧驻留来源各自一致。[RR 正视原图](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-rr/screenshots/coast-front-shore1.png) · [原生正视原图](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/screenshots/coast-front-shore1.png)
- **斜视。** 两种模式均为连续水 L1 水面 Y=62.8889、窄岸 L2 实心岸 Y=64.0000。两点均由宏网格接管，RR 的 30 帧与原生的 27 帧驻留来源各自一致。[RR 斜视原图](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-rr/screenshots/coast-oblique-shore1.png) · [原生斜视原图](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/screenshots/coast-oblique-shore1.png)
- **窄岸近端。** 两种模式下，两个点的 L1 宏网格复算均为水面 Y=62.8889。RR 的 30 个驻留帧中，连续水点由记录细网格接管，窄岸点由宏 L1 接管。原生首轮保存了近端原图及两条高度，逐帧驻留由下方补拍取得。[RR 近端原图](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-rr/screenshots/bank-near-shore1.png) · [RR 近端驻留](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-rr/bank-near-shore1-resident.tsv) · [原生近端原图](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/screenshots/bank-near-shore1.png)

六张原图均已校验为完整的 1920×1080 PNG。同机位可见连续水面、浅滩台阶和桥体，三个固定机位未见新增水体或岸线缺口。移动中的水面交接、旧上限内外离屏倒影和低太阳阴影仍需从本候选的完整队列取证。[RR 日志](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-rr/session-shore1.log) · [原生日志](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/session-shore1.log)

## 原生近端驻留补拍

同日 `shore2` 在上海时间 22:36:46 完成存盘并关闭客户端。Flight 固定眼位 `(-27342.5,101.62,36316.5)`，偏航 90°、俯仰 13°。24 帧遥测中，10 帧带完整的 1920×1080 原图（第 14 至 23 帧）。两点来源在取帧段持续一致：连续水点由记录细网格接管，窄岸点由宏 L1 接管，混合权重为 49。探针复算的两个宏水面均为 Y=62.8889。

独立的 `bank-near-shore2.png` 快照有角度偏移。同机位对照采用带 Flight 坐标的 PNG。[原生近端补拍日志](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/session-shore2.log) · [逐帧驻留](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/bank-near-shore2-resident.tsv) · [同机位第 23 帧](D:/biancheng/game/Caustica-test-outputs/2026-11-26/7cf3/build/voxy-rt-d/6dabc1b/light-native/screenshots/bank-near-shore2-resident-000023.png)
