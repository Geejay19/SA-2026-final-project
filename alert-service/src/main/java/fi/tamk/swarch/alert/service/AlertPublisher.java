package fi.tamk.swarch.alert.service;

import fi.tamk.swarch.alert.model.PriceLimit;
import fi.tamk.swarch.alert.model.PricePeriod;

/** Sends a PriceLimitCrossed event. Throws if the event could not be sent. */
public interface AlertPublisher {

    void publish(PriceLimit limit, PricePeriod period);
}
