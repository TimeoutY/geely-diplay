import com.shilapi.xcertplay.media.*;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.Arrays;
public class Replay {
 static int peak(byte[] data) {
  int p=0;for(int i=0;i<96;i+=2)p=Math.max(p,Math.abs((short)((data[i]&255)|(data[i+1]<<8))));
  return p;
 }
 public static void main(String[] args)throws Exception {
  byte[] sample=System.in.readAllBytes();
  if(sample.length<192000)throw new AssertionError();
  android.os.Build.VERSION.SDK_INT=19;
  int fails=0;
  for(int threshold:new int[]{300,500,1000}) {
   var r=new AudioRenderer();
   r.mappedChannel=AudioChannel.MEDIA;r.frameBytes=4;r.running=true;r.firstPcmLogged=true;
   r.format=new com.shilapi.xcertplay.airplay.AudioFormat();
   r.audioFocusCoordinator=new AudioFocusCoordinator();
   r.report=s->kotlin.Unit.INSTANCE;
   r.playbackStarted=true;r.fadeApplied=true;r.prebufferBytes=threshold*192;r.startThresholdBytes=r.prebufferBytes;
   r.bufferProgress=new AudioBufferProgress(4);r.bufferProgress.written(96000);
   r.bytesPerSecond=192000;r.cushion=new AudioCushionMeter();
   r.track=new android.media.AudioTrack();r.track.frame=24000;
   r.queue=new LinkedBlockingQueue();
   for(int i=0;i<10;i++)r.maintainPlaybackBuffer();
   int first=-1,p=0;
   for(int j=0;j<100;j++){
    byte[] chunk=Arrays.copyOfRange(sample,j*1920,j*1920+1920);
    r.writeTrack(chunk,0,chunk.length);
    if(j==0)p=peak(chunk);
    if(first<0&&r.playbackStarted)first=(j+1)*10;
    r.maintainPlaybackBuffer();
   }
   boolean ok=r.track.plays==1&&r.track.pauses==1&&first==threshold&&r.track.bytes==192000&&p<peak(sample)/4;
   System.out.printf("%s threshold=%dms resumed=%dms plays=%d frames=%d first_0.5ms_peak=%d -> %d%n",ok?"PASS":"FAIL",threshold,first,r.track.plays,r.track.bytes/4,peak(sample),p);
   if(!ok)fails++;
   r.track.frame+=48000;
   r.maintainPlaybackBuffer();
   r.writeTrack(Arrays.copyOf(sample,1920),0,1920);
   boolean held=!r.playbackStarted;
   r.lastPcmWriteNs=System.nanoTime()-510000000L;
   r.maintainPlaybackBuffer();
   boolean tail=held&&r.playbackStarted&&r.track.plays==2&&r.track.pauses==2&&r.track.bytes==193920;
   if(!tail)fails++;
   System.out.println((tail?"PASS":"FAIL")+" second gap, 10ms tail after bounded wait");

  }
  if(fails>0)System.exit(1);
 }
}
