import java.net.*;
import com.shilapi.xcertplay.network.PortBinding;
import java.util.Arrays;
class Loopback {
 public static void main(String[] args)throws Exception {
  var loopback=InetAddress.getByName("127.0.0.1");
  var nic=NetworkInterface.getByInetAddress(loopback);
  var group=InetAddress.getByName("239.255.77.12");
  try (var other=new DatagramSocket(null);var sender=java.nio.channels.DatagramChannel.open(StandardProtocolFamily.INET).socket()){
   other.setReuseAddress(false);
   other.bind(new InetSocketAddress(loopback,0));
   int port=other.getLocalPort();
   try(var receiver=PortBinding.openMdns(new InetSocketAddress(port),group)){
    System.out.println("other port "+port+", bound "+receiver.getLocalSocketAddress());
    receiver.setNetworkInterface(nic);
    receiver.joinGroup(new InetSocketAddress(group,port),nic);
    receiver.setSoTimeout(1500);
    sender.bind(new InetSocketAddress(loopback,0)); sender.setOption(StandardSocketOptions.IP_MULTICAST_IF,nic);
    sender.setOption(StandardSocketOptions.IP_MULTICAST_TTL,0);
    byte[] data={1,2,3,4,5};
    sender.send(new DatagramPacket(data,data.length,group,port));
    var packet=new DatagramPacket(new byte[data.length],data.length);
    receiver.receive(packet);
    if(!Arrays.equals(data,packet.getData())||receiver.getLocalPort()!=port)throw new AssertionError();
    System.out.println("PASS UDP loopback multicast "+packet.getAddress());
   }
  }
 }
}
