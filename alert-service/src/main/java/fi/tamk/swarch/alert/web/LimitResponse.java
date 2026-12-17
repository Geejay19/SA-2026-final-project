package fi.tamk.swarch.alert.web;

import fi.tamk.swarch.alert.model.Direction;
import fi.tamk.swarch.alert.model.PriceLimit;

public record LimitResponse(Long id, Direction direction, double limit) {

    public static LimitResponse from(PriceLimit l) {
        return new LimitResponse(l.getId(), l.getDirection(), l.getPriceLimit());
    }
}
