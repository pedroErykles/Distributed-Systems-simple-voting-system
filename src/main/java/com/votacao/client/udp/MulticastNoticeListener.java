package com.votacao.client.udp;

import com.votacao.common.MulticastConfig;
import com.votacao.proto.Notice;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class MulticastNoticeListener implements AutoCloseable {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final MulticastSocket socket;
    private final InetAddress group;
    private final Thread listenerThread;
    private volatile boolean running;

    public MulticastNoticeListener() throws IOException {
        this.group = InetAddress.getByName(MulticastConfig.GROUP_ADDRESS);
        this.socket = new MulticastSocket(MulticastConfig.GROUP_PORT);
        this.socket.joinGroup(group);
        this.running = true;
        this.listenerThread = new Thread(this::listenLoop, "multicast-notice-listener");
        this.listenerThread.setDaemon(true);
    }

    public void start() {
        listenerThread.start();
    }

    private void listenLoop() {
        byte[] buffer = new byte[MulticastConfig.BUFFER_SIZE];
        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                byte[] payload = java.util.Arrays.copyOf(packet.getData(), packet.getLength());
                Notice notice = Notice.parseFrom(payload);
                printNotice(notice);
            } catch (SocketException e) {
                if (running) {
                    System.err.println("Listener multicast encerrado com erro de socket: " + e.getMessage());
                }
                return;
            } catch (IOException e) {
                if (running) {
                    System.err.println("Falha ao receber nota multicast: " + e.getMessage());
                }
            }
        }
    }

    private void printNotice(Notice notice) {
        String instantText = notice.getTimestamp() > 0
                ? FORMATTER.format(Instant.ofEpochMilli(notice.getTimestamp()))
                : FORMATTER.format(Instant.now());

        String separator = "\n==================================================";
        System.out.println(separator);
        System.out.println("NOTA INFORMATIVA RECEBIDA VIA MULTICAST");
        System.out.println("Título: " + safe(notice.getTitle()));
        System.out.println("Autor: " + safe(notice.getAuthor()));
        System.out.println("Data/Hora: " + instantText);
        System.out.println("Mensagem: " + safe(notice.getMessage()));
        System.out.println("==================================================");
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) {
            return "(não informado)";
        }
        return new String(value.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }

    @Override
    public void close() throws IOException {
        running = false;
        socket.leaveGroup(group);
        socket.close();
    }
}
