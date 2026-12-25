package com.shilapi.xcertplay.network;

import java.io.IOException;
import java.net.*;
import java.util.Locale;

public final class PortBinding {
    private PortBinding() {}

    public static boolean isAddressInUse(SocketException error) {
        String message = error.getMessage();
        if (message == null) return error instanceof BindException;
        return message.contains("EADDRINUSE") ||
                message.toLowerCase(Locale.US).contains("address already in use");
    }

    public static MulticastSocket openMdns(InetSocketAddress preferred, InetAddress group)
            throws IOException {
        try {
            return bind(preferred);
        } catch (SocketException error) {
            if (!preferred.getAddress().isAnyLocalAddress() || !isAddressInUse(error)) throw error;
        }
        // A local unicast listener can block the wildcard but leave the multicast group free.
        try {
            return bind(new InetSocketAddress(group, preferred.getPort()));
        } catch (SocketException error) {
            if (!isAddressInUse(error)) throw error;
            SocketException busy = new SocketException("mDNS UDP " + preferred.getPort()
                    + " 已被占用，请退出其他手机互联应用后重试 (" + error.getMessage() + ")");
            busy.initCause(error);
            throw busy;
        }
    }

    private static MulticastSocket bind(InetSocketAddress address) throws IOException {
        MulticastSocket socket = new MulticastSocket(null);
        try {
            socket.setReuseAddress(true);
            socket.bind(address);
            return socket;
        } catch (IOException | RuntimeException error) {
            socket.close();
            throw error;
        }
    }
}
