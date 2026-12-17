package fi.tamk.swarch.notification;

import fi.tamk.swarch.event.Price;
import fi.tamk.swarch.event.PriceLimitCrossed;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Turns events into readable text. Times are shown in Finnish time. */
final class MessageFormatter {

    static final ZoneId HELSINKI = ZoneId.of("Europe/Helsinki");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_AND_TIME = DateTimeFormatter.ofPattern("dd.MM 'at' HH:mm");

    private MessageFormatter() {
    }

    static String alert(PriceLimitCrossed event) {
        return String.format(Locale.ROOT, "Price is %s your limit %s c/kWh: now %s c/kWh (from %s)",
                event.getDirection().value(), event.getLimit(), event.getPrice(),
                local(event.getPeriodStart(), TIME));
    }

    static String cheapest(Price price) {
        return String.format(Locale.ROOT, "Cheapest coming period: %s c/kWh, %s",
                price.getPrice(), local(price.getStartDate(), DATE_AND_TIME));
    }

    private static String local(OffsetDateTime time, DateTimeFormatter format) {
        return time.atZoneSameInstant(HELSINKI).format(format);
    }
}
