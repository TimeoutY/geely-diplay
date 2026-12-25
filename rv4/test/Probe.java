import com.shilapi.xcertplay.media.*;
import com.shilapi.xcertplay.orchestration.CarPlayController;
import com.shilapi.xcertplay.airplay.*;
import java.util.*;
import java.util.concurrent.*;
public class Probe {
 public static CarPlayVideoLayout contentRect(com.shilapi.xcertplay.CarPlayHostActivity a,int width,int height){return new CarPlayVideoLayout(0,0,width,height);}
 public static long time=5000000000L;
 public static long nanoTime(){return time;}
 static List<Integer> decoded=new ArrayList<>();static int reset,fail,tests;
 public static void recover(VideoDecoder d,String why){d.referenceChain.reset();reset++;}
 public static void feed(VideoDecoder d,byte[] bytes){
   if(d.referenceChain.accepts(bytes,VideoCodec.H264)){decoded.add((int)bytes[5]);d.referenceChain.onQueued();}
 }
 public static void releaseDecoder(VideoDecoder d){}
 public static void check(String desc,Object value,Object expect){tests++;boolean ok=value.equals(expect);if(!ok)fail++;System.out.println((ok?"PASS ":"FAIL ")+desc+" got="+value+" want="+expect);}
 static VideoDecoder decoder(){
  var d=new VideoDecoder();d.queue=new VideoDecodeQueue();d.referenceChain=new VideoReferenceChain();d.referenceChain.onQueued();
  d.running=true; d.renderedFrameLogged=true;d.outputSurface=new android.view.Surface();d.stats=new VideoStats();d.stats.d=d;
  d.outputInfo=new android.media.MediaCodec.BufferInfo();return d;
 }
 static VideoJob.Frame frame(int id,int age,boolean idr){return new VideoJob.Frame(new byte[]{0,0,0,1,(byte)(idr?101:65),(byte)id},time-age*1000000L);}
 static void swipe(int from,int to,int n,boolean slow)throws Exception{
   var c=new CarPlayController();c.activeSession=new AirPlaySession();c.touchQueue=new ArrayDeque<>();
   var tasks=new ArrayDeque<Runnable>();
   c.touchExecutor=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new LinkedBlockingQueue<>()){
    public void execute(Runnable job){tasks.add(job);}
   };
   var host=new com.shilapi.xcertplay.CarPlayHostActivity();host.controller=c;
   var expected=new ArrayList<Integer>();expected.add(from);
   for(int i=0;i<=n+1;i++){
    int x=from+(to-from)*Math.min(i,n)/n;
    int action=i==0?0:i>n?1:2;
    if(!host.onHostTouch(new android.view.View(),new android.view.MotionEvent(action,x)))throw new AssertionError();
    if(i>0 && i<=n && (!slow||i==n))expected.add(x);
    if(!slow)tasks.remove().run();
   }
   expected.add(-1);tasks.forEach(Runnable::run);
   check("swipe "+from+"->"+to+" blocked="+slow,c.activeSession.x,expected);
 }
 static void repeatSwipe(int hz,int senderDelay) {
   var c=new CarPlayController();c.activeSession=new AirPlaySession();c.touchQueue=new ArrayDeque<>();
   var tasks=new ArrayDeque<Runnable>();
   c.touchExecutor=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new LinkedBlockingQueue<>()){
    public void execute(Runnable job){tasks.add(job);}
   };
   var host=new com.shilapi.xcertplay.CarPlayHostActivity();host.controller=c;
   int next=senderDelay,peak=0,total=0;
   for(int g=0;g<100;g++){
     int from=(g%2==0?920:100),to=1020-from,n=hz/4;
     for(int i=0;i<=n+1;i++){
       int now=g*320+i*1000/hz;
       while(next<=now){if(!tasks.isEmpty())tasks.remove().run();next+=senderDelay;}
       int x=from+(to-from)*Math.min(i,n)/n;
       host.onHostTouch(new android.view.View(),new android.view.MotionEvent(i==0?0:i==n+1?1:2,x));
       peak=Math.max(peak,tasks.size());total++;
     }
   }
   tasks.forEach(Runnable::run);
   int start=0,valid=0,gesture=0;
   var x=c.activeSession.x;
   for(int k=0;k<x.size();k++)if(x.get(k)==-1){
     int from=(gesture++%2==0?920:100);
     if(k-start>=2 && x.get(start)==from && x.get(k-1)==1020-from)valid++;
     start=k+1;
   }
   check(hz+"Hz sender="+senderDelay+"ms peakPending="+peak+" touchInputs="+total,valid,100);
 }
 public static void main(String[] args)throws Exception{
   for(int hz:new int[]{30,60,120,240})for(int delay:new int[]{5,25,70})repeatSwipe(hz,delay);
   swipe(800,10,100,true);swipe(10,800,100,true);swipe(800,10,5,false);
   var d=decoder();d.queue.offer(frame(1,450,false));d.queue.offer(frame(2,380,false));d.queue.offer(frame(3,50,false));d.queue.offer(frame(4,32,true));d.queue.offer(frame(5,5,false));d.run();
   check("fresh keyframe and successor after stall",decoded,List.of(4,5));check("single recovery",reset,1);
   d=decoder();decoded.clear();d.queue.offer(frame(1,320,false));d.queue.offer(frame(2,35,false));d.run();check("no broken P-frame",decoded,List.of());
   d=decoder();decoded.clear();d.queue.offer(frame(1,142,false));d.queue.offer(frame(2,77,false));d.run();check("normal prediction chain",decoded,List.of(1,2));
   for(int step:new int[]{3,16,17,33,34}){
    d=decoder();var codec=new android.media.MediaCodec();
    for(int i=0;i<8;i++)d.queue.offer(frame(i,0,false));
    for(int i=0;i<8;i++){d.queue.poll(0);codec.next=i;d.drainOutput(codec);time+=step*1000000L;}
    check("decoded burst "+step+"ms",codec.shown,step==3?List.of(0,6,7):List.of(0,1,2,3,4,5,6,7));check("buffers released",codec.released,8);
   }
   System.out.println(tests+" checks, "+fail+" failed");if(fail!=0)System.exit(1);
 }
}
