package fi.tamk.swarch.alert.web;

import fi.tamk.swarch.alert.model.Direction;
import jakarta.validation.constraints.NotNull;

public record LimitRequest(@NotNull Direction direction, @NotNull Double limit) {
}
