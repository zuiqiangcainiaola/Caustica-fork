# Voxy 远景表面与运动交界

## 12 月 2 日候选

供 B 配对的[独立候选 JAR](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/caustica-a097df5-surface.jar) 已就绪。当前 E 分支为 `codex/voxy-surface-a097df5`，工作树干净，提交链为 **`a097df5 → 8b520d7 → ff5fe9b`**。候选 21,494,010 字节，SHA-256 为 `b170d9f23c29ccdcad7c0256b12d227185672d76327a2c4199eedd75abe335fe`。公共对照包复核为 `8df32b9357403200ab0f396fb860a77552f026379cbf4e05aa48e8cf0ce0bfec`。[包收据与替换条目](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/package.json)

基于公共包只替换了重新编译的 `VoxyMacroShape.class`、`VoxyRecords.class` 和 `VoxyWorldTerrain.class`。382 项 CRC 全通过，另 379 项逐字节一致。直接加载候选 JAR 后，36 项定向测试全过，17 组瓦片及相位重放的 58,597 个四边形与验证过的编译输出逐面一致（位置、法线、标志与材质）。独立候选未集成到主分支。E 构建目录全部 264 个文件共 68,444,482 字节，本批预算为 350 MB。[包内 JUnit](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/jar-tests.log) · [包内逐片计数](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/jar-replay/counts.json) · [网格器类加载来源](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/jar-replay/java.log)

首轮冻结链 `342a531 → 180dbe4 → dc1d1a2` 保存在 `codex/voxy-frozen-surface-detail`。将两笔提交依序摘到 `a097df5` 后，三份产品源码和一份测试与 `dc1d1a2` 逐字一致。`git merge-base --is-ancestor a3017eb ff5fe9b` 返回 1，原诊断分支仍指向 `a3017eb`，其诊断包 SHA-256 复核为 `3b3ca0f6f61d947dad9fad9b0f00697046d7cddaaef934cb9a51603ccd00cefe`。本轮实机矩阵继续使用总控的 `a097df5` 原包。

1. `180dbe4` 修复精确 L0 绊线被撑成整块墙的问题。已有独立实验 `f094fe1` 仅针对含窗的混合近层及 L2 分支，从未合入 `342a531`。这次也覆盖纯 L1 接管；聚合记录中的代表方块仍可代表邻近实物。
2. `dc1d1a2` 修复 L2/L3 发布时凹窗前方重新出现的四格厚遮挡。在已记录窗片的 16³ 分区内，L3 外露干燥表面查两格间距的 L1 占据，L2 继续用已有的一格间距；缺少细页时沿用粗记录。窗台和外墙同用实际生成的地形三角形。

### 高楼前后差异

固定 `342a531` 的实际眼位，每帧向东西两片立面合计发出 1,056 条射线，采样目标为 X=−27661…−27629、Y=136…167、Z=36323 的格中心。以冻结 L0 的原版烘焙三角形首面为参照，按世界 Z 量误差。

- F2047 超过一格的射线从 **579 降至 230**，500 条更贴近参照；F2048 从 **509 降至 182**，399 条更贴近。两个静态相位的这些样本均无深度误差增大。F2048 对准灰色外墙的一条射线原先撞在已录空气内的 Z=36332，新面在 Z=36329，与原版模型首面相同。
- 把眼位固定在 F2047，再发布 F2048 的网格，**超过一格的跳变从 171 条降至 55 条**。1,056 条射线的深度变化绝对值总和从 391.70 降至 241.65 格。160 条跳变减小，102 条增大。预期回程能看到楼面较少成片前凸或缩入，仍需实拍核对剩余局部跳变。
- 历史停稳 F1170 复用该帧自己的相机与相位。超过一格的首面误差从 46 条降至 23 条。瞄准窗格 `(-27649,138,36323)` 时，绊线所在格 `(-27650,138,36329)` 原先把窗面顶到 Z=36330，现为 36329，原版薄玻璃外面在 36328.5625。
- F2047 两片合计三角形 21,574→20,514，上传数组 1,473,224→1,402,496 字节。F2048 为 25,346→23,776，1,728,248→1,624,004 字节。两帧的冻结原始记录查询分别从 178,455→149,559 次、179,575→152,950 次。此处计算四个数组的长度，实际 GPU 耗时及动态画面待实测。[逐射线差异](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/a097-surface/comparison.json) · [a097df5 原包网格](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/a097-control/java.log) · [独立候选网格](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/a097-surface/java.log)

![历史原帧与 a097df5 底包、E 候选的离线立面深度误差](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/tower-depth.png)

### 红桥、屋顶与树线

红桥铁栏杆所在近段 F671 的 601 个四边形、远段的 2,718 个四边形及两处岸线 L1/L2 四组输出已逐面比对，两版的顶点位置、法线、标志和对应材质一致。冻结参照下，远岛屋顶、A128 云杉、A256 山尖三片的西向轮廓各与 L0 相差 **103、40、14** 个单位格，三片各有 4,096 个可查样本。此版已定位这三处稳定 L4 的四格轮廓误差，高楼修订未消除它们。[云杉与屋顶实拍地标](evidence/performance/baseline.md) · [正式包对照网格](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/a097-control/java.log)

**实拍交接**。E 离线验证完成，未启动客户端。B 先拍公共 `a097df5` 高楼同机位，再按总控时段复拍 E 候选。待两包原生、DLSS-RR 的连续帧、停稳与来源对上后，由总控决定整合。B1、B2、B5、E1、E2 保留待验。

**B 的高楼取景**。用原版视距 8、Voxy 128、1080p、1 SPP、4 次反弹与固定曝光。先用 `tower-edge-384` 慢速双向跨过外墙窗列的 L2/L3 交界，核对进、中、出及停稳画面。回程眼位参照为 F2047 的 `(-27680.5,123.6200,36686.6133)`、yaw −176.1331°、pitch −4.45466°，和 F2048 的 `(-27680.5,123.6200,36684.2379)`、yaw −176.1088°、pitch −4.4825°。用两次复拍各自 TSV 的实际相位配对；给 `(-27647,136,36323)` 对应灰墙及同排窗带留未缩放裁区。动态样本另外保留连续发布前后帧。原生与 RR 分开记录。

## 原帧与复现入口

E 工作树在 `D:/biancheng/game/Caustica-test-outputs/worktrees/E`。本地分支 `codex/voxy-frozen-surface-detail` 从 `342a531` 分出。原分支 `codex/diag-voxy-128-opaque-merge` 指向 `a3017eb`，诊断包与原始回放保存在 [opaque-merge-128-a3017eb](D:/biancheng/game/Caustica-test-outputs/opaque-merge-128-a3017eb/package.json)。

- **高楼回程**。核过 `342a531` 原生 1920×1080 相邻原帧 F2047、F2048。两帧在楼顶可看到台阶，窗列有白灰块状分层。眼位 Z 从 36686.6133 到 36684.2379，中部观测点权重从 392 到 343。西片实际相位为 9079976509968、9079940825616，东片为 10179555246608、9079975395856。[F2047 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/screenshots/tower-full-002047.png) · [F2048 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-342a531-handoff-native-btower/screenshots/tower-full-002048.png) · [无缩放并列裁区，左为 F2047](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/tower.png)
- **红桥**。`1c21512` 的 F670、F671 是铁栏杆从细网格交给宏面的相邻原图，远桥墩在两帧均由宏瓦片提供，相位 9085206831373。它们用来定位桥面与栏杆，当前包的视觉复拍仍待安排。[F670 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-1c21512-terrain-native/screenshots/mosaic-bridge-pass-000670.png) · [F671 原图](D:/biancheng/game/Caustica-test-outputs/voxy-visuals-b/a1-1c21512-terrain-native/screenshots/mosaic-bridge-pass-000671.png)
- **冻结页回放**。从归档的 `2026-11-26/7338/build/tile-replay/pages.bin` 与 `67a9/build/voxy-performance/idmap.bin` 重建整瓦片，烘焙 1,082 个状态和 366 个精灵。类加载来源已确认为正式 `caustica-342a531.jar`。两帧高楼西片为 6,776、8,014 个三角形，东片为 14,798、17,332；红桥远片为 5,436；远岛屋顶为 86，山尖为 12。同次已输出东西岸 L1、L2 四组网格。[回放入口](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/run.py) · [基线输出](D:/biancheng/game/Caustica-test-outputs/worktrees/E/build/frozen-surface/base/java.log)

`6ae474d` 已按冻结子记录恢复暴露实心格边缘，`912ed2a` 与 `be34a70` 已恢复单位间距的凹窗，`4332496` 已验证指定屋顶薄玻璃开口。以上属于基线已有修订。[轮廓记录](evidence/distant-surfaces/shape.md) · [凹窗记录](evidence/distant-surfaces/recessed-windows.md) · [薄窗原帧](evidence/visuals/4332496-roof.md)

在 E 工作树根目录，使用 JDK 25.0.2 和既有夹具。最终输入含补充红桥、云杉地标在内，共烘焙 1,167 个状态与 394 个精灵。以下命令重建同一组离线对照。[高楼慢速及停稳机位](evidence/visuals/342a531-tower-video.md) · [红桥与林线机位](evidence/visuals/README.md)

```powershell
$e = 'build/frozen-surface'
python -X utf8 -B "$e/tree-pages.py"
python -X utf8 -B "$e/run.py" a097-control
python -X utf8 -B "$e/run.py" a097-surface
python -X utf8 -B "$e/compare.py" a097-surface
python -X utf8 -B "$e/unit.py" a097-surface
python -X utf8 -B "$e/package.py"
python -X utf8 -B "$e/figure.py"
```
