package org.example.app.common;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.Collections;
import java.util.List;

public record PageResult<T>(List<T> items, long total) {
    public PageResult(List<T> items, long total) {
        this.items = List.copyOf(items);
        this.total = total;
    }

    @Override
    @Contract(pure = true)
    public @NotNull @UnmodifiableView List<T> items() {
        return Collections.unmodifiableList(items);
    }
}
