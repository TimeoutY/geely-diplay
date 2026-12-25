import java.io.*;
import java.util.*;
import org.jf.dexlib2.*;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.writer.pool.DexPool;
class Merge {
 public static void main(String[] args)throws Exception{
  Opcodes ops=Opcodes.forApi(19);
  DexFile old=DexFileFactory.loadDexFile(new File(args[0]),ops);
  Map<String,ClassDef> changed=new HashMap<>();
  for(ClassDef c:DexFileFactory.loadDexFile(new File("changes.dex"),ops).getClasses())changed.put(c.getType(),c);
  if(changed.size()!=3)throw new AssertionError();
  DexPool pool=new DexPool(ops);
  for(ClassDef c:old.getClasses()){
   ClassDef replacement=changed.remove(c.getType());
   pool.internClass(replacement==null?c:replacement);
  }
  if(!changed.isEmpty())throw new AssertionError();
  pool.writeTo(new org.jf.dexlib2.writer.io.FileDataStore(new File("classes2.dex")));
 }
}
