package fi.tamk.swarch.price;

import fi.tamk.swarch.event.Header;
import fi.tamk.swarch.event.Price;
import fi.tamk.swarch.event.PricesPublished;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Component
public class PricePublisher {

    private static final Logger log = LoggerFactory.getLogger(PricePublisher.class);

    private final PriceClient client;
    private final JmsTemplate jmsTemplate;
    private final String topic;

    public PricePublisher(PriceClient client, JmsTemplate jmsTemplate,
                          @Value("${app.topic.prices}") String topic) {
        this.client = client;
        this.jmsTemplate = jmsTemplate;
        this.topic = topic;
    }

    /** Runs once at startup and then every app.price.interval-ms. */
    @Scheduled(fixedRateString = "${app.price.interval-ms}")
    public void fetchAndPublish() {
        try {
            OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
            List<Price> prices = upcoming(client.fetch(), now);
            if (prices.isEmpty()) {
                log.warn("No current or future prices available, nothing published");
                return;
            }

            Header header = new Header();
            header.setEventId(UUID.randomUUID());
            header.setTimestamp(now);

            PricesPublished event = new PricesPublished();
            event.setHeader(header);
            event.setPrices(prices);

            jmsTemplate.convertAndSend(topic, event);
            log.info("Published PricesPublished {} with {} periods to {}", header.getEventId(), prices.size(), topic);
        } catch (Exception e) {
            log.error("Fetching or publishing prices failed, trying again on the next run", e);
        }
    }

    static List<Price> upcoming(List<Price> prices, OffsetDateTime now) {
        return prices.stream().filter(p -> p.getEndDate().isAfter(now)).toList();
    }
}
