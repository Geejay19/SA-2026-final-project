package fi.tamk.swarch.alert.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Evaluates the limits every minute. The price period changes every 15 minutes without any
 * event arriving, so without this timer a new period could cross a limit unnoticed.
 */
@Component
public class ScheduledEvaluation {

    private static final Logger log = LoggerFactory.getLogger(ScheduledEvaluation.class);

    private final LimitEvaluator evaluator;

    public ScheduledEvaluation(LimitEvaluator evaluator) {
        this.evaluator = evaluator;
    }

    @Scheduled(initialDelay = 10_000, fixedDelay = 60_000)
    public void evaluate() {
        try {
            evaluator.evaluate();
        } catch (RuntimeException e) {
            // Keep the timer alive. The next run tries again.
            log.warn("Scheduled evaluation failed", e);
        }
    }
}
