package fi.tamk.swarch.notification;

import fi.tamk.swarch.event.Header;
import fi.tamk.swarch.event.Price;
import fi.tamk.swarch.event.PricesPublished;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PricesListenerTest {

    private final DiscordClient discord = mock(DiscordClient.class);
    private final PricesListener listener = new PricesListener(discord,
            Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC));

    private Price price(double value, String start) {
        Price price = new Price();
        price.setPrice(value);
        price.setStartDate(OffsetDateTime.parse(start));
        price.setEndDate(OffsetDateTime.parse(start).plusMinutes(15));
        return price;
    }

    private PricesPublished event(Price... prices) {
        Header header = new Header();
        header.setEventId(UUID.randomUUID());
        PricesPublished event = new PricesPublished();
        event.setHeader(header);
        event.setPrices(List.of(prices));
        return event;
    }

    @Test
    void sendsTheCheapestUpcomingPeriodInFinnishTime() {
        listener.onPrices(event(price(1.0, "2026-12-17T08:00:00Z"),
                price(4.1, "2026-12-17T13:15:00Z"), price(9.0, "2026-12-17T14:00:00Z")));
        verify(discord).send("Cheapest coming period: 4.1 c/kWh, 17.12 at 15:15");
    }

    @Test
    void doesNotRepeatForTheSameDay() {
        PricesPublished event = event(price(4.1, "2026-12-17T13:15:00Z"));
        listener.onPrices(event);
        listener.onPrices(event);
        verify(discord, times(1)).send(anyString());
    }

    @Test
    void triesAgainIfDiscordFailed() {
        doThrow(new IllegalStateException()).doNothing().when(discord).send(anyString());
        PricesPublished event = event(price(4.1, "2026-12-17T13:15:00Z"));
        assertThrows(IllegalStateException.class, () -> listener.onPrices(event));
        listener.onPrices(event);
        verify(discord, times(2)).send(anyString());
    }
}
