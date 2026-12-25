import java.io.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.writer.pool.DexPool;
public class Merge {
 public static void main(String[] args)throws Exception{
  Opcodes ops=Opcodes.forApi(19);
  DexFile old=DexFileFactory.loadDexFile(new File(args[0]),ops);
  ClassDef patch=DexFileFactory.loadDexFile(new File("audio.dex"),ops).getClasses().iterator().next();
  if(!patch.getType().equals("Lcom/shilapi/xcertplay/media/AudioRenderer;")) throw new AssertionError();
  DexPool pool=new DexPool(ops); int replaced=0;
  for(ClassDef c:old.getClasses()){
   if(c.getType().equals(patch.getType())){pool.internClass(patch);replaced++;}
   else pool.internClass(c);
  }
  if(replaced!=1) throw new AssertionError();
  pool.writeTo(new org.jf.dexlib2.writer.io.FileDataStore(new File("classes2.dex")));
  System.out.println("Classes "+old.getClasses().size()+" replaced "+replaced);
 }
}
