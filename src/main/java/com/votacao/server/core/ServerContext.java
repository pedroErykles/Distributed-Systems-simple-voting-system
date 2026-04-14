package com.votacao.server.core;

import com.votacao.proto.StateSnapshot;
import com.votacao.server.persistence.StatePersistenceService;
import com.votacao.server.udp.NoticeService;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

public class ServerContext {

    private final AuthService authService;
    private final CandidateService candidateService;
    private final VotingSessionService votingSessionService;
    private final VoteService voteService;
    private final NoticeService noticeService;
    private final StatePersistenceService persistenceService;

    public ServerContext(Duration votingDuration, Path snapshotPath) {
        this.authService = new AuthService();
        this.candidateService = new CandidateService();
        this.noticeService = new NoticeService();
        this.persistenceService = new StatePersistenceService(snapshotPath);

        StateSnapshot snapshot = loadSnapshotSafely();
        if (snapshot != null) {
            this.votingSessionService = new VotingSessionService(
                    Instant.ofEpochMilli(snapshot.getSessionStartEpochMillis()),
                    Instant.ofEpochMilli(snapshot.getSessionEndEpochMillis()),
                    snapshot.getVotingClosed());
            this.voteService = new VoteService(votingSessionService, candidateService, authService);
            candidateService.replaceAllCandidates(snapshot.getCandidatesList());
            voteService.replaceVotes(snapshot.getVotesList());
            noticeService.replaceNotices(snapshot.getNoticesList());
            System.out.println("Estado anterior restaurado de " + snapshotPath.toAbsolutePath());
        } else {
            this.votingSessionService = new VotingSessionService(votingDuration);
            this.voteService = new VoteService(votingSessionService, candidateService, authService);
            persistQuietly();
        }
    }

    public AuthService authService() {
        return authService;
    }

    public CandidateService candidateService() {
        return candidateService;
    }

    public VotingSessionService votingSessionService() {
        return votingSessionService;
    }

    public VoteService voteService() {
        return voteService;
    }

    public NoticeService noticeService() {
        return noticeService;
    }

    public StatePersistenceService persistenceService() {
        return persistenceService;
    }

    public void persistQuietly() {
        try {
            persistenceService.saveSnapshot(this);
        } catch (IOException e) {
            System.err.println("Falha ao persistir estado do servidor: " + e.getMessage());
        }
    }

    public void shutdown() {
        persistQuietly();
        votingSessionService.shutdown();
    }

    private StateSnapshot loadSnapshotSafely() {
        try {
            return persistenceService.loadSnapshot();
        } catch (IOException e) {
            System.err.println("Falha ao carregar snapshot anterior. Iniciando com estado padrão: " + e.getMessage());
            return null;
        }
    }
}
