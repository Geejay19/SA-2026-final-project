package fi.tamk.swarch.notification;

import fi.tamk.swarch.event.Price;
import fi.tamk.swarch.event.PricesPublished;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

@Component
public class PricesListener {

    private static final Logger log = LoggerFactory.getLogger(PricesListener.class);

    private final DiscordClient discord;
    private final Clock clock;
    private LocalDate lastReported;

    @org.springframework.beans.factory.annotation.Autowired
    public PricesListener(DiscordClient discord) {
        this(discord, Clock.systemUTC());
    }

    PricesListener(DiscordClient discord, Clock clock) {
        this.discord = discord;
        this.clock = clock;
    }

    @JmsListener(destination = "${app.topic.prices}",
            containerFactory = "pricesListenerFactory",
            subscription = "notification-prices")
    public void onPrices(PricesPublished event) {
        log.info("Received PricesPublished {} with {} periods", event.getHeader().getEventId(), event.getPrices().size());

        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Price> upcoming = event.getPrices().stream().filter(p -> p.getEndDate().isAfter(now)).toList();
        if (upcoming.isEmpty()) {
            return;
        }

        LocalDate latest = upcoming.stream()
                .map(p -> p.getStartDate().atZoneSameInstant(MessageFormatter.HELSINKI).toLocalDate())
                .max(Comparator.naturalOrder())
                .orElseThrow();
        if (lastReported != null && !latest.isAfter(lastReported)) {
            return;
        }

        Price cheapest = upcoming.stream().min(Comparator.comparing(Price::getPrice)).orElseThrow();
        discord.send(MessageFormatter.cheapest(cheapest));
        // Remembered only after a successful send, so a redelivered event tries again.
        lastReported = latest;
        log.info("Cheapest period sent to Discord");
    }
}
