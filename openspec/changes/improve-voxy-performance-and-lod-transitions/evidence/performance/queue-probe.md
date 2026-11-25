# 新旧调度器的队列测量

每条 `WORK` 记录同时采集四组区块或瓦片键。首次提取取 `missingIndex` 的键，和 `missing` 列表一一对应。重新提取取 `queuedReextract`，跳过 `reextract` 列表内已撤销的条目。层级刷新取 `lodRefresh`，正在执行的任务取 `inFlight` 的键。探针在客户端线程读取实时成员关系。旧调度器记录 `lodRefreshSupported=0 lodRefresh=0`，带此队列的调度器记录 `lodRefreshSupported=1`。

`queuedUnique` 是前三组键的并集大小，`pendingUnique` 还包含正在执行的键。一个键即使同时出现于四组也只计一次。地标工作状态采用同一并集判断。各圈原始值进入 `laps.json`，整段飞行的六组计数各自给出中位数和峰值，位于 `summary.json` 的 `route_work` 下。旧探针历史日志只保存各组长度，历史首轮报告仍沿用当时的口径。

2026-11-25，使用 JDK 25.0.2，在独立 JVM 对下列实际调度类运行固定重叠集合测试。插入 missing={1,2}、queuedReextract={2,3}、inFlight={1,3,5}，新调度器再插入 lodRefresh={2,4}。测试也在原始 reextract 列表保留已撤销的键 99，并检查移除在途键 5 后探针立即反映变化。

- `d97a729` 发布包及 `96eb28e` 集成包的结果均为 queuedUnique=3、pendingUnique=4。键 99 不属于待处理集合。
- 按 B 当前源码编译的调度器得到 queuedUnique=4、pendingUnique=5。仅在 lodRefresh 中的键 4 标记为 pending。该版本 RtTerrain.java 的 SHA-256 为 `a2836279494b9d085e399026b8a29ceea220a1cf1908439eebe379b0c9247833`。

在 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork` 运行 `python tools/voxy-performance/trial.py build` 编译探针。本轮三个尚未启动的 256 档诊断实例均已安装同一 fixture.jar，SHA-256 为 `87185c4e3bede07d26ee28eda8087cdd1113fd1455d0de4170c0ff30aaade33a`。已编译三版的复现可从 `build/voxy-performance/queue-check` 以 JDK 25 的 java 分别执行 `@d97a729.args`、`@96eb28e.args` 和 `@new-scheduler.args`。测试源码、完整参数和原始输出均保存在该目录。实机诊断时另行记录实际队列随飞行的变化。
