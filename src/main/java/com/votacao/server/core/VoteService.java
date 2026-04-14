package com.votacao.server.core;

import com.votacao.proto.Candidate;
import com.votacao.proto.CandidateResult;
import com.votacao.proto.GenericResponse;
import com.votacao.proto.ResultsResponse;
import com.votacao.proto.UserRole;
import com.votacao.proto.VoteRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class VoteService {

    private final Map<String, String> votesByUser = new ConcurrentHashMap<>();
    private final VotingSessionService votingSessionService;
    private final CandidateService candidateService;
    private final AuthService authService;

    public VoteService(VotingSessionService votingSessionService,
                       CandidateService candidateService,
                       AuthService authService) {
        this.votingSessionService = votingSessionService;
        this.candidateService = candidateService;
        this.authService = authService;
    }

    public GenericResponse castVote(String userId, String candidateId) {
        if (!votingSessionService.isVotingOpen()) {
            return failure("A votação já foi encerrada.");
        }

        UserAccount user = authService.findById(userId);
        if (user == null) {
            return failure("Usuário inválido.");
        }

        if (user.role() != UserRole.ELECTOR) {
            return failure("Apenas eleitores podem votar.");
        }

        Candidate candidate = candidateService.findById(candidateId);
        if (candidate == null || !candidate.getActive()) {
            return failure("Candidato inválido ou inativo.");
        }

        String previous = votesByUser.putIfAbsent(userId, candidateId);
        if (previous != null) {
            return failure("Este eleitor já registrou um voto.");
        }

        return GenericResponse.newBuilder()
                .setSuccess(true)
                .setMessage("Voto computado com sucesso para " + candidate.getName() + ".")
                .build();
    }

    public synchronized void replaceVotes(List<VoteRecord> loadedVotes) {
        votesByUser.clear();
        for (VoteRecord vote : loadedVotes) {
            votesByUser.put(vote.getUserId(), vote.getCandidateId());
        }
    }

    public synchronized List<VoteRecord> listVoteRecords() {
        return votesByUser.entrySet().stream()
                .map(entry -> VoteRecord.newBuilder()
                        .setUserId(entry.getKey())
                        .setCandidateId(entry.getValue())
                        .build())
                .sorted(Comparator.comparing(VoteRecord::getUserId))
                .toList();
    }

    public ResultsResponse getResults() {
        boolean votingOpen = votingSessionService.isVotingOpen();
        List<Candidate> allCandidates = candidateService.listAllCandidates();
        int totalVotes = votesByUser.size();

        List<CandidateResult> results = new ArrayList<>();
        CandidateResult winner = null;

        for (Candidate candidate : allCandidates) {
            int votes = (int) votesByUser.values().stream()
                    .filter(candidate.getId()::equals)
                    .count();

            double percentage = totalVotes == 0 ? 0.0 : (votes * 100.0) / totalVotes;
            CandidateResult result = CandidateResult.newBuilder()
                    .setCandidateId(candidate.getId())
                    .setCandidateName(candidate.getName())
                    .setActive(candidate.getActive())
                    .setVotes(votes)
                    .setPercentage(percentage)
                    .build();
            results.add(result);

            if (winner == null || result.getVotes() > winner.getVotes()) {
                winner = result;
            }
        }

        results.sort(Comparator.comparingInt(CandidateResult::getVotes).reversed()
                .thenComparing(CandidateResult::getCandidateName));

        ResultsResponse.Builder builder = ResultsResponse.newBuilder()
                .setTotalVotes(totalVotes)
                .setVotingOpen(votingOpen)
                .addAllResults(results);

        if (winner != null && winner.getVotes() > 0) {
            builder.setWinnerCandidateId(winner.getCandidateId())
                    .setWinnerCandidateName(winner.getCandidateName());
        }

        return builder.build();
    }

    private GenericResponse failure(String message) {
        return GenericResponse.newBuilder()
                .setSuccess(false)
                .setMessage(message)
                .build();
    }
}
