# 正式配对的运行与取证

在独立工作树 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork` 执行下面命令。候选 JAR 及完整 SHA-256 由总控冻结。基线为 `d97a729` 的 `D:\biancheng\game\Caustica-fork\build\voxy-phase4\phase3-caustica-0.5.jar`。存档、路线与地标坐标见[快照记录](coverage.md)。

1. 在全组正式测量之外，运行 `python -B tools/voxy-performance/trial.py build` 构建飞行夹具。运行 `python -B tools/voxy-performance/formal.py preview <候选JAR> <SHA256>` 核对顺序。将 `preview` 改为 `prepare`，为每次运行分别解压存档并写出 `build/voxy-performance/formal-<SHA前12位>-schedule.json`。基线和候选使用同一版夹具。
2. 取得独占显卡后运行 `python -B tools/voxy-performance/formal.py run <候选JAR> <SHA256> --range 1 18`。前 18 次为 48、128、256 档各三对，按轮次轮换档位，每档内部依次交替两版。每次预热 60 秒，飞行 96 秒。`--range` 的首尾均计入，可按机时拆分。正式测帧期间全组停止编译、打包、截图和录屏。
3. 第 19、20 次专拍基线与候选的 48 档同机位参照。第 21–32 次为两版各三轮 128/256 冷启动，在同一进程返回观察点取热缓存数据。每轮 256 的远山脊使用同版本同轮 128 档的静止图作缺失参照。每一帧样图的相机图像和所在地实际 Voxy 几何及细层遮盖标志要同时符合要求，图像时间、对应地形记录、计划层级及可用的最近构建层级写入 `landmark-samples.csv`。由抽样监测到组内所有地标连续可辨 2 秒后，分别报告该连续段的起点和确认时间。
4. 第 33、34 次分别跑基线、候选 256 档 7 圈，连续飞行 672 秒。`laps.json` 在同一观察点记录每圈显存、地标状态、missing、queuedReextract、lodRefresh、inFlight 及按键去重后的总量。`gpu.csv` 每 500 ms 记录 GPU 利用率、整卡显存、功耗、P-state、图形/SM/显存频率和温度。`cpu.csv` 同时采集 Java 进程的用户态与内核态 CPU 秒数和整机利用率。
5. 执行 `python -B tools/voxy-performance/formal_results.py <schedule.json> <结果JSON>`，保留逐次原值后取各档中位数。帧指标包含 P95、P99、每分钟超过 50 ms 的帧数、16.7/33.3 ms 预算占比和峰值显存。最终结论还须核对三档有效地形覆盖、冷显画面及长跑的同覆盖工作量和显存曲线。

运行 `python -B tools/voxy-performance/observer_frames.py <schedule.json> <图片目录>`，分别在 `base/48` 至 `new/256` 中保存两版三档的原始 1920×1080 `observer-2.png` 和对应 `observer.json`。采集器从最近一轮开始查找，要求相机在约定观察点，照片之前至少 2 秒的相关地标均有驻留几何，其细层遮盖位为零、待办归零且层级记录稳定。每轮冷/热首显的完整截图继续保存在原始实例中。

旧 `observer-48.png`、`observer-128.png`、`observer-256.png` 与三个 `baseline-diag-<半径>/screenshots/observer-2.png` 逐字节相同。三张图在取证时均满足上述驻留条件。[旧图哈希、拍摄时间与瓦片记录](observer-reference.json)

2026-11-26 离线复核了 34 个运行位置与各档交替顺序。用 `baseline-diag-256-repeat` 留存的全部天空线样图重新关联同一客户端 tick 的地形记录，得到冷启动首处 7.898 秒、整组 8.151 秒、连续 2 秒确认于 10.154 秒。热缓存首处及整组均为 0.081 秒，确认于 2.165 秒。新版关联所得各时间与该次历史报告一致，重算文件在工作树下 `build/voxy-performance/landmark-join-check`。正式候选的三次中位数须用将来的独立运行生成。
