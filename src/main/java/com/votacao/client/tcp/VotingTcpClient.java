package com.votacao.client.tcp;

import com.votacao.common.SocketMessageUtil;
import com.votacao.proto.Request;
import com.votacao.proto.Response;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public class VotingTcpClient implements AutoCloseable {

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;

    public VotingTcpClient(String host, int port) throws IOException {
        this.socket = new Socket(host, port);
        this.in = new DataInputStream(socket.getInputStream());
        this.out = new DataOutputStream(socket.getOutputStream());
    }

    public Response send(Request request) throws IOException {
        SocketMessageUtil.writeMessage(out, request);
        return SocketMessageUtil.readResponse(in);
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
