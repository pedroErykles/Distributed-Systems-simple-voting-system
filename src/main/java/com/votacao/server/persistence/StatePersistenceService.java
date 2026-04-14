package com.votacao.server.persistence;

import com.votacao.proto.StateSnapshot;
import com.votacao.server.core.ServerContext;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class StatePersistenceService {

    private final Path snapshotPath;

    public StatePersistenceService(Path snapshotPath) {
        this.snapshotPath = snapshotPath;
    }

    public StateSnapshot loadSnapshot() throws IOException {
        if (!Files.exists(snapshotPath)) {
            return null;
        }

        try (InputStream inputStream = Files.newInputStream(snapshotPath)) {
            return StateSnapshot.parseFrom(inputStream);
        }
    }

    public synchronized void saveSnapshot(ServerContext context) throws IOException {
        Files.createDirectories(snapshotPath.getParent());

        StateSnapshot snapshot = StateSnapshot.newBuilder()
                .addAllCandidates(context.candidateService().listAllCandidates())
                .addAllVotes(context.voteService().listVoteRecords())
                .addAllNotices(context.noticeService().listNotices())
                .setSessionStartEpochMillis(context.votingSessionService().getStartTime().toEpochMilli())
                .setSessionEndEpochMillis(context.votingSessionService().getEndTime().toEpochMilli())
                .setVotingClosed(context.votingSessionService().isClosed())
                .build();

        try (OutputStream outputStream = Files.newOutputStream(snapshotPath)) {
            snapshot.writeTo(outputStream);
        }
    }

    public Path snapshotPath() {
        return snapshotPath;
    }
}
