# DiPlay RV3 音乐断流恢复测试

从本机 DiPlay-rv2.apk 生成独立包 com.shihab.diplay.repair3，版本 0.2.13-H52-P21-rv3（42），桌面名 DiPlay RV3。使用本机调试签名。包内原有认证资源未改动，仅供本机车机测试，请勿公开分发。原安装及其数据保留，两个版本的设置相互独立。

## 复现和修复

视频 1798166641261.mp4 中音乐播放有波动。无法从录像直接确定系统缓冲、网络丢包或车机功放状态，也未确认拍摄时的安装版本。以下针对本机 rv2 复现的一处车机音频故障。

播放中的音乐流在音频数据和待解码包均耗尽后应重新缓冲。Android 4.4 的适配方法返回固定欠载计数 0，原程序等待计数增长，始终无法进入恢复流程。在 API 24 以下改用播放头、已写入字节和待解码队列判断。重缓冲后让第一块音频重新淡入。保留原来的缓冲设置，短尾段保留原来的等待上限，不修改蓝牙、认证和端口逻辑。

## 本机验证

从最终 APK 中取出音频类转换到 JVM，模拟 AudioTrack 和系统版本。对比同一组 32 个场景，原版 5 项失败，RV3 全通过。下方使用用户录像第 13 秒起的音频作为输入，以 48 kHz 双声道每 10 毫秒一块写入，模拟断流后恢复。记录的毫秒数是恢复播放前积累的数据时长。峰值为首 0.5 毫秒的样本绝对值。

```text
PASS threshold=300ms resumed=300ms plays=1 frames=48000 first_0.5ms_peak=1800 -> 155
PASS second gap, 10ms tail after bounded wait
PASS threshold=500ms resumed=500ms plays=1 frames=48000 first_0.5ms_peak=1800 -> 155
PASS second gap, 10ms tail after bounded wait
PASS threshold=1000ms resumed=1000ms plays=1 frames=48000 first_0.5ms_peak=1800 -> 155
PASS second gap, 10ms tail after bounded wait
```

APK 已通过 API 19 签名验证及 zipalign 校验。没有 ADB 设备，未验证真机安装、无线配对、扬声器听感。实车建议停车后先强制停止旧版，启动 DiPlay RV3，选 500 ms 缓冲，对比同一首音乐、相同路段的断续及恢复情况。若需回到旧版，先强制停止 RV3，再打开原版。

## 源码与回归

本机 DiPlay 源码为另一条 0.2.12-kitkat 开发线，已同步修复并新增测试。KitKat 包构建通过。原始测试环境下 shared 的 501 项中 494 项通过、6 项 USB 旧测试失败、1 项跳过。仅在临时副本补齐 USB 测试替身的双参数 queue 后，500 项通过、1 项跳过。

## RV2 音频方法补丁

基于原始 classes2.dex 以 baksmali 2.5.2、API 19 导出，保留此差异供后续维护。原包 SHA-256 为 be2979fe141789391b6017dd791ba27be760d3740ff4a534f9a6cef0181bcec6。

```diff
--- a/com/shilapi/xcertplay/media/AudioRenderer.smali
+++ b/com/shilapi/xcertplay/media/AudioRenderer.smali
@@ -5820,6 +5820,10 @@
     iget-boolean v3, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->playbackStarted:Z

     .line 1796
+    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I
+    const/16 v5, 0x18
+    if-lt v4, v5, :check_drained_queues
+
     sget-object v4, Lcom/shilapi/xcertplay/media/PortableAudio;->INSTANCE:Lcom/shilapi/xcertplay/media/PortableAudio;

     invoke-virtual {v4, v0}, Lcom/shilapi/xcertplay/media/PortableAudio;->underrunCount(Landroid/media/AudioTrack;)I
@@ -5830,6 +5834,7 @@

     if-le v4, v5, :cond_20

+    :check_drained_queues
     const/4 v4, 0x1

     goto :goto_21
@@ -5863,6 +5868,12 @@

     .line 1801
     iput v8, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->prebufferBytes:I
+
+    iput-boolean v8, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->fadeApplied:Z
+
+    iget-object v1, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->cushion:Lcom/shilapi/xcertplay/media/AudioCushionMeter;
+    const-wide/16 v2, 0x0
+    invoke-virtual {v1, v2, v3}, Lcom/shilapi/xcertplay/media/AudioCushionMeter;->sample(J)V

     .line 1802
     iget v1, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->rebufferCount:I
```
