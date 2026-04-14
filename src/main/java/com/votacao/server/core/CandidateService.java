package com.votacao.server.core;

import com.votacao.proto.Candidate;
import com.votacao.proto.GenericResponse;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class CandidateService {

    private final Map<String, Candidate> candidates = new ConcurrentHashMap<>();

    public CandidateService() {
        seedCandidates();
    }

    public List<Candidate> listActiveCandidates() {
        return candidates.values().stream()
                .filter(Candidate::getActive)
                .sorted(Comparator.comparing(Candidate::getName))
                .collect(Collectors.toList());
    }

    public List<Candidate> listAllCandidates() {
        return candidates.values().stream()
                .sorted(Comparator.comparing(Candidate::getName))
                .collect(Collectors.toList());
    }

    public Candidate findById(String candidateId) {
        return candidates.get(candidateId);
    }

    public synchronized void replaceAllCandidates(List<Candidate> loadedCandidates) {
        candidates.clear();
        for (Candidate candidate : loadedCandidates) {
            candidates.put(candidate.getId(), candidate);
        }
    }

    public GenericResponse addCandidate(String candidateId, String candidateName) {
        String normalizedId = candidateId == null ? "" : candidateId.trim();
        String normalizedName = candidateName == null ? "" : candidateName.trim();

        if (normalizedId.isBlank()) {
            return failure("O ID do candidato é obrigatório.");
        }
        if (normalizedName.isBlank()) {
            return failure("O nome do candidato é obrigatório.");
        }
        if (candidates.containsKey(normalizedId)) {
            return failure("Já existe um candidato com esse ID.");
        }

        candidates.put(normalizedId, Candidate.newBuilder()
                .setId(normalizedId)
                .setName(normalizedName)
                .setActive(true)
                .build());

        return success("Candidato " + normalizedName + " adicionado com sucesso.");
    }

    public GenericResponse removeCandidate(String candidateId) {
        String normalizedId = candidateId == null ? "" : candidateId.trim();
        Candidate existing = candidates.get(normalizedId);
        if (existing == null) {
            return failure("Candidato não encontrado.");
        }
        if (!existing.getActive()) {
            return failure("O candidato já está inativo.");
        }

        candidates.put(normalizedId, existing.toBuilder().setActive(false).build());
        return success("Candidato " + existing.getName() + " removido da votação.");
    }

    private GenericResponse success(String message) {
        return GenericResponse.newBuilder().setSuccess(true).setMessage(message).build();
    }

    private GenericResponse failure(String message) {
        return GenericResponse.newBuilder().setSuccess(false).setMessage(message).build();
    }

    private void seedCandidates() {
        candidates.put("c1", Candidate.newBuilder().setId("c1").setName("Ana Silva").setActive(true).build());
        candidates.put("c2", Candidate.newBuilder().setId("c2").setName("Bruno Costa").setActive(true).build());
        candidates.put("c3", Candidate.newBuilder().setId("c3").setName("Carla Souza").setActive(true).build());
    }
}
