from pathlib import Path
import sys
base=Path(sys.argv[1])
pkg='com/shilapi/xcertplay/'
def patch(name, method, start, end, replacement):
    path = Path(name+'.smali')
    original=(base/path).read_text()
    m=original.index('.method '+method)
    i=original.index(start,m)
    j=original.index(end,i)+len(end)
    assert j < original.index('.end method',m)
    target=Path('modified')/path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(original[:i]+replacement+original[j:])

patch(pkg+'network/AirPlayPortSelector','private final tryBind(','.catch Ljava/net/BindException;',':goto_9\n    return-object v0','''.catch Ljava/net/SocketException; {:try_start_1 .. :try_end_5} :catch_6

    goto :goto_9

    :catch_6
    move-exception v0
    invoke-static {v0}, Lcom/shilapi/xcertplay/network/PortBinding;->isAddressInUse(Ljava/net/SocketException;)Z
    move-result v1
    if-nez v1, :busy
    throw v0

    :busy
    const/4 v0, 0x0
    :goto_9
    return-object v0''')

patch('javax/jmdns/impl/JmDNSImpl','private openMulticastSocket(', 'new-instance v0, Ljava/net/MulticastSocket;', 'Ljava/net/MulticastSocket;->bind(Ljava/net/SocketAddress;)V','''invoke-direct {p0, p1}, Ljavax/jmdns/impl/JmDNSImpl;->getMulticastBindAddress(Ljavax/jmdns/impl/HostInfo;)Ljava/net/InetSocketAddress;
    move-result-object v0
    iget-object v1, p0, Ljavax/jmdns/impl/JmDNSImpl;->_group:Ljava/net/InetAddress;
    invoke-static {v0, v1}, Lcom/shilapi/xcertplay/network/PortBinding;->openMdns(Ljava/net/InetSocketAddress;Ljava/net/InetAddress;)Ljava/net/MulticastSocket;
    move-result-object v0
    iput-object v0, p0, Ljavax/jmdns/impl/JmDNSImpl;->_socket:Ljava/net/MulticastSocket;''')

patch(pkg+'media/AudioRenderer','private final sampleCushion(', 'const-wide/16 v4, 0x3e8','AudioCushionMeter;->sample(J)V','''iget v4, p0, Lcom/shilapi/xcertplay/media/AudioRenderer;->bytesPerSecond:I
    invoke-virtual {v3, v1, v2, v4}, Lcom/shilapi/xcertplay/media/AudioCushionMeter;->sampleBytes(JI)V''')
