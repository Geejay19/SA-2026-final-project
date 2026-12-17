package fi.tamk.swarch.alert.repository;

import fi.tamk.swarch.alert.model.PriceLimit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PriceLimitRepository extends JpaRepository<PriceLimit, Long> {
}
