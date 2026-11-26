# aa0fea8 地形光源驱逐回归

C 于 2026-11-26 使用 OSHACRA 冻结存档的新副本，按 2412657 控制组原路线检查原观察位、东移 64 格及返回。候选包为 `D:/biancheng/game/Caustica-test-outputs/integration/caustica-aa0fea8.jar`，SHA-256 为 `971209455045859819ca6ab69cfd9d9fb101ceb913dc26e33d08ceaf39eb73b5`。客户端于 23:29:53 保存全部维度，23:29:54 关闭 Voxy 并退出。此趟是功能观察，其他组获准同时编译。

## 观测结果

在两个包各自的已发布几何表上，逐槽核对有效几何、段坐标与发光记录。候选 74 个光源样本中，残留与缺失输入均为零；2412657 控制组 73 个样本中有 11 个存在残留。探针在飞行前与飞行结束后的东移、返回阶段每秒读取一次，不覆盖中间 96 秒航程。

| 位置与阶段 | 2412657 控制组 | aa0fea8 |
| --- | --- | --- |
| 东移途中残留峰值 | 91 段，2,629 面 | 0 段，0 面 |
| 东移停稳，截图最近读数 | 4 段，105 面；真实 14,110，已发布 14,215 | 0 段，0 面；真实与已发布均 10,583 |
| 返回途中残留峰值 | 85 段，2,476 面 | 0 段，0 面 |
| 返回停稳，截图最近读数 | 0 段；真实与已发布均 13,320 | 0 段；真实与已发布均 10,759 |

候选通过本场景的驱逐残留复核。两包共六个截图点均通过相同的停稳判定。原观察位的宏计划均为 746，控制组与候选的总驻留几何分别是 4,429 和 3,690。两包在三个位置截图前的两秒停稳窗口均无真实发光面数完全相等的跨包样本。本次证据支持候选清除了旧输入；无法用于比较相同光源总量下的帧性能或画面等价性。

## 原始文件与复核

`D:/biancheng/game/Caustica-test-outputs/2026-11-26/65ba/build/voxy-compat/light-regression-aa0fea8` 下的 `readiness.json` 保存冻结存档及所有探针摘要。候选原始日志与截图位于其 `candidate/client.log` 和 `candidate/screenshots/`。旧控制原始日志位于同级 `masked-2412657/control/client.log`（相对本证据目录为 `../masked-2412657/control/client.log`）。在证据目录执行 `python -B compare_lights.py compare` 可由两份原始日志重建 `light-comparison.json`，其中保留三个机位的采样时间、真实数、已发布数和精确配对列表。

本次 aa0fea8 与旧包均按 SectionGeom.lights 计数。含 6f2866d 的最终包将按 SectionGeom.activeLights() 核对过渡区空间所有权过滤后的记录，对应观察器源码另存于 `../final-light-probe/LightSlotAudit.java`，待最终包复测。

