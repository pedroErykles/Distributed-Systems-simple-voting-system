package com.votacao.common;

import com.google.protobuf.MessageLite;
import com.votacao.proto.Request;
import com.votacao.proto.Response;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class SocketMessageUtil {

    private SocketMessageUtil() {
    }

    public static void writeMessage(DataOutputStream out, MessageLite message) throws IOException {
        byte[] bytes = message.toByteArray();
        out.writeInt(bytes.length);
        out.write(bytes);
        out.flush();
    }

    public static Request readRequest(DataInputStream in) throws IOException {
        int length = in.readInt();
        byte[] bytes = in.readNBytes(length);
        if (bytes.length != length) {
            throw new IOException("Não foi possível ler a requisição completa.");
        }
        return Request.parseFrom(bytes);
    }

    public static Response readResponse(DataInputStream in) throws IOException {
        int length = in.readInt();
        byte[] bytes = in.readNBytes(length);
        if (bytes.length != length) {
            throw new IOException("Não foi possível ler a resposta completa.");
        }
        return Response.parseFrom(bytes);
    }
}
