package fi.tamk.swarch.alert.messaging;

import fi.tamk.swarch.alert.config.JmsConfig;
import fi.tamk.swarch.alert.service.LimitEvaluator;
import fi.tamk.swarch.alert.service.PriceIngestService;
import fi.tamk.swarch.event.PricesPublished;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/** Receives PricesPublished from the prices topic through a durable subscription. */
@Component
public class PricesListener {

    private static final Logger log = LoggerFactory.getLogger(PricesListener.class);

    private final PriceIngestService ingest;
    private final LimitEvaluator evaluator;

    public PricesListener(PriceIngestService ingest, LimitEvaluator evaluator) {
        this.ingest = ingest;
        this.evaluator = evaluator;
    }

    @JmsListener(
            destination = "${app.topic.prices}",
            containerFactory = "pricesListenerFactory",
            subscription = JmsConfig.PRICES_SUBSCRIPTION)
    public void onPricesPublished(PricesPublished event) {
        log.info("PricesPublished {} with {} periods",
                event.getHeader().getEventId(), event.getPrices().size());
        ingest.store(event);
        evaluator.evaluate();
    }
}
