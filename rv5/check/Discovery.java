import java.net.*;
import java.io.*;
import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
public class Discovery {
 static int attempts=0,closed=0;
 static String mode="busy";
 public static void check(boolean test){if(!test)throw new AssertionError(mode+" attempts="+attempts+" closed="+closed);}
 public static class TestSocket extends MulticastSocket {
  public TestSocket(SocketAddress sa)throws IOException{super(null);}
  public void close(){if(!isClosed())closed++;super.close();}
  public void bind(SocketAddress addr)throws SocketException{
   if (Boolean.getBoolean("simulateWildcardConflict")) {
    if (((InetSocketAddress)addr).getAddress().isAnyLocalAddress()) throw new SocketException("EADDRINUSE");
    super.bind(addr); return;
   }
   attempts++;System.out.println("mDNS bind "+addr+" reuse="+getReuseAddress());
   InetSocketAddress a=(InetSocketAddress)addr;
   check(getReuseAddress()&&a.getPort()==5353);
   check(attempts==1?a.getAddress().isAnyLocalAddress():a.getAddress().getHostAddress().equals("224.0.0.251"));
   if(mode.equals("permission"))throw new SocketException("Permission denied");
   if(mode.equals("ok")||(mode.equals("fallback")&&attempts==2))return;
   throw new SocketException("bind failed: EADDRINUSE (Address already in use)");
  }
 }
 public static void main(String[] args)throws Exception{
  if(args.length>0){
   String name="com/shilapi/xcertplay/network/PortBinding";
   if (Discovery.class.getResource("/"+name+".class")==null)name="javax/jmdns/impl/JmDNSImpl";
   ClassNode n=new ClassNode();
   new ClassReader(Discovery.class.getResourceAsStream("/"+name+".class")).accept(n,0);
   for(var m:n.methods)if(m.name.equals("openMulticastSocket")||m.name.equals("bind"))for(var op:m.instructions){
    if(op instanceof TypeInsnNode t && t.desc.equals("java/net/MulticastSocket")&&t.getOpcode()==Opcodes.NEW)t.desc="Discovery$TestSocket";
    if(op instanceof MethodInsnNode t && t.owner.equals("java/net/MulticastSocket")&&t.name.equals("<init>"))t.owner="Discovery$TestSocket";
   }
   ClassWriter w=new ClassWriter(0);n.accept(w);Path p=Path.of("mock",name+".class");Files.createDirectories(p.getParent());Files.write(p,w.toByteArray());return;
  }
  try {
   try(var service=javax.jmdns.JmDNS.create(InetAddress.getByName("127.0.0.1"),"test-local")){throw new AssertionError();}
   catch(IOException e){
    System.out.println("mDNS stopped: "+e+" attempts="+attempts);
    check(attempts==2&&closed==2&&e.getMessage().contains("5353"));
    System.out.println("PASS mDNS exclusive");
   }
   var open=Class.forName("com.shilapi.xcertplay.network.PortBinding").getMethod("openMdns",InetSocketAddress.class,InetAddress.class);
   for(String scenario:new String[]{"ok","permission","fallback"}){
    mode=scenario;attempts=closed=0;
    try(var socket=(MulticastSocket)open.invoke(null,new InetSocketAddress(5353),InetAddress.getByName("224.0.0.251"))){
     check(!mode.equals("permission")&&!socket.isClosed()&&closed==attempts-1);
    }catch(java.lang.reflect.InvocationTargetException e){
     check(mode.equals("permission")&&e.getCause().getMessage().equals("Permission denied"));
    }
    check(attempts==(mode.equals("fallback")?2:1)&&closed==attempts);
    System.out.println("PASS mDNS "+mode);
   }
  }catch(Throwable e){e.printStackTrace();System.exit(1);}
  System.exit(0);
 }
}
