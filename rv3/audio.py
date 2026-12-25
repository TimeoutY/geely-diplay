from pathlib import Path
name = Path('com/shilapi/xcertplay/media/AudioRenderer.smali')
s = (Path('original') / name).read_text()
start = s.index('.method private final maintainPlaybackBuffer()V')
end = s.index('.end method',start)
part = s[start:end]
def replace(old,new):
    global part
    assert part.count(old)==1
    part=part.replace(old,new)
replace('    .line 1796','''    .line 1796
    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I
    const/16 v5, 0x18
    if-lt v4, v5, :check_drained_queues
''')
replace('    const/4 v4, 0x1','''    :check_drained_queues
    const/4 v4, 0x1''')
replace('    .line 1802','''    iput-boolean v8, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->fadeApplied:Z

    iget-object v1, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->cushion:Lcom/shilapi/xcertplay/media/AudioCushionMeter;
    const-wide/16 v2, 0x0
    invoke-virtual {v1, v2, v3}, Lcom/shilapi/xcertplay/media/AudioCushionMeter;->sample(J)V

    .line 1802''')
out=Path('modified')/name
out.parent.mkdir(exist_ok=True, parents=True)
out.write_text(s[:start]+part+s[end:])
