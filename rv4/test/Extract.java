import com.googlecode.d2j.reader.DexFileReader;
import com.googlecode.d2j.visitors.DexFileVisitor;
import com.googlecode.d2j.dex.Dex2jar;
import java.nio.file.*;
public class Extract {
 public static void main(String[] args) throws Exception {
  DexFileReader source=new DexFileReader(Path.of(""+args[0]+"")){
   public void accept(DexFileVisitor v,int flags){
    int n=0;
    for(String name:getClassNames()){
     if(name.matches("Lcom/shilapi/xcertplay/(CarPlayHostActivity|media/(CarPlayTouchMapper|CarPlayVideoLayout.*|VideoDecoder|VideoDecodeQueue|VideoReferenceChain|VideoJob.*|VideoInputPump.*|MediaCodecSupport.*)|airplay/(AirPlayContact|VideoCodec)|orchestration/(TouchCoalescing|CarPlayController|CarPlayController[$]PendingTouch|CarPlayController[$][$]ExternalSyntheticLambda8));"))super.accept(v,n,flags);
     n++;
    }
   }
  };
  Dex2jar.from(source).dontSanitizeNames(true).skipDebug().to(Path.of("rv.jar"));
 }
}
