package org.example.app.quartz;

import jakarta.enterprise.util.AnnotationLiteral;
import jakarta.inject.Qualifier;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.Serial;
import java.lang.annotation.*;

@Qualifier
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER})
public @interface TaskNamed {
    String value();

    final class Literal extends AnnotationLiteral<TaskNamed> implements TaskNamed {
        @Serial
        private static final long serialVersionUID = 1L;
        private final String value;

        public Literal(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }

        @Contract("_ -> new")
        public static @NotNull Literal of(String value) {
            return new Literal(value);
        }
    }
}
