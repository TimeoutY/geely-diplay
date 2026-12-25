import com.shilapi.xcertplay.media.*;
import java.util.concurrent.LinkedBlockingQueue;
class Recovery {
 static int count, failures;
 static void test(int api, AudioChannel channel,int remaining,boolean pending,boolean underrun,boolean expect){
  android.os.Build.VERSION.SDK_INT=api;
  AudioRenderer r=new AudioRenderer();
  r.mappedChannel=channel;
  r.playbackStarted=true;r.fadeApplied=true;r.prebufferBytes=96000;
  r.bufferProgress=new AudioBufferProgress(4);r.bufferProgress.written(96000);
  r.bytesPerSecond=192000;r.cushion=new AudioCushionMeter();
  r.track=new android.media.AudioTrack();r.track.frame=24000-remaining;
  r.track.underruns=underrun?1:0;
  r.queue=new LinkedBlockingQueue();if(pending)((LinkedBlockingQueue)r.queue).offer(new Object());
  for(int tick=0;tick<10;tick++)r.maintainPlaybackBuffer();
  boolean ok=r.track.pauses==(expect?1:0)&&r.playbackStarted!=expect&&r.rebufferCount==(expect?1:0)
    &&r.prebufferBytes==(expect?0:96000)&&r.fadeApplied!=expect;
  count++;if(!ok) failures++;
  System.out.printf("%s sdk=%d %s remaining=%d pending=%s underrun=%s expectRebuffer=%s pauses=%d fadeReady=%s%n",ok?"PASS":"FAIL",api,channel,remaining,pending,underrun,expect,r.track.pauses,!r.fadeApplied);
 }
 static Object nullPacket(){return new Object();}
 public static void main(String[] args) {
   for (int sdk:new int[]{18,19,23,24,33}){
    test(sdk,AudioChannel.MEDIA,0,false,false,sdk<24);
    test(sdk,AudioChannel.MEDIA,1,false,true,false);
    test(sdk,AudioChannel.MEDIA,0,true,true,false);
    for(var c:AudioChannel.values())if(c!=AudioChannel.MEDIA)test(sdk,c,0,false,true,false);
    if(sdk>=24)test(sdk,AudioChannel.MEDIA,0,false,true,true);
   }
   System.out.println(count+" scenarios "+failures+" failures");
   if(failures>0)System.exit(1);
 }
}
