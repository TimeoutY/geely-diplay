from pathlib import Path
import os
src=Path(os.environ['X'])
base='Lcom/shilapi/xcertplay/'
ctrl=base+'orchestration/CarPlayController;'
video=base+'media/VideoDecoder;'
def change(s,a,b):
    assert s.count(a)==1, a
    return s.replace(a,b)
def write(name,s):
    target=Path('modified')/name
    target.parent.mkdir(exist_ok=True,parents=True)
    target.write_text(s)
name='CarPlayHostActivity.smali'
s=(src/name).read_text()
s=change(s,'    invoke-virtual {v4, v2}, '+ctrl+'->sendTouch(Ljava/util/List;)Z','''    invoke-virtual {p2}, Landroid/view/MotionEvent;->getActionMasked()I
    move-result v5
    invoke-virtual {v4, v2, v5}, '''+ctrl+'->sendTouch(Ljava/util/List;I)Z')
write(name,s)
name='orchestration/CarPlayController.smali'
s=(src/name).read_text()
s=change(s,'.field private final touchQueue:', '.field private lastTouchAction:I\n\n.field private final touchQueue:')
i=s.index('.method public final sendTouch(Ljava/util/List;)Z')
j=s.index('.end method',i)
t=s[i:j]
t=t[:t.index('    .registers')]+'''    .registers 3
    const/4 v0, 0x3
    invoke-virtual {p0, p1, v0}, '''+ctrl+'''->sendTouch(Ljava/util/List;I)Z
    move-result v0
    return v0
.end method

.method public final sendTouch(Ljava/util/List;I)Z
    .registers 15
'''+t[t.index('    const-string v0, "contacts"'):]
t=change(t,'    if-eqz v6, :cond_42', '''    iget v8, p0, '''+ctrl+'''->lastTouchAction:I
    iput p2, p0, '''+ctrl+'''->lastTouchAction:I
    const/4 v9, 0x2
    if-ne p2, v9, :cond_42
    if-ne v8, v9, :cond_42
    if-eqz v6, :cond_42''')
write(name,s[:i]+t+s[j:])
name='media/VideoDecoder.smali'
s=(src/name).read_text()
s=change(s,'.field private lastKeyFrameRequestNs:J','.field private lastShownNs:J\n\n.field private lastKeyFrameRequestNs:J')
s=change(s,'''    .line 739
    iget-object v1, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->queue:Lcom/shilapi/xcertplay/media/VideoDecodeQueue;

    invoke-virtual {v1}, Lcom/shilapi/xcertplay/media/VideoDecodeQueue;->discardFrames()V''','''    .line 739
    iget-object v1, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->referenceChain:Lcom/shilapi/xcertplay/media/VideoReferenceChain;
    invoke-virtual {v1}, Lcom/shilapi/xcertplay/media/VideoReferenceChain;->getNeedsKeyFrame()Z
    move-result v1
    if-nez v1, :goto_78''')
s=change(s,'    const/4 v9, 0x1\n\n    .line 1005\n    .local v9,','''    invoke-direct {v1}, Lcom/shilapi/xcertplay/media/VideoDecoder;->shouldPresent()Z
    move-result v9

    .line 1005
    .local v9, ''')
s+="""
.method private final shouldPresent()Z
    .registers 8
    invoke-static {}, Ljava/lang/System;->nanoTime()J
    move-result-wide v0
    iget-wide v2, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->lastShownNs:J
    const-wide/16 v4, 0x0
    cmp-long v6, v2, v4
    if-eqz v6, :show
    sub-long v2, v0, v2
    const-wide/32 v4, 0xf42400
    cmp-long v6, v2, v4
    if-gez v6, :show
    iget-object v2, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->queue:Lcom/shilapi/xcertplay/media/VideoDecodeQueue;
    invoke-virtual {v2}, Lcom/shilapi/xcertplay/media/VideoDecodeQueue;->queuedFrames()I
    move-result v2
    const/4 v3, 0x2
    if-lt v2, v3, :show
    iget-object v2, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->stats:Lcom/shilapi/xcertplay/media/VideoStats;
    invoke-virtual {v2}, Lcom/shilapi/xcertplay/media/VideoStats;->onDropped()V
    const/4 v2, 0x0
    return v2
    :show
    iput-wide v0, p0, Lcom/shilapi/xcertplay/media/VideoDecoder;->lastShownNs:J
    const/4 v2, 0x1
    return v2
.end method
"""
s=change(s,'INPUT_TIMEOUT_US:J = 0x2710L','INPUT_TIMEOUT_US:J = 0x7d0L')
s=change(s,'const-wide/16 v0, 0x2710','const-wide/16 v0, 0x7d0')
write(name,s)
