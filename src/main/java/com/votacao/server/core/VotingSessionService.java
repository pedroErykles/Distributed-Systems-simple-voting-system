package com.votacao.server.core;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class VotingSessionService {

    private final Instant startTime;
    private final Instant endTime;
    private final AtomicBoolean closed;
    private final ScheduledExecutorService scheduler;

    public VotingSessionService(Duration duration) {
        this(Instant.now(), Instant.now().plus(duration), false);
    }

    public VotingSessionService(Instant startTime, Instant endTime, boolean alreadyClosed) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.closed = new AtomicBoolean(alreadyClosed || !Instant.now().isBefore(endTime));
        this.scheduler = Executors.newSingleThreadScheduledExecutor();

        if (!this.closed.get()) {
            long delayMillis = Math.max(0, Duration.between(Instant.now(), endTime).toMillis());
            scheduler.schedule(this::closeVoting, delayMillis, TimeUnit.MILLISECONDS);
        } else {
            scheduler.shutdown();
        }
    }

    public boolean isVotingOpen() {
        if (!closed.get() && Instant.now().isAfter(endTime)) {
            closeVoting();
        }
        return !closed.get();
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public boolean isClosed() {
        return closed.get();
    }

    public long getRemainingSeconds() {
        if (!isVotingOpen()) {
            return 0;
        }
        return Math.max(0, Duration.between(Instant.now(), endTime).toSeconds());
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }

    private void closeVoting() {
        if (closed.compareAndSet(false, true)) {
            System.out.println("Votação encerrada automaticamente em: " + Instant.now());
            scheduler.shutdown();
        }
    }
}
