package com.votacao.server.udp;

import com.votacao.common.MulticastConfig;
import com.votacao.proto.GenericResponse;
import com.votacao.proto.Notice;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class NoticeService {

    private final List<Notice> noticeHistory = new CopyOnWriteArrayList<>();

    public GenericResponse publish(Notice notice) {
        if (notice.getTitle().isBlank()) {
            return failure("O título da nota informativa é obrigatório.");
        }
        if (notice.getMessage().isBlank()) {
            return failure("A mensagem da nota informativa é obrigatória.");
        }

        try (MulticastSocket socket = new MulticastSocket()) {
            byte[] payload = notice.toByteArray();
            InetAddress group = InetAddress.getByName(MulticastConfig.GROUP_ADDRESS);
            DatagramPacket packet = new DatagramPacket(payload, payload.length, group, MulticastConfig.GROUP_PORT);
            socket.send(packet);
            noticeHistory.add(notice);
            return GenericResponse.newBuilder()
                    .setSuccess(true)
                    .setMessage("Nota informativa enviada ao grupo multicast com sucesso.")
                    .build();
        } catch (IOException e) {
            return failure("Falha ao enviar nota informativa por multicast: " + e.getMessage());
        }
    }

    public List<Notice> listNotices() {
        return noticeHistory.stream()
                .sorted(Comparator.comparingLong(Notice::getTimestamp))
                .toList();
    }

    public void replaceNotices(List<Notice> notices) {
        noticeHistory.clear();
        noticeHistory.addAll(new ArrayList<>(notices));
    }

    private GenericResponse failure(String message) {
        return GenericResponse.newBuilder()
                .setSuccess(false)
                .setMessage(message)
                .build();
    }
}
