# Voxy 远景表面与运动交界

## 12 月 2 日离线基线

E 工作树在 `D:/biancheng/game/Caustica-test-outputs/worktrees/E`。本地分支 `codex/voxy-frozen-surface-detail` 从 `342a531` 分出。原分支 `codex/diag-voxy-128-opaque-merge` 指向 `a3017eb`，诊断包与原始回放保存在 [opaque-merge-128-a3017eb](D:/biancheng/game/Caustica-test-outputs/opaque-merge-128-a3017eb/package.json)。

- **高楼回程**。核过 `342a531` 原生 1920×1080 相邻原帧 F2047、F2048。两帧在楼顶可看到台阶，窗列有白灰块状分层。眼位 Z 从 36686.6133 到 36684.2379，中部观测点权重从 392 到 343。西片实际相位为 9079976509968、9079940825616，东片为 10179555246608、9079975395856。[F2047 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/screenshots/tower-full-002047.png) · [F2048 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/screenshots/tower-full-002048.png) · [无缩放并列裁区，左为 F2047](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/tower.png)
- **红桥**。`1c21512` 的 F670、F671 是铁栏杆从细网格交给宏面的相邻原图，远桥墩在两帧均由宏瓦片提供，相位 9085206831373。它们用来定位桥面与栏杆，当前包的视觉复拍仍待安排。[F670 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-1c21512-terrain-native/screenshots/mosaic-bridge-pass-000670.png) · [F671 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-1c21512-terrain-native/screenshots/mosaic-bridge-pass-000671.png)
- **冻结页回放**。从归档的 `2026-11-26/7338/build/tile-replay/pages.bin` 与 `67a9/build/voxy-performance/idmap.bin` 重建整瓦片，烘焙 1,082 个状态和 366 个精灵。类加载来源已确认为正式 `caustica-342a531.jar`。两帧高楼西片为 6,776、8,014 个三角形，东片为 14,798、17,332；红桥远片为 5,436；远岛屋顶为 86，山尖为 12。同次已输出东西岸 L1、L2 四组网格。[回放入口](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/run.py) · [基线输出](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/base/java.log)

`6ae474d` 已按冻结子记录恢复暴露实心格边缘，`912ed2a` 与 `be34a70` 已恢复单位间距的凹窗，`4332496` 已验证指定屋顶薄玻璃开口。以上属于基线已有修订。[轮廓记录](evidence/distant-surfaces/shape.md) · [凹窗记录](evidence/distant-surfaces/recessed-windows.md) · [薄窗原帧](evidence/visuals/4332496-roof.md)

**当前进度**。总控安排 A 组正式 256 档基线，E 已暂停编译、批量读取和图像处理。高楼与红桥的源三角形、相位、原图已落盘；待放行后将对照冻结 L0 的具体坐标，量化仍存在的误差。B1、B2、B5、E1、E2 待同包实机验收。路线见[高楼动态机位](evidence/visuals/342a531-tower-video.md)及[红桥与林线机位](evidence/visuals/README.md)。
