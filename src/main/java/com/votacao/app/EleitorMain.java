package com.votacao.app;

import com.votacao.client.tcp.VotingTcpClient;
import com.votacao.client.udp.MulticastNoticeListener;
import com.votacao.proto.Candidate;
import com.votacao.proto.CandidateListRequest;
import com.votacao.proto.CastVoteRequest;
import com.votacao.proto.CandidateResult;
import com.votacao.proto.LoginRequest;
import com.votacao.proto.OperationType;
import com.votacao.proto.Request;
import com.votacao.proto.Response;
import com.votacao.proto.ResultsRequest;
import com.votacao.proto.UserRole;

import java.util.List;
import java.util.Scanner;

public class EleitorMain {

    public static void main(String[] args) throws Exception {
        try (VotingTcpClient client = new VotingTcpClient("localhost", 5000);
             MulticastNoticeListener listener = new MulticastNoticeListener();
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("=== Cliente Eleitor ===");
            System.out.print("Usuário: ");
            String username = scanner.nextLine();
            System.out.print("Senha: ");
            String password = scanner.nextLine();

            Response loginResponse = client.send(Request.newBuilder()
                    .setOperation(OperationType.LOGIN)
                    .setLoginRequest(LoginRequest.newBuilder()
                            .setUsername(username)
                            .setPassword(password)
                            .build())
                    .build());

            if (!loginResponse.getSuccess()) {
                System.out.println("Falha no login: " + loginResponse.getMessage());
                return;
            }

            if (loginResponse.getLoginResponse().getRole() != UserRole.ELECTOR) {
                System.out.println("Este cliente aceita apenas usuários do tipo eleitor.");
                return;
            }

            String userId = loginResponse.getLoginResponse().getUserId();
            System.out.println(loginResponse.getMessage());
            listener.start();
            System.out.println("Escutando notas informativas no grupo multicast " +
                    com.votacao.common.MulticastConfig.GROUP_ADDRESS + ":" +
                    com.votacao.common.MulticastConfig.GROUP_PORT);

            boolean running = true;
            while (running) {
                System.out.println();
                System.out.println("1 - Listar candidatos");
                System.out.println("2 - Votar");
                System.out.println("3 - Consultar resultado final");
                System.out.println("0 - Sair");
                System.out.print("Escolha: ");
                String option = scanner.nextLine();

                switch (option) {
                    case "1" -> listCandidates(client);
                    case "2" -> castVote(client, scanner, userId);
                    case "3" -> getResults(client, userId);
                    case "0" -> running = false;
                    default -> System.out.println("Opção inválida.");
                }
            }
        }
    }

    private static void listCandidates(VotingTcpClient client) throws Exception {
        Response candidatesResponse = client.send(Request.newBuilder()
                .setOperation(OperationType.LIST_CANDIDATES)
                .setCandidateListRequest(CandidateListRequest.newBuilder().build())
                .build());

        System.out.println(candidatesResponse.getMessage());
        List<Candidate> candidates = candidatesResponse.getCandidateListResponse().getCandidatesList();
        if (candidates.isEmpty()) {
            System.out.println("Nenhum candidato disponível.");
            return;
        }

        System.out.println("Candidatos disponíveis:");
        for (Candidate candidate : candidates) {
            System.out.printf("- %s | %s%n", candidate.getId(), candidate.getName());
        }
    }

    private static void castVote(VotingTcpClient client, Scanner scanner, String userId) throws Exception {
        listCandidates(client);
        System.out.print("Digite o ID do candidato para votar: ");
        String candidateId = scanner.nextLine();

        Response voteResponse = client.send(Request.newBuilder()
                .setOperation(OperationType.CAST_VOTE)
                .setCastVoteRequest(CastVoteRequest.newBuilder()
                        .setUserId(userId)
                        .setCandidateId(candidateId)
                        .build())
                .build());

        System.out.println(voteResponse.getMessage());
    }

    private static void getResults(VotingTcpClient client, String userId) throws Exception {
        Response response = client.send(Request.newBuilder()
                .setOperation(OperationType.GET_RESULTS)
                .setResultsRequest(ResultsRequest.newBuilder()
                        .setRequesterUserId(userId)
                        .build())
                .build());

        if (!response.getSuccess()) {
            System.out.println(response.getMessage());
            return;
        }

        System.out.println(response.getMessage());
        System.out.println("Total de votos: " + response.getResultsResponse().getTotalVotes());
        if (!response.getResultsResponse().getWinnerCandidateName().isBlank()) {
            System.out.println("Vencedor: " + response.getResultsResponse().getWinnerCandidateName());
        }

        for (CandidateResult result : response.getResultsResponse().getResultsList()) {
            String status = result.getActive() ? "ativo" : "inativo";
            System.out.printf("- %s | %s | %d voto(s) | %.2f%% | %s%n",
                    result.getCandidateId(),
                    result.getCandidateName(),
                    result.getVotes(),
                    result.getPercentage(),
                    status);
        }
    }
}
