import com.shilapi.xcertplay.network.AirPlayPortSelector;
import java.net.*;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
public class Port {
 static int mode;
 public static class TestSocket extends ServerSocket {
   public TestSocket()throws IOException{}
   public void bind(SocketAddress addr)throws IOException{
    if(((InetSocketAddress)addr).getPort()==7000){
     if(mode==1)throw new BindException("Address already in use");
     if(mode==2)throw new SocketException("bind failed: EADDRINUSE (Address already in use)");
     if(mode==3)throw new SocketException("Permission denied");
    }
    super.bind(addr);
   }
 }
 static void setup() throws Exception {
   String name="com/shilapi/xcertplay/network/AirPlayPortSelector";
   ClassNode n=new ClassNode();
   new ClassReader(Port.class.getResourceAsStream("/"+name+".class")).accept(n,0);
   for(var m:n.methods)if(m.name.equals("bindPort"))for(var op:m.instructions){
    if(op instanceof TypeInsnNode t && t.desc.equals("java/net/ServerSocket")&&t.getOpcode()==Opcodes.NEW)t.desc="Port$TestSocket";
    if(op instanceof MethodInsnNode t && t.owner.equals("java/net/ServerSocket")&&t.name.equals("<init>"))t.owner="Port$TestSocket";
   }
   ClassWriter w=new ClassWriter(0);n.accept(w);Path p=Path.of("mock",name+".class");Files.createDirectories(p.getParent());Files.write(p,w.toByteArray());
 }
 public static void main(String[] args)throws Exception {
   if(args.length>0){setup();return;}
   var addr=InetAddress.getByName("127.0.0.1"); var s=AirPlayPortSelector.INSTANCE;
   try(var occupied=new ServerSocket(0,1,addr);var fallback=s.bind(addr,occupied.getLocalPort(),s.getFALLBACK_PORTS(),(x,y)->kotlin.Unit.INSTANCE)){
    System.out.println("PASS loopback conflict fallback port "+fallback.getLocalPort());
   }
   for(mode=1;mode<=3;mode++){
    String label=List.of("","BindException","SocketException EADDRINUSE","SocketException permission denied").get(mode);
    try(var a=s.bind(addr,7000,s.getFALLBACK_PORTS(),(x,y)->kotlin.Unit.INSTANCE)){
     System.out.println((mode!=3?"PASS ":"FAIL ")+label+" fallback port "+a.getLocalPort());
    }catch(SocketException e){System.out.println((mode==3?"PASS ":"FAIL ")+label+" stopped: "+e);}
   }
 }
}
