# d577541 C 组功能回归

2026-11-30。本批九次 JVM 启动均使用普通 `d577541`，SHA-256 `fcd5c4dfd56b54eaee9b6444890a970d4aa111cdb29aef104aa92e4982735a99`。产品来源 `D:/biancheng/game/Caustica-test-outputs/integration/caustica-d577541.jar`，证据根目录 `D:/biancheng/game/Caustica-test-outputs/compat-d577541`。旧世界与证据没有改写。C1 到 C4 关闭 frameStats，晴雨短跑独立开启。游戏设置、原始日志与 355 张 PNG（60,397,838 字节）均保留。

首个 JVM 于 23:14:14 启动。最后一个客户端于 23:29:04 存下全部维度并关闭 Voxy，所有本批客户端及待执行队列已清空。退出时本批新增 2,748,241,093 字节（按本证据目录的文件长度之和，扣除预备文件），比 3,000,000,000 字节预留少 251,758,907 字节。

## C1 双塔采集、卸载、改建及全新 JVM 恢复

通过。PID 28768 初测目标 (1032,12,1036)、(1064,12,1036) 均无 L0/L2 页，种子初始库为 228/28 页。建红、黄塔并卸载后，两处记录页都存在，总计 612/44 页。双塔原图在 x402 和 x443 两个 7×7 观察区的 RGB 中位数为 (210,118,119)、(239,218,146)。拆黄塔后同站位为 (209,117,118)、(180,193,191)。

冷启动 PID 30120 直接打开同一份已退出的塔档。READY 19.348 秒，19.643 秒两个目标在原版区块未加载时由 L2 宏瓦片接管。L0 和 L2 已记录红塔、黄塔原位为空气。稳态原图相应 RGB 为 (209,116,117)、(180,192,191)，只见红塔。日志位于 `candidate-live/{live,cold}.stdout.log`，原图为 `candidate-live/screenshots/{candidate-live-double,candidate-live-single,candidate-live-cold-cold}.png`。

## C2 关闭采集与维度

通过。PID 31852 使用单红塔档的独立副本。新地点 (1320,−62,1288) 三次磁盘检查均无目标 L0/L2 页，全库仍为 612/44。在场原版地形读到泥土，退出加载范围后无新增远景几何。旧红塔仍可见。

末地与回主世界分别取得 78 和 90 张序号连续的 PNG。末地首张世界帧 `dim-frame-01-0001.png` 是 RT 7304，距首个记录约 52.34 ms。从该图到末地序列结束，旧塔区相对两侧天空的最大通道均值绝对差为 0.19/255。末地 L0/L2 库均为零，首张世界图未见旧塔。回主世界首张世界帧为 `dim-frame-02-0002.png`，最终仅恢复主世界红塔。原图在 `candidate-off/screenshots/`，坐标、页检查与首帧时间在 `candidate-off/off-dimensions.stdout.log`。

## C3 可选依赖移除后的近景 RTX 与水

通过。两份 OSHACRA 均来自冻结副本。有模组 PID 10756，无 Voxy/Sodium PID 4076 均成功启用近景 RT 和 427×240 → 854×480 的 RR，后者 38,437 条类加载记录无 Voxy、Sodium 和 VoxyWorldTerrain 实现类。近水 39°、4° 原图均是同机位，移除可选模组后仍有近水和阶梯海床。有 Voxy 时的远方建筑倒影随远地形移除而消失。

无模组第一趟远岸原图实际 yaw −2.25001°、pitch −5.000005°，这张图及原始日志留在 `candidate-no-mods`。同一普通包的独立冻结副本 PID 35232 在固定相机角度后补拍三张。实际眼位 (−27234.5,127.62,36316.5)、yaw 90°、pitch 13° 与有模组原图匹配。补拍可见近景边界，远岸不再出现。补拍类加载记录 37,161 条，同样无可选实现类。有效配对为 `candidate-island/screenshots/horizon.png` 与 `candidate-no-mods-horizon-retry/screenshots/horizon-recheck-0.png`，近水配对仍用初次两实例的 `near-water.png` 与 `near-water-raised.png`。

## C4 接管材质

指定立面通过。独立冻结副本视距 3、8 的取景均为 (−27680.5,123.62,36412.5)、yaw −165.4034°、pitch −16.2315°，输出 1920×1080。桦树叶、玻璃板、黑混凝土三处目标区段在视距 3 为 Voxy 细分段，在视距 8 为原版。两张图保留窗框、窗格与白色阳台，旧亮绿横条选区 (955,401) 至 (1007,421) 内过滤后的绿色像素率均为 0。立面区域仍有可见几何与细节差异，其 RGB 平均绝对差为 6.43/255。原图为 `facade-v3/screenshots/c4-facade.png` 和 `facade-v8/screenshots/c4-facade.png`，取景与区段状态在对应 `facade.stdout.log`。

## frameStats 晴雨与发布

失败，普通包存在一个可选统计的产品回归。PID 36516 初始正常输出 RT，23:28:41 在 `RtTerrain.staticInstances:252` 记录未注册的 `voxyFineInstancesOmitted` 时抛出 `IllegalArgumentException`，RT 随即回退到原版。该计数器仅在省略至少一个 Voxy 细分段实例时进入名称查找。客户端继续执行输入、保存全部维度并正常退出，验证脚本识别回退后报错。根因在 `d577541` 的统计名称注册，作用域中的四项 CSV 列均已存在。

`frame-stats/rt-frame-stats/frame.csv` 共 2,862 行。光源发布列有 3 个正值，末次在 2249。主、次光线和天气列各有 25 个正值，末次均在第 140 行。晴天标记区间为 796–1382，雨天为 2225–2837。去掉边界四帧后，两段各有一次光源发布正值，主、次光线和天气列均无正值。晴雨原图拍到的是回退后的原版路径，本次无法验证 RT 晴雨行为。保留 `frame-stats/client.log`（346 行开始是错误栈）、`frame-stats/rt-frame-stats/frame.csv`、四张晴雨原帧和 `queues/frame-stats.txt`。本批停在该证据位置。

## 原始失败证据 SHA-256

- `frame-stats/client.log` `a46c35354fe79ee59f34b63c9e7b21ac8c859d54501a9bab1a0db9d3d4c5d5ca`
- `frame-stats/rt-frame-stats/frame.csv` `e52bbc64ae7c4110b0945e0848d04e1e5cce40190c757ce33e5938ff51ed9721`
- `frame-stats/logs/latest.log` `abf80baaf6795ac824221a523ba1bf33d0d60f8f9f4a178303661a4f48dce478`
- `queues/frame-stats.txt` `c8aa519d8cbdf9c4016ca20981247000071421b2b407e9f85000cf78266d63f7`
