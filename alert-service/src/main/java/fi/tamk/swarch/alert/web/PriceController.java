package fi.tamk.swarch.alert.web;

import fi.tamk.swarch.alert.repository.PricePeriodRepository;
import java.time.Instant;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PriceController {

    private final PricePeriodRepository periods;

    public PriceController(PricePeriodRepository periods) {
        this.periods = periods;
    }

    @GetMapping("/prices/current")
    public ResponseEntity<PriceResponse> current() {
        Instant now = Instant.now();
        return periods.findFirstByStartTimeLessThanEqualAndEndTimeGreaterThanEqual(now, now)
                .map(p -> ResponseEntity.ok(PriceResponse.from(p)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
