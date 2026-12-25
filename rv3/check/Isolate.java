import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
class Isolate implements Opcodes {
 public static void main(String[] args)throws Exception {
   String name="com/shilapi/xcertplay/media/AudioRenderer";
   ClassNode n=new ClassNode();
   new ClassReader(Isolate.class.getResourceAsStream("/"+name+".class")).accept(n,0);
   n.access=ACC_PUBLIC; n.interfaces.clear();
   n.fields.removeIf(f->!f.name.matches("mappedChannel|track|bytesPerSecond|playbackStarted|bufferProgress|cushion|queue|underrunsAtPlaybackStart|prebufferBytes|lastPcmWriteNs|fadeApplied|rebufferCount|running|isMusicHost|firstPcmLogged|format|navMix|frameBytes|startThresholdBytes|audioFocusCoordinator|legacyTrackStreamType|report|maxWriteMs|writeErrorsThisWindow|lastWriteErrorCode|zeroWritesThisWindow|partialWritesThisWindow|totalWrittenFrames|writtenFramesThisWindow"));
   n.fields.forEach(f->f.access=ACC_PUBLIC);
   n.methods.removeIf(m->!m.name.matches("maintainPlaybackBuffer|sampleCushion|startPlayback|applyFadeIn|writeTrack"));
   n.methods.forEach(m->m.access=ACC_PUBLIC);
   ClassWriter w=new ClassWriter(0); n.accept(w);
   MethodVisitor mv=w.visitMethod(ACC_PUBLIC,"<init>","()V",null,null);
   mv.visitCode(); mv.visitVarInsn(ALOAD,0); mv.visitMethodInsn(INVOKESPECIAL,"java/lang/Object","<init>","()V",false);
   mv.visitInsn(RETURN);mv.visitMaxs(1,1);mv.visitEnd();w.visitEnd();
   Path p=Path.of(name+".class"); Files.createDirectories(p.getParent());Files.write(p,w.toByteArray());
 }
}
