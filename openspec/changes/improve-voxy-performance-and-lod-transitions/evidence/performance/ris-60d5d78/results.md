# 256 档块光源采样的两项单变量实验

2026-11-26。固定机位有 13,224 个已发布发光面，96 秒飞行途中为 11,390–14,647 个。两项实验分别使用 `60d5d78` 的完整材质、轮廓、光源及射线路径。实机耗时等待独占显卡时段。[发光面数与路线数据](../material-60d5d78-256/summary.json)

- **复用选中样本的贡献。** 每个候选在计算抽样权重时已经得到未遮挡 RGB。选中候选时保留这个值，最后仍按原来的位置发出可见性射线，乘以透射率和权重。粒子与实体的两个调用点均使用同一份选中结果。[独立补丁](reuse.patch)
- **解码有限的 R11G11B10 光色。** 光源写入器输出的最大指数是 30。把 R/G 的有效位左移 4 位、B 左移 5 位即可恢复各自的半精度位型，然后使用着色器现有的 `unpackHalf2`。此包使用原来的采样和着色函数。[独立补丁](decode.patch)

## 离线逐位回放

Slang 2026.8 的 C++ 目标编译实际的采样、GGX、随机数、加权更新、最终着色和颜色解码函数。测试夹具提供只读光源、已知的提议分布，以及可重放的全遮挡、有色透射和无遮挡返回值。16,384 个输入交替覆盖 1、2、4、8、13、32 个候选，并包含正面、双面粒子和背面次表面散射。13,844 次选中有效样本，10,343 次得到非零 RGB。[夹具源码](../../../../../../tools/voxy-performance/ris_fixture.slang)

两项变体与控制在选中样本的位置、四个权重字段、两路 RNG 状态、阴影射线起点/方向/终点参数和最终 RGB 上均无位差。返回颜色全部有限。R/G 各 1,984 种、B 共 992 种可写入编码已分别穷尽，每个通道都与独立的 half-to-float 参考逐位相等。三份原始数组归档的 SHA-256 相同，均为 `0209966578299be45e1129e0e0ee7bc685d402932d8ff0f8cd224e2f9a0799a9`。[复用结果](reuse.json) · [解码结果](decode.json) · [穷举计数](decoder-exhaustive.json) · [控制数组](control.npz) · [复用数组](reuse.npz) · [解码数组](decode.npz)

## 本地版本与复现

工作树为 `C:\Users\13099\.codex\worktrees\67a9\Caustica-fork`。运行时读取同一份冻结的 OSHACRA 快照，各实例有独立副本。三个阶段诊断包均有 370 个条目，复用包和解码包相对分段控制包各只改 `caustica/rt/world.rgen.spv` 与 `caustica/rt/world_ser.rgen.spv`。普通及 SER 模块均通过 `spirv-val --target-env vulkan1.2`，每个 JAR 所有条目的 CRC 均通过。

- 分段控制包为工作树内 `build/voxy-performance/gpu-stages-60d5d78/caustica-60d5d78-gpu-stages.jar`，SHA-256 为 `8ed395eef2e653c4f3f9efcadfa57ea02366f6336cddcff54c7f5b6a874e3721`。
- 复用包为 `build/voxy-performance/ris-packages/8ed395eef2e6/reuse/caustica-reuse.jar`，SHA-256 为 `513c9154418ea2a2e2fec51459bea958265cd515db7d69cfb715aa049a8e0855`。
- 解码包为 `build/voxy-performance/ris-packages/8ed395eef2e6/decode/caustica-decode.jar`，SHA-256 为 `4965e55dbbf3419ef1b8819d0f45dee542cde12978bbd92f139b063e8a6abf11`。

1. 在工作树中设置 `$env:VULKAN_SDK = 'D:\biancheng\game\Caustica-fork\build\verify-vulkan'`。PATH 中的 MinGW g++ 为 `D:\biancheng\Vscode\mingw64\bin\g++.exe`。分别执行 `python -B tools/voxy-performance/ris_check.py reuse` 和 `python -B tools/voxy-performance/ris_check.py decode`。两次各从 `60d5d78` 和此目录的独立补丁重建对照与变体，输出原始数组和 JSON 到 `build/voxy-performance/ris-replay`。
2. 在显卡独占时段，同一台机器先运行 `d97a729` 和届时最新的材质/轮廓普通包，各飞行 96 秒用于对照。阶段诊断使用上列三个单变量 JAR，顺序是复用、控制、解码。各实例预热 60 秒。五趟均为 Voxy 256、原版 8、960×540 内部追踪、1920×1080 输出、1 SPP、4 次反弹，全程采集呈现、CPU、显卡频率与功耗。
3. 每个包用 `python -B tools/voxy-performance/trial.py prepare <新实例名> --radius 256 --jar <JAR绝对路径>` 建立实例，随后运行 `python -B tools/voxy-performance/trial.py run <实例名>`。完成后对每个实例运行 `summarize.py`，对三个诊断包的实例另运行 `stage_summary.py`，再用 `stage_pair.py <控制实例目录> <变体实例目录> <输出目录>` 统计对应航段。正式帧率另用总控锁定的普通包和三对独立飞行确定。
