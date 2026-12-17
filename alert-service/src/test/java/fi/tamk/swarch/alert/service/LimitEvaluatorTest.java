package fi.tamk.swarch.alert.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import fi.tamk.swarch.alert.model.Direction;
import fi.tamk.swarch.alert.model.PriceLimit;
import fi.tamk.swarch.alert.model.PricePeriod;
import fi.tamk.swarch.alert.repository.PriceLimitRepository;
import fi.tamk.swarch.alert.repository.PricePeriodRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class LimitEvaluatorTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:07:00Z");

    private PriceLimitRepository limits;
    private PricePeriodRepository periods;
    private AlertPublisher publisher;
    private LimitEvaluator evaluator;

    @BeforeEach
    void setUp() {
        limits = mock(PriceLimitRepository.class);
        periods = mock(PricePeriodRepository.class);
        publisher = mock(AlertPublisher.class);
        evaluator = new LimitEvaluator(limits, periods, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void currentPrice(double price) {
        PricePeriod period = new PricePeriod(Instant.parse("2026-12-15T10:00:00Z"),
                Instant.parse("2026-12-15T10:14:59.999Z"), price);
        when(periods.findFirstByStartTimeLessThanEqualAndEndTimeGreaterThanEqual(NOW, NOW))
                .thenReturn(Optional.of(period));
    }

    @Test
    void crossingPublishesOnceAndThenSavesCrossed() {
        PriceLimit limit = new PriceLimit(Direction.BELOW, 7.0);
        when(limits.findAll()).thenReturn(List.of(limit));
        currentPrice(6.2);

        evaluator.evaluate();

        InOrder order = inOrder(publisher, limits);
        order.verify(publisher).publish(any(), any());
        order.verify(limits).save(limit);
        assertTrue(limit.isCrossed());
    }

    @Test
    void sameCrossedPriceDoesNotPublishAgain() {
        PriceLimit limit = new PriceLimit(Direction.BELOW, 7.0);
        when(limits.findAll()).thenReturn(List.of(limit));
        currentPrice(6.2);

        evaluator.evaluate();
        evaluator.evaluate();
        evaluator.evaluate();

        verify(publisher, times(1)).publish(any(), any());
        verify(limits, times(1)).save(any());
    }

    @Test
    void leavingTheCrossedSideResetsWithoutPublishing() {
        PriceLimit limit = new PriceLimit(Direction.BELOW, 7.0);
        limit.setCrossed(true);
        when(limits.findAll()).thenReturn(List.of(limit));
        currentPrice(8.0);

        evaluator.evaluate();

        assertFalse(limit.isCrossed());
        verify(limits).save(limit);
        verifyNoInteractions(publisher);
    }

    @Test
    void afterResetTheNextCrossingPublishesAgain() {
        PriceLimit limit = new PriceLimit(Direction.ABOVE, 10.0);
        when(limits.findAll()).thenReturn(List.of(limit));

        currentPrice(11.0);
        evaluator.evaluate();
        currentPrice(9.0);
        evaluator.evaluate();
        currentPrice(12.0);
        evaluator.evaluate();

        verify(publisher, times(2)).publish(any(), any());
    }

    @Test
    void equalPriceIsNotACrossing() {
        PriceLimit below = new PriceLimit(Direction.BELOW, 7.0);
        PriceLimit above = new PriceLimit(Direction.ABOVE, 7.0);
        when(limits.findAll()).thenReturn(List.of(below, above));
        currentPrice(7.0);

        evaluator.evaluate();

        verifyNoInteractions(publisher);
        verify(limits, never()).save(any());
    }

    @Test
    void noCurrentPriceDoesNothing() {
        when(periods.findFirstByStartTimeLessThanEqualAndEndTimeGreaterThanEqual(NOW, NOW))
                .thenReturn(Optional.empty());

        evaluator.evaluate();

        verifyNoInteractions(publisher);
        verify(limits, never()).save(any());
    }

    @Test
    void failedPublishLeavesLimitUncrossedSoItIsRetried() {
        PriceLimit limit = new PriceLimit(Direction.BELOW, 7.0);
        when(limits.findAll()).thenReturn(List.of(limit));
        currentPrice(6.2);
        doThrow(new IllegalStateException("broker down")).when(publisher).publish(any(), any());

        assertThrows(IllegalStateException.class, () -> evaluator.evaluate());

        assertFalse(limit.isCrossed());
        verify(limits, never()).save(any());
    }
}
