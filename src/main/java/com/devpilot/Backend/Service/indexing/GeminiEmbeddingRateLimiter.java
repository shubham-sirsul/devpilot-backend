package com.devpilot.Backend.Service.indexing;


import java.util.ArrayDeque;
import java.util.Deque;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GeminiEmbeddingRateLimiter {

    private static final long WINDOW_NANOS = 60_000_000_000L;

    private final int tokensPerMinute;

    private final Deque<Reservation> reservations = new ArrayDeque<>();

    private int usedTokens = 0;

    public GeminiEmbeddingRateLimiter(
            @Value("${app.embedding.rate-limit.tokens-per-minute:24000}")
            int tokensPerMinute) {

        if (tokensPerMinute <= 0) {
            throw new IllegalArgumentException(
                    "Embedding token limit must be positive");
        }

        this.tokensPerMinute = tokensPerMinute;
    }

    public synchronized void acquire(int requestedTokens) {

        if (requestedTokens <= 0) {
            return;
        }

        if (requestedTokens > tokensPerMinute) {
            throw new IllegalArgumentException(
                    "Embedding batch exceeds the configured tokens-per-minute budget");
        }

        while (true) {

            long now = System.nanoTime();

            removeExpiredReservations(now);

            if (usedTokens + requestedTokens <= tokensPerMinute) {

                reservations.addLast(
                        new Reservation(now, requestedTokens));

                usedTokens += requestedTokens;

                return;
            }

            Reservation oldest = reservations.peekFirst();

            long waitNanos =
                    oldest.timestampNanos() + WINDOW_NANOS - now;

            if (waitNanos > 0) {

                long waitMillis =
                        Math.max(1, (waitNanos + 999_999) / 1_000_000);

                try {
                    wait(waitMillis);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "Interrupted while waiting for Gemini rate limit",
                            ex);
                }
            }
        }
    }

    private void removeExpiredReservations(long now) {

        while (!reservations.isEmpty()) {

            Reservation oldest = reservations.peekFirst();

            if (now - oldest.timestampNanos() < WINDOW_NANOS) {
                break;
            }

            usedTokens -= oldest.tokens();

            reservations.removeFirst();
        }
    }

    private record Reservation(long timestampNanos, int tokens) {
    }
}
