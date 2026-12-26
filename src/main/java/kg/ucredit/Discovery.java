package kg.ucredit;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Отвечает телефонам, которые ищут этот компьютер в сети Wi-Fi: «UK-FIND» → «UK-HERE порт номер имя».
 * Номер установки постоянный: по нему телефон узнаёт свой ноутбук, даже если у того сменился адрес.
 */
final class Discovery implements AutoCloseable {
    static final int PORT = 8084;
    private final DatagramSocket socket;

    Discovery(int port, int clientPort, Path idFile) throws IOException {
        if (!Files.exists(idFile)) Files.writeString(idFile, UUID.randomUUID().toString());
        String id = Files.readString(idFile).trim();
        socket = new DatagramSocket(port);
        byte[] answer = ("UK-HERE " + clientPort + " " + id + " " + name()).getBytes(StandardCharsets.UTF_8);
        Thread t = new Thread(() -> {
            byte[] buf = new byte[64];
            while (!socket.isClosed()) {
                try {
                    DatagramPacket in = new DatagramPacket(buf, buf.length);
                    socket.receive(in);
                    if (new String(buf, 0, in.getLength(), StandardCharsets.UTF_8).equals("UK-FIND"))
                        socket.send(new DatagramPacket(answer, answer.length, in.getSocketAddress()));
                } catch (IOException e) {
                    // сокет закрыли или телефон пропал из сети: ждём следующий запрос
                }
            }
        }, "discovery");
        t.setDaemon(true);
        t.start();
    }

    int port() { return socket.getLocalPort(); }

    private static String name() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (IOException e) {
            return "ноутбук";
        }
    }

    @Override
    public void close() {
        socket.close();
    }
}
