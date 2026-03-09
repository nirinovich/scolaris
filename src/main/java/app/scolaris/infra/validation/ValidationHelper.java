package app.scolaris.infra.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Shared validation utility backed by Hibernate Validator.
 * Validates entities before database writes and throws
 * a descriptive {@link ValidationException} on failure.
 */
public final class ValidationHelper {

    private static final Validator VALIDATOR;

    static {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        VALIDATOR = factory.getValidator();
    }

    private ValidationHelper() {}

    /**
     * Validates the given entity using Jakarta Bean Validation annotations.
     *
     * @param entity the object to validate
     * @param <T>    entity type
     * @throws ValidationException if one or more constraints are violated
     */
    public static <T> void validate(T entity) {
        Set<ConstraintViolation<T>> violations = VALIDATOR.validate(entity);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining("\n"));
            throw new ValidationException(message);
        }
    }

    /**
     * Exception thrown when bean validation fails.
     */
    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }
}
