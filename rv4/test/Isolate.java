import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
class Isolate implements Opcodes {
 public static void main(String[] args)throws Exception {
   keep("CarPlayHostActivity","menuOpen|gesture.*|controller|touchOutsideContent","onHostTouch|motionEventName");
   keep("orchestration/CarPlayController","activeSession|closed|coalescedTouchMoves|touchExecutor|touchQueue|lastTouchAction","sendTouch.*");
   keep("media/VideoDecoder","running|queue|referenceChain|lastConfig|stats|decoder|outputSurface|report|renderedFrameLogged|outputInfo|lastShownNs","run|drainOutput|shouldPresent");
 }
 static void keep(String path,String fields,String methods)throws Exception{
   String name="com/shilapi/xcertplay/"+path;
   ClassNode n=new ClassNode();
   new ClassReader(Isolate.class.getResourceAsStream("/"+name+".class")).accept(n,0);
   n.superName="java/lang/Object"; n.access=ACC_PUBLIC; n.interfaces.clear();
   n.fields.removeIf(f->!f.name.matches(fields));n.fields.forEach(f->{f.access=ACC_PUBLIC; f.signature=null;});
   n.methods.removeIf(m->!m.name.matches(methods));
   for(var m:n.methods){
    m.access=(m.access&ACC_STATIC)|ACC_PUBLIC;
    for(var op:m.instructions)if(op instanceof MethodInsnNode t){
     if(t.owner.equals("java/lang/System")&&t.name.equals("nanoTime"))t.owner="Probe";
     if(t.owner.equals(name)&&t.name.matches("contentRect|feed|recover|releaseDecoder|configureDecoder|changeSurface|requestKeyFrameIfDue|logOutputFormat")){
      t.setOpcode(INVOKESTATIC);t.owner="Probe";t.desc="(L"+name+";"+t.desc.substring(1);
     }
    }
   }
   ClassWriter w=new ClassWriter(0);n.accept(w);
   MethodVisitor mv=w.visitMethod(ACC_PUBLIC,"<init>","()V",null,null);
   mv.visitCode();mv.visitVarInsn(ALOAD,0);mv.visitMethodInsn(INVOKESPECIAL,"java/lang/Object","<init>","()V",false);
   mv.visitInsn(RETURN);mv.visitMaxs(1,1);mv.visitEnd();w.visitEnd();
   Path p=Path.of(name+".class");Files.createDirectories(p.getParent());Files.write(p,w.toByteArray());
 }
}
