package fi.tamk.swarch.alert.web;

import fi.tamk.swarch.alert.model.PriceLimit;
import fi.tamk.swarch.alert.repository.PriceLimitRepository;
import fi.tamk.swarch.alert.service.LimitEvaluator;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The user's way to manage price limits. Not used between applications. */
@RestController
public class LimitController {

    private static final Logger log = LoggerFactory.getLogger(LimitController.class);

    private final PriceLimitRepository limits;
    private final LimitEvaluator evaluator;

    public LimitController(PriceLimitRepository limits, LimitEvaluator evaluator) {
        this.limits = limits;
        this.evaluator = evaluator;
    }

    @PostMapping("/limits")
    public ResponseEntity<LimitResponse> add(@Valid @RequestBody LimitRequest request) {
        PriceLimit saved = limits.save(new PriceLimit(request.direction(), request.limit()));
        try {
            evaluator.evaluate();
        } catch (RuntimeException e) {
            // The limit is saved. The timer evaluates again within a minute.
            log.warn("Evaluation after adding limit {} failed, the timer will retry", saved.getId(), e);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(LimitResponse.from(saved));
    }

    @GetMapping("/limits")
    public List<LimitResponse> list() {
        return limits.findAll().stream().map(LimitResponse::from).toList();
    }

    @DeleteMapping("/limits/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!limits.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        limits.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
