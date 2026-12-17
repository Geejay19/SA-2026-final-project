package fi.tamk.swarch.alert.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PriceLimitTest {

    @Test
    void belowIsCrossedWhenPriceIsLower() {
        PriceLimit limit = new PriceLimit(Direction.BELOW, 7.0);
        assertTrue(limit.isCrossedBy(6.9));
        assertFalse(limit.isCrossedBy(7.1));
    }

    @Test
    void aboveIsCrossedWhenPriceIsHigher() {
        PriceLimit limit = new PriceLimit(Direction.ABOVE, 20.0);
        assertTrue(limit.isCrossedBy(20.1));
        assertFalse(limit.isCrossedBy(19.9));
    }

    @Test
    void equalPriceDoesNotCrossEitherDirection() {
        assertFalse(new PriceLimit(Direction.BELOW, 7.0).isCrossedBy(7.0));
        assertFalse(new PriceLimit(Direction.ABOVE, 7.0).isCrossedBy(7.0));
    }
}
