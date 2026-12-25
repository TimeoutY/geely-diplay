import com.shilapi.xcertplay.media.*;
import java.util.*;
class Test {
 static int count,fail;
 static void check(String title,long got,long expected){
   count++; if(got!=expected)fail++;
   System.out.println((got==expected?"PASS":"FAIL")+" "+title+" expected="+expected+" actual="+got);
 }
 static void packets(int expected,int... values){
   var g=new RtpSequenceGaps();
   for(int v:values) g.onSequence(v);
   check("RTP missing "+Arrays.toString(values),g.getLost(),expected);
 }
 static void audio(int remaining) {
   var r=new AudioRenderer(); r.track=new android.media.AudioTrack(); r.mappedChannel=AudioChannel.MEDIA;
   r.bytesPerSecond=192000; r.playbackStarted=true; r.bufferProgress=new AudioBufferProgress(4);
   r.bufferProgress.written(4800*4); r.track.frame=4800-remaining; r.cushion=new AudioCushionMeter();
   r.sampleCushion();
   check("ms lower bound "+remaining, r.cushion.minMs(),remaining/48);
   check("empty buffer events at "+remaining+" queued frames (48 kHz)",r.cushion.getStarves(),remaining==0?1:0);
 }
 public static void main(String[] args) throws Exception {
   packets(0,100,101,102); packets(1,100,102,103); packets(0,65534,65535,0,1); packets(0,100,101,101,102);
   packets(0,100,102,101,103); packets(0,65534,0,65535,1);
   packets(0,100,103,101,101,102,102,103);
   packets(1,100,104,101,103,103);
   packets(1,100,102,97);
   packets(0,65535,1,0);
   packets(0,65533,0,65534,65535);
   packets(0,65532,2,1,0,65534,65533,65535);
   var gaps=new RtpSequenceGaps();
   gaps.onSequence(100);gaps.onSequence(102);gaps.roll();
   gaps.onSequence(101);check("late after roll",gaps.getLost(),0);
   gaps.onSequence(104);check("real gap across roll",gaps.getLost(),1);
   for(int n:new int[]{0,1,24,47,48,96,480})audio(n);
   var meter=new AudioCushionMeter();meter.sample(0);meter.sample(0);
   check("one dry interval",meter.getStarves(),1);
   meter.roll();meter.sample(0);check("dry spans roll",meter.getStarves(),0);
   meter.sample(3);meter.sample(0);check("new dry interval",meter.getStarves(),1);
   var b=MediaAudioBuffer.INSTANCE;
   check("reported capacity",b.trackCapacityBytes(1024,512,4,8192,128),4096);
   check("fallback capacity",b.trackCapacityBytes(0,512,4,8192,128),2048);
   check("requested capacity",b.trackCapacityBytes(0,0,4,8192,128),8192);
   check("minimum capacity",b.trackCapacityBytes(0,0,4,32,128),128);
   var nav=new NavMixBus(()->10000000000L,s->kotlin.Unit.INSTANCE); var host=new Object(); nav.attachHost(host,48000,2);
   byte[] pcm=new byte[1920]; Arrays.fill(pcm,(byte)12); byte[] initial=pcm.clone();
   nav.processHost(host,pcm,0,pcm.length);check("idle nav leaves PCM unchanged",Arrays.equals(initial,pcm)?1:0,1);
   nav.onRemoteDuck(0.25,0L);nav.processHost(host,pcm,0,pcm.length);check("nav attenuation changes PCM",Arrays.equals(initial,pcm)?1:0,0);
   nav.onRemoteUnduck(0L);for(int i=0;i<150;i++){pcm=initial.clone();nav.processHost(host,pcm,0,pcm.length);}
   check("music gain restored",Arrays.equals(initial,pcm)?1:0,1);
   System.out.println("cases="+count+" failed="+fail);
 }
}
