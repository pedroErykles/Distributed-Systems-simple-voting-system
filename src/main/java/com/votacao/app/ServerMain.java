package com.votacao.app;

import com.votacao.common.MulticastConfig;
import com.votacao.server.core.ServerContext;
import com.votacao.server.tcp.VotingServer;

import java.nio.file.Path;
import java.time.Duration;

public class ServerMain {

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;
        long votingMinutes = args.length > 1 ? Long.parseLong(args[1]) : 5L;
        Path snapshotPath = args.length > 2
                ? Path.of(args[2])
                : Path.of("data", "server-state.bin");

        Duration votingDuration = Duration.ofMinutes(votingMinutes);
        ServerContext context = new ServerContext(votingDuration, snapshotPath);
        VotingServer server = new VotingServer(port, context);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Encerrando servidor e salvando snapshot...");
            context.shutdown();
        }, "server-shutdown-hook"));

        System.out.println("Grupo multicast configurado em " +
                MulticastConfig.GROUP_ADDRESS + ":" + MulticastConfig.GROUP_PORT);
        System.out.println("Snapshot local em " + snapshotPath.toAbsolutePath());
        server.start();
    }
}
