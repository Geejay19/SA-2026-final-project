package fi.tamk.swarch.alert.service;

import fi.tamk.swarch.alert.model.PricePeriod;
import fi.tamk.swarch.alert.repository.PricePeriodRepository;
import fi.tamk.swarch.event.Price;
import fi.tamk.swarch.event.PricesPublished;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Saves received prices. Receiving the same prices again changes nothing. */
@Service
public class PriceIngestService {

    private final PricePeriodRepository periods;

    public PriceIngestService(PricePeriodRepository periods) {
        this.periods = periods;
    }

    @Transactional
    public void store(PricesPublished event) {
        for (Price p : event.getPrices()) {
            Instant start = p.getStartDate().toInstant();
            Instant end = p.getEndDate().toInstant();
            periods.findByStartTime(start).ifPresentOrElse(
                    existing -> {
                        existing.setEndTime(end);
                        existing.setPrice(p.getPrice());
                    },
                    () -> periods.save(new PricePeriod(start, end, p.getPrice())));
        }
    }
}
