package com.nicabstation.outbox.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "nicab.notification.enabled",
        havingValue = "true"
)
public class OutboxNotificationRelay {

    private final JdbcTemplate jdbcTemplate;
    private final String notificationUrl;
    private final String internalKey;

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3))
                    .build();

    public OutboxNotificationRelay(

            JdbcTemplate jdbcTemplate,

            @Value("${nicab.notification.url}")
            String notificationUrl,

            @Value("${nicab.notification.internal-key}")
            String internalKey

    ) {
        if (internalKey.length() < 32) {
            throw new IllegalArgumentException(
                    "Internal service key is too short"
            );
        }

        this.jdbcTemplate = jdbcTemplate;
        this.notificationUrl = notificationUrl;
        this.internalKey = internalKey;
    }

    private record OutboxEvent(
            UUID id,
            String body
    ) {
    }

    @Scheduled(fixedDelay = 5000)
    public void dispatch() {

        List<OutboxEvent> events = jdbcTemplate.query("""
                SELECT
                    id,
                    jsonb_build_object(
                        'eventId', id,
                        'orderId', payload ->> 'orderId',
                        'buyerId',
                            (payload ->> 'buyerId')::BIGINT
                    )::TEXT AS body
                FROM outbox_events
                WHERE event_type = 'ORDER_PAID'
                  AND notification_delivered_at IS NULL
                ORDER BY created_at, id
                LIMIT 20
                """,
                (rs, rowNum) -> new OutboxEvent(
                        rs.getObject("id", UUID.class),
                        rs.getString("body")
                )
        );

        for (OutboxEvent event : events) {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            notificationUrl
                                    + "/internal/events/order-paid"
                    ))
                    .header(
                            "Content-Type",
                            "application/json"
                    )
                    .header(
                            "X-Internal-Key",
                            internalKey
                    )
                    .timeout(Duration.ofSeconds(5))
                    .POST(
                            HttpRequest.BodyPublishers
                                    .ofString(event.body())
                    )
                    .build();

            try {

                HttpResponse<Void> response = httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.discarding()
                );

                if (response.statusCode() == 204) {

                    jdbcTemplate.update("""
                            UPDATE outbox_events
                            SET notification_delivered_at = NOW()
                            WHERE id = ?
                              AND notification_delivered_at IS NULL
                            """,
                            event.id()
                    );
                }

            } catch (IOException e) {

                System.err.println(
                        "Notification delivery failed: " + event.id()
                );

                return;

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
