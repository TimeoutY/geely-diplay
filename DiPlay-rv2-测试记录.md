# 帝豪 GL 车机 DiPlay 测试记录

2026-12-25 · 目标系统为 GKUI Android 4.4.2（API 19）

## 测试范围

本机下载目录里时间最新的 DiPlay-rv2.apk，包名为 com.shihab.diplay.repair1，版本为 0.2.13-H52-P21-rv2（41）。其 SHA-256 为 `be2979fe141789391b6017dd791ba27be760d3740ff4a534f9a6cef0181bcec6`。未确认车机实际安装版本。rv2 和前一版 rv1（下载文件名含 v1.5）均通过 API 19 的 APK 签名校验，签名一致，含 armeabi-v7a 库。签名通过不能证明能成功启动。

从 rv2 的 classes2.dex 取出相关类，用 dex-translator 2.4.39 转成 JVM 字节码在本地运行。端口测试包含真实回环绑定，并在模拟用例中替换套接字来控制异常。音频测试保留 sampleCushion 方法，模拟 AudioTrack 播放位置，直接调用计数和混音逻辑。没有连接到 ADB 设备，没有实际配对 iPhone，没有测试 MFi、无线投屏或扬声器输出。没有读取或复制认证私钥。

## 无线连接

| 位置 | 触发条件与结果 | 判断 |
|---|---|---|
| AirPlayPortSelector.tryBind | 本机回环端口被占和模拟 BindException 时均回退到 7001。模拟 7000 返回普通 SocketException 且消息含 EADDRINUSE 时直接退出。权限拒绝也按预期退出。 | 仅捕获 BindException 会漏掉另一种端口占用异常。优先处理，并保留权限等无关错误。 |
| JmDNSImpl.openMulticastSocket | 模拟 UDP 5353 独占，已启用地址复用，绑定通配地址失败一次后 JmDNS.create 抛错。 | 设备发现有独立的失败路径，切换 TCP 端口无法处理。未确认实车有独占，也未确认占用进程。 |

实车复测时先核对“关于”版本，再对照日志。如果已看到 AirPlay listener attached port=7000，应先检查 Bonjour 是否启动和 5353 绑定异常。仅凭 EADDRINUSE 文本无法确认是哪一个端口。

## 音频与导航

20 项中 15 项通过。5 项不符合下列统计口径，均涉及诊断数值。

- 按同一窗口内最终未收到的包计数，100、102、101、103 全到齐应为 0，RtpSequenceGaps 记 1。跨 65535 回绕的乱序场景也记 1。当前数值反映曾经出现过的序号缺口。
- 按缓冲耗尽计数，48 kHz 下还有 1、24、47 帧时应为 0 次。AudioRenderer.sampleCushion 先换算为整数毫秒，AudioCushionMeter 把不足 1 ms 记作 1 次欠载。无法据此断定听感有卡顿。
- 正常顺序、真实缺包、重复包、正常回绕、缓冲容量计算、导航压低音量与恢复用例通过。

## 本机旧源码

`~/Develop/project/DiPlay` 中的 KitKat 模块为 0.2.12-kitkat（2），包名为 com.shihab.diplay.kitkat。使用包含未提交改动的临时副本执行 Gradle，未改动原项目。构建期间 Gradle 自动补齐了 JDK 25、Android Build-Tools 36.0.0 及依赖。

- :kitkat:assembleDebug 构建成功，生成包通过 API 19 签名校验。:kitkat:testDebugUnitTest 没有测试用例。
- :shared:testDebugUnitTest 首轮 500 项，493 通过、6 失败、1 跳过。UsbMuxIssue100RegressionTest 的模拟对象只处理单参数 queue，实际调用了双参数方法。仅在临时副本给测试替身补上双参数重载，检查长度后委托原模拟逻辑，复跑 499 通过、1 跳过。跳过项由于本机允许通配地址与指定地址监听重叠。上述结果不能证明实车 USB 可用。
- Lint 未通过。shared 有 166 项错误，其中 152 项为 API 版本提示，12 项为权限提示，另有 2 项其他错误。kitkat 有 1 项应用商店目标 API 提示。需结合运行路径判断，不等于 167 个实车故障。

## rv2 测试输出

```text
PASS loopback conflict fallback port 7001
PASS BindException fallback port 7001
FAIL SocketException EADDRINUSE stopped: java.net.SocketException: bind failed: EADDRINUSE (Address already in use)
PASS SocketException permission denied stopped: java.net.SocketException: Permission denied
SLF4J: Failed to load class "org.slf4j.impl.StaticLoggerBinder".
SLF4J: Defaulting to no-operation (NOP) logger implementation
SLF4J: See http://www.slf4j.org/codes.html#StaticLoggerBinder for further details.
mDNS bind 0.0.0.0/0.0.0.0:5353 reuse=true
mDNS stopped: java.net.SocketException: bind failed: EADDRINUSE (Address already in use) attempts=1
PASS RTP missing [100, 101, 102] expected=0 actual=0
PASS RTP missing [100, 102, 103] expected=1 actual=1
PASS RTP missing [65534, 65535, 0, 1] expected=0 actual=0
PASS RTP missing [100, 101, 101, 102] expected=0 actual=0
FAIL RTP missing [100, 102, 101, 103] expected=0 actual=1
FAIL RTP missing [65534, 0, 65535, 1] expected=0 actual=1
PASS empty buffer events at 0 queued frames (48 kHz) expected=1 actual=1
FAIL empty buffer events at 1 queued frames (48 kHz) expected=0 actual=1
FAIL empty buffer events at 24 queued frames (48 kHz) expected=0 actual=1
FAIL empty buffer events at 47 queued frames (48 kHz) expected=0 actual=1
PASS empty buffer events at 48 queued frames (48 kHz) expected=0 actual=0
PASS empty buffer events at 96 queued frames (48 kHz) expected=0 actual=0
PASS empty buffer events at 480 queued frames (48 kHz) expected=0 actual=0
PASS reported capacity expected=4096 actual=4096
PASS fallback capacity expected=2048 actual=2048
PASS requested capacity expected=8192 actual=8192
PASS minimum capacity expected=128 actual=128
PASS idle nav leaves PCM unchanged expected=1 actual=1
PASS nav attenuation changes PCM expected=0 actual=0
PASS music gain restored expected=1 actual=1
cases=20 failed=5

```
