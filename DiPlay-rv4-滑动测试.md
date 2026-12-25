# DiPlay RV4 滑动与显示测试

适配吉利帝豪 GL 车机 Android 4.4.2。以本机 RV3 安装包为基础，保留原有音频、连接、配对逻辑和显示设置。版本 0.2.13-H52-P21-rv4（43），与 RV3 的包名和签名一致，可覆盖安装。与 RV2 的包名不同，若同时装有 RV2，先停止旧版，避免两个版本同时连接。此包保留原有认证资源，仅供本地实车测试，请勿公开分发。

## 复现及修改

- 旧版发送线程忙时，触点编号相同且处于按下状态就可能合并。模拟从横坐标 800 左滑到 10，旧版只发送 10 和抬起。新版向控制器传递实际触摸动作，只合并连续的移动，保留按下、最后移动、抬起及取消事件。
- 旧版处理超过 250 毫秒的过期画面时，会清掉后面刚到的关键帧。新版只跳过过期帧，同一段积压只进入一次恢复，等待有效关键帧后才接受依赖帧。
- 解码后若仍有至少两帧在排队，距上次送显不足 16 毫秒就略过本次中间画面的显示。保留解码依赖和队尾，不主动降低设置的帧率或分辨率。解码器输入槽忙时，每轮等待上限从 10 毫秒改为 2 毫秒，以便更快检查待显示画面。该数值并非端到端延迟。

## 验证

把新旧 APK 中的相关 DEX 方法转换到 JVM，以模拟的 Android 触摸、发送线程、播放器和解码输出进行对照。运行了实际触摸入口、坐标映射、队列合并、视频任务循环、参考帧判断和送显选择。未连接车机或 iPhone，未执行硬件解码或测量实车帧率。原始视频展示音乐页面，无法量出滑动延迟。

| 检查 | RV3 | RV4 |
|---|---:|---:|
| 全部模拟检查通过数 | 17/29 | 29/29 |
| 60 Hz 触摸，模拟每 25 毫秒发送一次，100 次左右滑动保留起止和抬起 | 60 | 100 |
| 过期帧之后保留新关键帧及其后一帧 | 0/2 | 2/2 |
| 模拟连续 8 帧、间隔 16、17、33、34 毫秒，每组提交显示数 | 8 | 8 |

12 组压力场景各 100 次滑动，RV4 共 1,200 次均保留起点、终点和抬起。此指标不代表实车滑动成功率。签名、压缩包完整性和 zipalign 检查通过。与 RV3 对比，反汇编后的类只有 CarPlayHostActivity、CarPlayController、VideoDecoder 有差异。

## 实车验证建议

停车后确认打开的是 DiPlay RV4。先保持原来的分辨率和帧率，在 CarPlay 应用列表连续左右滑动，再试地图拖动。观察手指移动时是否跟手、抬手后是否还在补画面，以及诊断栏的接收帧率、显示帧率、解码耗时、网络抖动和恢复次数。若仍有延迟，拍下手指和顶部诊断栏同时入镜的滑动过程，便于区分触控上报、无线传输和车机解码。

## RV4 模拟输出

```text
PASS 30Hz sender=5ms peakPending=1 touchInputs=900 got=100 want=100
PASS 30Hz sender=25ms peakPending=1 touchInputs=900 got=100 want=100
PASS 30Hz sender=70ms peakPending=3 touchInputs=900 got=100 want=100
PASS 60Hz sender=5ms peakPending=1 touchInputs=1700 got=100 want=100
PASS 60Hz sender=25ms peakPending=2 touchInputs=1700 got=100 want=100
PASS 60Hz sender=70ms peakPending=3 touchInputs=1700 got=100 want=100
PASS 120Hz sender=5ms peakPending=1 touchInputs=3200 got=100 want=100
PASS 120Hz sender=25ms peakPending=2 touchInputs=3200 got=100 want=100
PASS 120Hz sender=70ms peakPending=3 touchInputs=3200 got=100 want=100
PASS 240Hz sender=5ms peakPending=2 touchInputs=6200 got=100 want=100
PASS 240Hz sender=25ms peakPending=2 touchInputs=6200 got=100 want=100
PASS 240Hz sender=70ms peakPending=3 touchInputs=6200 got=100 want=100
PASS swipe 800->10 blocked=true got=[800, 10, -1] want=[800, 10, -1]
PASS swipe 10->800 blocked=true got=[10, 800, -1] want=[10, 800, -1]
PASS swipe 800->10 blocked=false got=[800, 642, 484, 326, 168, 10, -1] want=[800, 642, 484, 326, 168, 10, -1]
PASS fresh keyframe and successor after stall got=[4, 5] want=[4, 5]
PASS single recovery got=1 want=1
PASS no broken P-frame got=[] want=[]
PASS normal prediction chain got=[1, 2] want=[1, 2]
PASS decoded burst 3ms got=[0, 6, 7] want=[0, 6, 7]
PASS buffers released got=8 want=8
PASS decoded burst 16ms got=[0, 1, 2, 3, 4, 5, 6, 7] want=[0, 1, 2, 3, 4, 5, 6, 7]
PASS buffers released got=8 want=8
PASS decoded burst 17ms got=[0, 1, 2, 3, 4, 5, 6, 7] want=[0, 1, 2, 3, 4, 5, 6, 7]
PASS buffers released got=8 want=8
PASS decoded burst 33ms got=[0, 1, 2, 3, 4, 5, 6, 7] want=[0, 1, 2, 3, 4, 5, 6, 7]
PASS buffers released got=8 want=8
PASS decoded burst 34ms got=[0, 1, 2, 3, 4, 5, 6, 7] want=[0, 1, 2, 3, 4, 5, 6, 7]
PASS buffers released got=8 want=8
29 checks, 0 failed

```

## 应用包差异

基于 RV3 的 classes2.dex，使用 baksmali 2.5.2 以 API 19 导出。以下保留重新汇编前的改动。

```diff
--- a/com/shilapi/xcertplay/CarPlayHostActivity.smali
+++ b/com/shilapi/xcertplay/CarPlayHostActivity.smali
@@ -26906,5 +26906,7 @@
     if-eqz v4, :cond_e3

-    invoke-virtual {v4, v2}, Lcom/shilapi/xcertplay/orchestration/CarPlayController;->sendTouch(Ljava/util/List;)Z
+    invoke-virtual {p2}, Landroid/view/MotionEvent;->getActionMasked()I
+    move-result v5
+    invoke-virtual {v4, v2, v5}, Lcom/shilapi/xcertplay/orchestration/CarPlayController;->sendTouch(Ljava/util/List;I)Z

     move-result v3
--- a/com/shilapi/xcertplay/media/VideoDecoder.smali
+++ b/com/shilapi/xcertplay/media/VideoDecoder.smali
@@ -113,5 +113,5 @@
 .field private static final Companion:Lcom/shilapi/xcertplay/media/VideoDecoder$Companion;

-.field public static final INPUT_TIMEOUT_US:J = 0x2710L
+.field public static final INPUT_TIMEOUT_US:J = 0x7d0L
     .annotation runtime Ljava/lang/Deprecated;
     .end annotation
@@ -144,4 +144,6 @@

 .field private lastConfig:Lcom/shilapi/xcertplay/media/VideoJob$Config;
+
+.field private lastShownNs:J

 .field private lastKeyFrameRequestNs:J
@@ -1690,8 +1692,9 @@
     if-eqz v11, :cond_2d

-    const/4 v9, 0x1
+    invoke-direct {v1}, Lcom/shilapi/xcertplay/media/VideoDecoder;->shouldPresent()Z
+    move-result v9

     .line 1005
-    .local v9, "render":Z
+    .local v9,  "render":Z
     :cond_2d
     invoke-virtual {v2, v7, v9}, Landroid/media/MediaCodec;->releaseOutputBuffer(IZ)V
@@ -2497,5 +2500,5 @@

     .line 937
-    const-wide/16 v0, 0x2710
+    const-wide/16 v0, 0x7d0

     invoke-virtual {p0, v0, v1}, Landroid/media/MediaCodec;->dequeueInputBuffer(J)I
@@ -3169,7 +3172,8 @@

     .line 739
-    iget-object v1, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->queue:Lcom/shilapi/xcertplay/media/VideoDecodeQueue;
-
-    invoke-virtual {v1}, Lcom/shilapi/xcertplay/media/VideoDecodeQueue;->discardFrames()V
+    iget-object v1, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->referenceChain:Lcom/shilapi/xcertplay/media/VideoReferenceChain;
+    invoke-virtual {v1}, Lcom/shilapi/xcertplay/media/VideoReferenceChain;->getNeedsKeyFrame()Z
+    move-result v1
+    if-nez v1, :goto_78

     .line 740
@@ -3967,2 +3971,29 @@
     return-void
 .end method
+
+.method private final shouldPresent()Z
+    .registers 8
+    invoke-static {}, Ljava/lang/System;->nanoTime()J
+    move-result-wide v0
+    iget-wide v2, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->lastShownNs:J
+    const-wide/16 v4, 0x0
+    cmp-long v6, v2, v4
+    if-eqz v6, :show
+    sub-long v2, v0, v2
+    const-wide/32 v4, 0xf42400
+    cmp-long v6, v2, v4
+    if-gez v6, :show
+    iget-object v2, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->queue:Lcom/shilapi/xcertplay/media/VideoDecodeQueue;
+    invoke-virtual {v2}, Lcom/shilapi/xcertplay/media/VideoDecodeQueue;->queuedFrames()I
+    move-result v2
+    const/4 v3, 0x2
+    if-lt v2, v3, :show
+    iget-object v2, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->stats:Lcom/shilapi/xcertplay/media/VideoStats;
+    invoke-virtual {v2}, Lcom/shilapi/xcertplay/media/VideoStats;->onDropped()V
+    const/4 v2, 0x0
+    return v2
+    :show
+    iput-wide v0, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->lastShownNs:J
+    const/4 v2, 0x1
+    return v2
+.end method
--- a/com/shilapi/xcertplay/orchestration/CarPlayController.smali
+++ b/com/shilapi/xcertplay/orchestration/CarPlayController.smali
@@ -576,4 +576,6 @@
 .field private final touchExecutor:Ljava/util/concurrent/ExecutorService;

+.field private lastTouchAction:I
+
 .field private final touchQueue:Ljava/util/ArrayDeque;
     .annotation system Ldalvik/annotation/Signature;
@@ -18430,15 +18432,13 @@

 .method public final sendTouch(Ljava/util/List;)Z
-    .registers 14
-    .param p1, "contacts"    # Ljava/util/List;
-    .annotation system Ldalvik/annotation/Signature;
-        value = {
-            "(",
-            "Ljava/util/List<",
-            "Lcom/shilapi/xcertplay/airplay/AirPlayContact;",
-            ">;)Z"
-        }
-    .end annotation
-
+    .registers 3
+    const/4 v0, 0x3
+    invoke-virtual {p0, p1, v0}, Lcom/shilapi/xcertplay/orchestration/CarPlayController;->sendTouch(Ljava/util/List;I)Z
+    move-result v0
+    return v0
+.end method
+
+.method public final sendTouch(Ljava/util/List;I)Z
+    .registers 15
     const-string v0, "contacts"

@@ -18492,4 +18492,9 @@
     const/4 v7, 0x1

+    iget v8, p0, Lcom/shilapi/xcertplay/orchestration/CarPlayController;->lastTouchAction:I
+    iput p2, p0, Lcom/shilapi/xcertplay/orchestration/CarPlayController;->lastTouchAction:I
+    const/4 v9, 0x2
+    if-ne p2, v9, :cond_42
+    if-ne v8, v9, :cond_42
     if-eqz v6, :cond_42


```
