package com.votacao.server.tcp;

import com.votacao.common.SocketMessageUtil;
import com.votacao.proto.CandidateListResponse;
import com.votacao.proto.GenericResponse;
import com.votacao.proto.LoginResponse;
import com.votacao.proto.Notice;
import com.votacao.proto.OperationType;
import com.votacao.proto.Request;
import com.votacao.proto.Response;
import com.votacao.proto.ResultsResponse;
import com.votacao.server.core.ServerContext;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class ClientHandler implements Runnable {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final Socket socket;
    private final ServerContext context;

    public ClientHandler(Socket socket, ServerContext context) {
        this.socket = socket;
        this.context = context;
    }

    @Override
    public void run() {
        try (socket;
             DataInputStream in = new DataInputStream(socket.getInputStream());
             DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {

            while (true) {
                Request request = SocketMessageUtil.readRequest(in);
                Response response = processRequest(request);
                SocketMessageUtil.writeMessage(out, response);
            }
        } catch (EOFException ignored) {
            System.out.println("Cliente desconectado: " + socket.getRemoteSocketAddress());
        } catch (IOException e) {
            System.err.println("Erro ao processar cliente " + socket.getRemoteSocketAddress() + ": " + e.getMessage());
        }
    }

    private Response processRequest(Request request) {
        return switch (request.getOperation()) {
            case LOGIN -> handleLogin(request);
            case LIST_CANDIDATES -> handleListCandidates();
            case CAST_VOTE -> handleCastVote(request);
            case ADD_CANDIDATE -> handleAddCandidate(request);
            case REMOVE_CANDIDATE -> handleRemoveCandidate(request);
            case GET_RESULTS -> handleGetResults(request);
            case SEND_NOTICE -> handleSendNotice(request);
            default -> Response.newBuilder()
                    .setOperation(OperationType.UNKNOWN_OP)
                    .setSuccess(false)
                    .setMessage("Operação não suportada nesta versão.")
                    .build();
        };
    }

    private Response handleLogin(Request request) {
        LoginResponse loginResponse = context.authService().login(
                request.getLoginRequest().getUsername(),
                request.getLoginRequest().getPassword()
        );

        return Response.newBuilder()
                .setOperation(OperationType.LOGIN)
                .setSuccess(loginResponse.getSuccess())
                .setMessage(loginResponse.getMessage())
                .setLoginResponse(loginResponse)
                .build();
    }

    private Response handleListCandidates() {
        String message = context.votingSessionService().isVotingOpen()
                ? "Votação aberta até " + DATE_FORMATTER.format(context.votingSessionService().getEndTime())
                + " (faltam aprox. " + context.votingSessionService().getRemainingSeconds() + "s)"
                : "Votação encerrada.";

        CandidateListResponse payload = CandidateListResponse.newBuilder()
                .addAllCandidates(context.candidateService().listActiveCandidates())
                .build();

        return Response.newBuilder()
                .setOperation(OperationType.LIST_CANDIDATES)
                .setSuccess(true)
                .setMessage(message)
                .setCandidateListResponse(payload)
                .build();
    }

    private Response handleCastVote(Request request) {
        GenericResponse voteResponse = context.voteService().castVote(
                request.getCastVoteRequest().getUserId(),
                request.getCastVoteRequest().getCandidateId()
        );
        if (voteResponse.getSuccess()) {
            context.persistQuietly();
        }

        return Response.newBuilder()
                .setOperation(OperationType.CAST_VOTE)
                .setSuccess(voteResponse.getSuccess())
                .setMessage(voteResponse.getMessage())
                .setGenericResponse(voteResponse)
                .build();
    }

    private Response handleAddCandidate(Request request) {
        String adminUserId = request.getCandidateMutationRequest().getAdminUserId();
        if (!context.authService().isAdmin(adminUserId)) {
            return generic(OperationType.ADD_CANDIDATE, false, "Apenas administradores podem adicionar candidatos.");
        }

        GenericResponse result = context.candidateService().addCandidate(
                request.getCandidateMutationRequest().getCandidateId(),
                request.getCandidateMutationRequest().getCandidateName()
        );
        if (result.getSuccess()) {
            context.persistQuietly();
        }
        return generic(OperationType.ADD_CANDIDATE, result.getSuccess(), result.getMessage());
    }

    private Response handleRemoveCandidate(Request request) {
        String adminUserId = request.getCandidateMutationRequest().getAdminUserId();
        if (!context.authService().isAdmin(adminUserId)) {
            return generic(OperationType.REMOVE_CANDIDATE, false, "Apenas administradores podem remover candidatos.");
        }

        GenericResponse result = context.candidateService().removeCandidate(
                request.getCandidateMutationRequest().getCandidateId()
        );
        if (result.getSuccess()) {
            context.persistQuietly();
        }
        return generic(OperationType.REMOVE_CANDIDATE, result.getSuccess(), result.getMessage());
    }

    private Response handleGetResults(Request request) {
        String requesterUserId = request.getResultsRequest().getRequesterUserId();
        if (requesterUserId.isBlank()) {
            return generic(OperationType.GET_RESULTS, false, "Informe o usuário solicitante para consultar resultados.");
        }

        ResultsResponse results = context.voteService().getResults();
        if (results.getVotingOpen() && !context.authService().isAdmin(requesterUserId)) {
            return generic(OperationType.GET_RESULTS, false,
                    "Durante a votação, apenas administradores podem consultar o resultado parcial.");
        }

        String message = results.getVotingOpen()
                ? "Resultado parcial da votação."
                : "Resultado final da votação.";

        return Response.newBuilder()
                .setOperation(OperationType.GET_RESULTS)
                .setSuccess(true)
                .setMessage(message)
                .setResultsResponse(results)
                .build();
    }

    private Response handleSendNotice(Request request) {
        String adminUserId = request.getNoticeRequest().getAdminUserId();
        if (!context.authService().isAdmin(adminUserId)) {
            return generic(OperationType.SEND_NOTICE, false,
                    "Apenas administradores podem enviar notas informativas.");
        }

        String author = context.authService().findById(adminUserId).username();
        Notice incoming = request.getNoticeRequest().getNotice();
        Notice notice = incoming.toBuilder()
                .setAuthor(author)
                .setTimestamp(Instant.now().toEpochMilli())
                .build();

        GenericResponse result = context.noticeService().publish(notice);
        if (result.getSuccess()) {
            context.persistQuietly();
        }
        return generic(OperationType.SEND_NOTICE, result.getSuccess(), result.getMessage());
    }

    private Response generic(OperationType operationType, boolean success, String message) {
        GenericResponse response = GenericResponse.newBuilder()
                .setSuccess(success)
                .setMessage(message)
                .build();

        return Response.newBuilder()
                .setOperation(operationType)
                .setSuccess(success)
                .setMessage(message)
                .setGenericResponse(response)
                .build();
    }
}
