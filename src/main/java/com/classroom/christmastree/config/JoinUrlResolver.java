package com.classroom.christmastree.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Calcula la dirección que deben escribir los alumnos en sus equipos.
 * Si el profesor abre la pantalla como "localhost", eso no sirve a los alumnos:
 * se busca la IP del ordenador en la red local (por ejemplo http://192.168.1.20:8080).
 */
@Component
public class JoinUrlResolver {

    public String resolve(HttpServletRequest request) {
        String host = request.getServerName();
        if (isLocalhost(host)) {
            host = lanAddress().orElse(host);
        }
        int port = request.getServerPort();
        String scheme = request.getScheme();
        boolean defaultPort = ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
        return scheme + "://" + host + (defaultPort ? "" : ":" + port);
    }

    private static boolean isLocalhost(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("localhost") || h.startsWith("127.") || h.equals("[::1]") || h.equals("0:0:0:0:0:0:0:1");
    }

    /** Primera IPv4 privada de una interfaz activa (prefiere 192.168.x.x, luego 10.x y 172.16-31.x). */
    static Optional<String> lanAddress() {
        try {
            List<InetAddress> candidates = Collections.list(NetworkInterface.getNetworkInterfaces()).stream()
                    .filter(JoinUrlResolver::usable)
                    .flatMap(ni -> Collections.list(ni.getInetAddresses()).stream())
                    .filter(a -> a instanceof Inet4Address && a.isSiteLocalAddress())
                    .sorted(Comparator.comparingInt(JoinUrlResolver::preference))
                    .toList();
            return candidates.stream().findFirst().map(InetAddress::getHostAddress);
        } catch (SocketException e) {
            return Optional.empty();
        }
    }

    private static boolean usable(NetworkInterface ni) {
        try {
            String name = (ni.getDisplayName() + " " + ni.getName()).toLowerCase(Locale.ROOT);
            boolean virtual = name.contains("virtual") || name.contains("vmware") || name.contains("vbox")
                    || name.contains("hyper-v") || name.contains("docker") || name.contains("wsl");
            return ni.isUp() && !ni.isLoopback() && !ni.isVirtual() && !virtual;
        } catch (SocketException e) {
            return false;
        }
    }

    private static int preference(InetAddress address) {
        String ip = address.getHostAddress();
        if (ip.startsWith("192.168.")) {
            return 0;
        }
        return ip.startsWith("10.") ? 1 : 2;
    }
}
