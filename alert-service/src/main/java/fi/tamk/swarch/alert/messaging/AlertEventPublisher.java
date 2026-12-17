package fi.tamk.swarch.alert.messaging;

import fi.tamk.swarch.alert.model.PriceLimit;
import fi.tamk.swarch.alert.model.PricePeriod;
import fi.tamk.swarch.alert.service.AlertPublisher;
import fi.tamk.swarch.event.Header;
import fi.tamk.swarch.event.PriceLimitCrossed;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

/** Publishes PriceLimitCrossed to the alerts topic. Each event gets a new id and the current time. */
@Component
public class AlertEventPublisher implements AlertPublisher {

    private final JmsTemplate jmsTemplate;
    private final String alertsTopic;
    private final Clock clock;

    public AlertEventPublisher(JmsTemplate jmsTemplate, @Value("${app.topic.alerts}") String alertsTopic,
                               Clock clock) {
        this.jmsTemplate = jmsTemplate;
        this.alertsTopic = alertsTopic;
        this.clock = clock;
    }

    @Override
    public void publish(PriceLimit limit, PricePeriod period) {
        jmsTemplate.convertAndSend(alertsTopic, toEvent(limit, period));
    }

    PriceLimitCrossed toEvent(PriceLimit limit, PricePeriod period) {
        Header header = new Header();
        header.setEventId(UUID.randomUUID());
        header.setTimestamp(OffsetDateTime.now(clock));

        PriceLimitCrossed event = new PriceLimitCrossed();
        event.setHeader(header);
        event.setLimitId(limit.getId());
        event.setDirection(PriceLimitCrossed.Direction.fromValue(limit.getDirection().name()));
        event.setLimit(limit.getPriceLimit());
        event.setPrice(period.getPrice());
        event.setPeriodStart(period.getStartTime().atOffset(ZoneOffset.UTC));
        return event;
    }
}
