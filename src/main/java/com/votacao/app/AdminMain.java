package com.votacao.app;

import com.votacao.client.tcp.VotingTcpClient;
import com.votacao.proto.CandidateMutationRequest;
import com.votacao.proto.CandidateResult;
import com.votacao.proto.LoginRequest;
import com.votacao.proto.Notice;
import com.votacao.proto.NoticeRequest;
import com.votacao.proto.OperationType;
import com.votacao.proto.Request;
import com.votacao.proto.Response;
import com.votacao.proto.ResultsRequest;
import com.votacao.proto.UserRole;

import java.util.Scanner;

public class AdminMain {

    public static void main(String[] args) throws Exception {
        try (VotingTcpClient client = new VotingTcpClient("localhost", 5000);
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("=== Cliente Administrador ===");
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

            if (loginResponse.getLoginResponse().getRole() != UserRole.ADMIN) {
                System.out.println("Este cliente aceita apenas usuários administradores.");
                return;
            }

            String adminUserId = loginResponse.getLoginResponse().getUserId();
            System.out.println(loginResponse.getMessage());

            boolean running = true;
            while (running) {
                System.out.println();
                System.out.println("1 - Adicionar candidato");
                System.out.println("2 - Remover candidato");
                System.out.println("3 - Consultar resultados");
                System.out.println("4 - Enviar nota informativa por multicast");
                System.out.println("0 - Sair");
                System.out.print("Escolha: ");
                String option = scanner.nextLine();

                switch (option) {
                    case "1" -> addCandidate(client, scanner, adminUserId);
                    case "2" -> removeCandidate(client, scanner, adminUserId);
                    case "3" -> getResults(client, adminUserId);
                    case "4" -> sendNotice(client, scanner, adminUserId);
                    case "0" -> running = false;
                    default -> System.out.println("Opção inválida.");
                }
            }
        }
    }

    private static void addCandidate(VotingTcpClient client, Scanner scanner, String adminUserId) throws Exception {
        System.out.print("ID do candidato: ");
        String candidateId = scanner.nextLine();
        System.out.print("Nome do candidato: ");
        String candidateName = scanner.nextLine();

        Response response = client.send(Request.newBuilder()
                .setOperation(OperationType.ADD_CANDIDATE)
                .setCandidateMutationRequest(CandidateMutationRequest.newBuilder()
                        .setAdminUserId(adminUserId)
                        .setCandidateId(candidateId)
                        .setCandidateName(candidateName)
                        .build())
                .build());

        System.out.println(response.getMessage());
    }

    private static void removeCandidate(VotingTcpClient client, Scanner scanner, String adminUserId) throws Exception {
        System.out.print("ID do candidato a remover: ");
        String candidateId = scanner.nextLine();

        Response response = client.send(Request.newBuilder()
                .setOperation(OperationType.REMOVE_CANDIDATE)
                .setCandidateMutationRequest(CandidateMutationRequest.newBuilder()
                        .setAdminUserId(adminUserId)
                        .setCandidateId(candidateId)
                        .build())
                .build());

        System.out.println(response.getMessage());
    }

    private static void getResults(VotingTcpClient client, String adminUserId) throws Exception {
        Response response = client.send(Request.newBuilder()
                .setOperation(OperationType.GET_RESULTS)
                .setResultsRequest(ResultsRequest.newBuilder()
                        .setRequesterUserId(adminUserId)
                        .build())
                .build());

        if (!response.getSuccess()) {
            System.out.println(response.getMessage());
            return;
        }

        System.out.println(response.getMessage());
        System.out.println("Total de votos: " + response.getResultsResponse().getTotalVotes());
        if (!response.getResultsResponse().getWinnerCandidateName().isBlank()) {
            System.out.println("Líder/Vencedor atual: " + response.getResultsResponse().getWinnerCandidateName());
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

    private static void sendNotice(VotingTcpClient client, Scanner scanner, String adminUserId) throws Exception {
        System.out.print("Título da nota: ");
        String title = scanner.nextLine();
        System.out.print("Mensagem da nota: ");
        String message = scanner.nextLine();

        Response response = client.send(Request.newBuilder()
                .setOperation(OperationType.SEND_NOTICE)
                .setNoticeRequest(NoticeRequest.newBuilder()
                        .setAdminUserId(adminUserId)
                        .setNotice(Notice.newBuilder()
                                .setTitle(title)
                                .setMessage(message)
                                .build())
                        .build())
                .build());

        System.out.println(response.getMessage());
    }
}
