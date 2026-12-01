# Nsight Graphics 与 Caustica 128 档诊断

## 2026-12-01 安装前核对

本机 `nvidia-smi` 报告 GeForce RTX 4060 Laptop GPU，8188 MiB，驱动 621.01。NVIDIA 下载页的 Windows x64 链接实际指向 2026.4.1.26327。用 HTTPS HEAD 跟随重定向，CDN 返回 HTTP 200，安装包为 698,171,392 字节。下载目标为 C 盘用户临时目录。[官方下载页](https://developer.nvidia.com/nsight-graphics/get-started) · [官方 MSI 稳定入口](https://developer.nvidia.com/downloads/assets/tools/secure/nsight-graphics/2026_4_1/windows_x64/nvidia_nsight_graphics_2026.4.1.26327-windows_x64.msi) · [2026.4 MCP 发布说明](https://developer.nvidia.com/nsight-graphics/getting-started/release-note-v2026.4) · [官方 MCP 用法](https://docs.nvidia.com/nsight-graphics/UserGuide/automation.html)

正式对照为 `d97a729` 与 `342a531`。交接记录中的 128 档首对 P95 为 10.8889 → 12.0665 ms，P99 为 11.5899 → 14.3479 ms，两趟均无超过 50 ms 的帧。该指标来自整帧呈现，单独无法归因到某个 GPU 阶段。[暂停记录](pause-2026-12-01.md)

本轮 D 盘 game 目录增量上限为 4,000,000,000 字节，目录总量上限为 200,000,000,000 字节。暂停记录报告目录约 193.11 GB。实机测试须复用已有实例，按采集类型和时长事先预留空间。

本次实测 game 目录为 193,108,963,972 字节，171,282 个文件，含隐藏文件，未跟随目录重解析点，枚举错误为零。驱动满足本版 Windows R620 起的要求。[驱动要求](https://docs.nvidia.com/nsight-graphics/ReleaseNotes/index.html)

## 下载与安装

单连接下载被 CDN 中途关闭。分段重试逐块检验 HTTP 206 的 Content-Range 与响应长度，最终大小与 HEAD 一致。完整包存于 `C:\Users\13099\AppData\Local\Temp\Nsight-Graphics-2026.4.1.26327-ranged.msi`，SHA-256 为 `e56b9b76207c7c6a5cf27186dfcc7bda2539c78508bfb8a0c7771c1f96b130f4`。Windows Authenticode 返回 Valid，签名主体为 NVIDIA Corporation。MSI ProductName 为 NVIDIA Nsight Graphics 2026.4.1，ProductVersion 为 `26.4.26328.0130`。

普通权限 `msiexec /i … /qn /norestart` 返回 1603。首次安装日志 `%TEMP%\caustica-ngfx-install-20260401.log` 第 245 行写明安装要求 Administrator privileges。已为同一包发起 Windows UAC 安装，另存日志 `%TEMP%\caustica-ngfx-install-admin.log`。

提权期间查到用户会话 1 有 `consent.exe`。随后 Windows 的 RunAs 返回“操作已被用户取消”，管理员 MSI 未启动，也未生成第二份日志。复核产品 `{6BCB10FA-45BA-4682-AC15-C94F71BDB5B2}` 的 Windows Installer 状态为 -1（未知产品），默认安装目录不存在。已从签名 MSI 文件表确认包内含 34,472,616 字节的 `ngfx-mcp.exe`。完整安装包保留在上述 C 盘位置，继续安装需要 Windows 管理员确认。

截至该阻断点，Codex MCP 注册、initialize 握手、tools/list、tools/call 及 128 档的 Nsight GPU Trace 均待执行。此次未启动游戏，GPU 已释放给总控，D 盘未生成捕获文件。官方 Native 配置为由客户端启动 `host\windows-desktop-nomad-x64\ngfx-mcp.exe --profile native --transport stdio`。[NVIDIA MCP 说明](https://docs.nvidia.com/nsight-graphics/UserGuide/automation.html)

## 128 档首对的整卡遥测复核

从两趟已完成的原始 `gpu.csv`、`client.log`、`route-intervals.csv` 重新计算。用 CONTROL 的 epochMs/syncNs 对齐 GPU 与 Java 时钟，仅取 START 至 END 间的整卡样本。96 秒内基线 187 个样本中 182 个读到 100% 利用率，候选 188 个中 159 个读到 100%。核心频率中位为 1,800 → 1,710 MHz，整卡功耗中位为 65.49 → 59.735 W。[基线原始目录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-fps-128-base-3) · [候选原始目录](D:/biancheng/game/Caustica-test-outputs/2026-11-26/67a9/build/voxy-performance/trials/19a8166-fps-128-new-3)

把相同路线按起飞时间拆成 12 个 8 秒段。每个 GPU 采样点取前后 250 ms 内呈现间隔的中位数，再取段内中位数。12 段里候选都更慢，12 段的候选 GPU 频率中位也都更低。例如在 64–72 秒，基线与候选均为 16 个 GPU 样本，利用率中位均为 100%，频率为 1,785 → 1,717.5 MHz，呈现间隔为 9.5194 → 11.3514 ms。回退贯穿路线；两趟的运行频率同时发生变化。单次遥测不足以拆分时钟、CPU 提交和各 GPU pass 对帧间隔的贡献。这是既有正式实机日志的新增分析，独立于 Nsight 采集。
