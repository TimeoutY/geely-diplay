import com.googlecode.d2j.reader.DexFileReader;
import com.googlecode.d2j.visitors.DexFileVisitor;
import com.googlecode.d2j.dex.Dex2jar;
import java.nio.file.*;
public class Extract {
 public static void main(String[] args) throws Exception {
  DexFileReader source=new DexFileReader(Path.of(args[0])){
   public void accept(DexFileVisitor v,int flags){
    int n=0;
    for(String name:getClassNames()){
     if(name.contains("xcertplay/network/PortBinding")||name.startsWith("Ljavax/jmdns/")||name.startsWith("Lorg/slf4j/")||name.contains("xcertplay/network/AirPlayPort")||name.matches("Lcom/shilapi/xcertplay/media/(AudioCushionMeter|AudioBufferProgress|RtpSequenceGaps|MediaAudioBuffer|VideoStatsBoard|AudioRenderer|AudioChannel|NavPromptState|NavMixBus|AudioChannelMapping|AudioChannelRole|VideoStats|AudioStreamType|PortableAudio)([$].*)?;"))super.accept(v,n,flags);
     n++;
    }
   }
  };
  Dex2jar.from(source).dontSanitizeNames(true).skipDebug().to(Path.of("rv.jar"));
 }
}
