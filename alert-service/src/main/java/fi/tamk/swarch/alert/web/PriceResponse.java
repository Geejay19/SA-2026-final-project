package fi.tamk.swarch.alert.web;

import fi.tamk.swarch.alert.model.PricePeriod;
import java.time.Instant;

public record PriceResponse(double price, Instant startDate, Instant endDate) {

    public static PriceResponse from(PricePeriod p) {
        return new PriceResponse(p.getPrice(), p.getStartTime(), p.getEndTime());
    }
}
