package com.votacao.server.tcp;

import com.votacao.server.core.ServerContext;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VotingServer {

    private final int port;
    private final ServerContext context;
    private final ExecutorService executorService;

    public VotingServer(int port, ServerContext context) {
        this.port = port;
        this.context = context;
        this.executorService = Executors.newCachedThreadPool();
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Servidor de votação ouvindo na porta " + port);
            System.out.println("Prazo de votação até: " + context.votingSessionService().getEndTime());

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("Cliente conectado: " + socket.getRemoteSocketAddress());
                executorService.submit(new ClientHandler(socket, context));
            }
        } finally {
            executorService.shutdown();
        }
    }
}
