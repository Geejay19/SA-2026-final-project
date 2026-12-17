package fi.tamk.swarch.alert.repository;

import fi.tamk.swarch.alert.model.PricePeriod;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PricePeriodRepository extends JpaRepository<PricePeriod, Long> {

    Optional<PricePeriod> findByStartTime(Instant startTime);

    /** The period that covers the given moment: start_time <= now <= end_time. */
    Optional<PricePeriod> findFirstByStartTimeLessThanEqualAndEndTimeGreaterThanEqual(Instant a, Instant b);
}
