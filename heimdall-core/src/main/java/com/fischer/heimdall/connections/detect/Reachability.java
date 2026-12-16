package com.fischer.heimdall.connections.detect;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Cheap liveness checks for services Heimdall only knows from configuration. Short
 * timeouts: they run on every /connections request.
 */
final class Reachability {

    static final int TIMEOUT_MS = 1000;

    private Reachability() {}

    /** Whether something accepts TCP connections on host:port. */
    static boolean tcp(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Sends a Redis PING. Any RESP reply counts as up, including an error such as
     * "-NOAUTH Authentication required": the server answered, it just wants a password.
     */
    static boolean redisPing(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS);
            OutputStream out = socket.getOutputStream();
            out.write("PING\r\n".getBytes(StandardCharsets.US_ASCII));
            out.flush();
            InputStream in = socket.getInputStream();
            int first = in.read();
            return first == '+' || first == '-';
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }
}
