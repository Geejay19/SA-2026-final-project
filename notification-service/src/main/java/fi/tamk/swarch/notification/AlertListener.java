package fi.tamk.swarch.notification;

import fi.tamk.swarch.event.PriceLimitCrossed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
public class AlertListener {

    private static final Logger log = LoggerFactory.getLogger(AlertListener.class);

    private final DiscordClient discord;

    public AlertListener(DiscordClient discord) {
        this.discord = discord;
    }

    @JmsListener(destination = "${app.topic.alerts}",
            containerFactory = "alertsListenerFactory",
            subscription = "notification-alerts")
    public void onAlert(PriceLimitCrossed event) {
        log.info("Received PriceLimitCrossed {} for limit {}", event.getHeader().getEventId(), event.getLimitId());
        discord.send(MessageFormatter.alert(event));
        log.info("Alert sent to Discord");
    }
}
