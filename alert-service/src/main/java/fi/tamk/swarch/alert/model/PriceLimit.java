package fi.tamk.swarch.alert.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A price limit set by the user. The column is called price_limit because
 * LIMIT is a reserved word in MariaDB.
 */
@Entity
@Table(name = "price_limits")
public class PriceLimit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Direction direction;

    @Column(name = "price_limit", nullable = false)
    private double priceLimit;

    /** True while the current price is on the crossed side of this limit. */
    @Column(nullable = false)
    private boolean crossed;

    protected PriceLimit() {
    }

    public PriceLimit(Direction direction, double priceLimit) {
        this.direction = direction;
        this.priceLimit = priceLimit;
    }

    public Long getId() {
        return id;
    }

    public Direction getDirection() {
        return direction;
    }

    public double getPriceLimit() {
        return priceLimit;
    }

    /**
     * BELOW is crossed when the price is lower than the limit, ABOVE when it is higher.
     * A price equal to the limit does not cross it.
     */
    public boolean isCrossedBy(double price) {
        return direction == Direction.BELOW ? price < priceLimit : price > priceLimit;
    }

    public boolean isCrossed() {
        return crossed;
    }

    public void setCrossed(boolean crossed) {
        this.crossed = crossed;
    }
}
