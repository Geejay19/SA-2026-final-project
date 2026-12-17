package fi.tamk.swarch.alert.service;

import fi.tamk.swarch.alert.model.PriceLimit;
import fi.tamk.swarch.alert.model.PricePeriod;
import fi.tamk.swarch.alert.repository.PriceLimitRepository;
import fi.tamk.swarch.alert.repository.PricePeriodRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Checks every limit against the current price. It runs after prices arrive, after a limit
 * is added and on a timer. The lock makes sure two runs never overlap, otherwise both could
 * see "not crossed yet" and publish the same alert twice.
 */
@Service
public class LimitEvaluator {

    private static final Logger log = LoggerFactory.getLogger(LimitEvaluator.class);

    private final PriceLimitRepository limits;
    private final PricePeriodRepository periods;
    private final AlertPublisher publisher;
    private final Clock clock;
    private final ReentrantLock lock = new ReentrantLock();

    public LimitEvaluator(PriceLimitRepository limits, PricePeriodRepository periods,
                          AlertPublisher publisher, Clock clock) {
        this.limits = limits;
        this.periods = periods;
        this.publisher = publisher;
        this.clock = clock;
    }

    public void evaluate() {
        lock.lock();
        try {
            Instant now = clock.instant();
            Optional<PricePeriod> current =
                    periods.findFirstByStartTimeLessThanEqualAndEndTimeGreaterThanEqual(now, now);
            if (current.isEmpty()) {
                return;
            }
            for (PriceLimit limit : limits.findAll()) {
                evaluate(limit, current.get());
            }
        } finally {
            lock.unlock();
        }
    }

    private void evaluate(PriceLimit limit, PricePeriod period) {
        boolean crossedNow = limit.isCrossedBy(period.getPrice());
        if (crossedNow && !limit.isCrossed()) {
            // Publish first. If publishing fails, crossed stays false and the next run tries again.
            publisher.publish(limit, period);
            limit.setCrossed(true);
            limits.save(limit);
            log.info("Limit {} crossed at price {}", limit.getId(), period.getPrice());
        } else if (!crossedNow && limit.isCrossed()) {
            limit.setCrossed(false);
            limits.save(limit);
            log.info("Limit {} is no longer crossed", limit.getId());
        }
    }
}
