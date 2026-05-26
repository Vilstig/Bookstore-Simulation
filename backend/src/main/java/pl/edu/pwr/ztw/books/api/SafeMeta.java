package pl.edu.pwr.ztw.books.api;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = SafeMetaValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SafeMeta {
    String message() default "meta is too large";
    int maxKeys() default 32;
    int maxBytes() default 2048;
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
