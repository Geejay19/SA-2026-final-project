package fi.tamk.swarch.alert.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import fi.tamk.swarch.alert.model.Direction;
import fi.tamk.swarch.alert.model.PriceLimit;
import fi.tamk.swarch.alert.model.PricePeriod;
import fi.tamk.swarch.event.PriceLimitCrossed;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jms.core.JmsTemplate;

class AlertEventPublisherTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:07:00Z");

    @Test
    void sendsEventMatchingTheContractToTheAlertsTopic() {
        JmsTemplate jms = mock(JmsTemplate.class);
        AlertEventPublisher publisher =
                new AlertEventPublisher(jms, "topic.yasas.alerts", Clock.fixed(NOW, ZoneOffset.UTC));
        PriceLimit limit = new PriceLimit(Direction.BELOW, 7.0);
        PricePeriod period = new PricePeriod(Instant.parse("2026-12-15T10:00:00Z"),
                Instant.parse("2026-12-15T10:14:59.999Z"), 6.246);

        publisher.publish(limit, period);

        ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
        verify(jms).convertAndSend(eq("topic.yasas.alerts"), sent.capture());
        PriceLimitCrossed event = (PriceLimitCrossed) sent.getValue();
        assertNotNull(event.getHeader().getEventId());
        assertEquals(OffsetDateTime.parse("2026-12-15T10:07:00Z"), event.getHeader().getTimestamp());
        assertEquals(PriceLimitCrossed.Direction.BELOW, event.getDirection());
        assertEquals(7.0, event.getLimit());
        assertEquals(6.246, event.getPrice());
        assertEquals(OffsetDateTime.parse("2026-12-15T10:00:00Z"), event.getPeriodStart());
    }
}
