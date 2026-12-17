package fi.tamk.swarch.price;

import fi.tamk.swarch.event.Price;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PricePublisherTest {

    private Price periodEnding(String end) {
        Price price = new Price();
        price.setEndDate(OffsetDateTime.parse(end));
        return price;
    }

    @Test
    void keepsOnlyPeriodsThatHaveNotEnded() {
        Price past = periodEnding("2026-12-17T09:59:59Z");
        Price current = periodEnding("2026-12-17T10:14:59Z");
        Price future = periodEnding("2026-12-17T10:29:59Z");

        assertEquals(List.of(current, future),
                PricePublisher.upcoming(List.of(past, current, future), OffsetDateTime.parse("2026-12-17T10:05:00Z")));
    }
}
