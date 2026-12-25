package com.shilapi.xcertplay.media;
public class VideoStats{
 public VideoDecoder d;
 public String logIfDue(){if(d.queue.queuedFrames()==0)d.running=false;return null;}
 public void onQueueWait(long x){} public void onDecoded(long x){} public void onDropped(){} public void onRendered(){}
}
