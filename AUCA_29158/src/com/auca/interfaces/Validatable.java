package com.auca.interfaces;

import com.auca.exceptions.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Every record can validate itself, print its details and give a one-line summary.
 * The static helper methods below are shared validation rules used by all domain classes.
 * Interface constants are public static final and are NOT counted as instance fields.
 */
public interface Validatable {
    BigDecimal MAX_AMOUNT = new BigDecimal("999999999999.99");
    String EMAIL_PATTERN = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    String PHONE_PATTERN = "^\\+?\\d{10,15}$";

    void validate() throws ValidationException;

    void printDetails();

    String getSummary();

    /** Shared helper to print one labelled value (used by every printDetails()). */
    static void printField(String label, Object value) {
        String text;
        if (value == null) {
            text = "-";
        } else if (value instanceof BigDecimal) {
            text = ((BigDecimal) value).toPlainString();
        } else if (value instanceof Boolean) {
            text = ((Boolean) value) ? "YES" : "NO";
        } else if (value instanceof Identifiable) {
            Identifiable ref = (Identifiable) value;
            text = ref.getId() + " (" + ref.getDisplayName() + ")";
        } else {
            text = value.toString();
        }
        System.out.printf("  %-28s: %s%n", label, text);
    }

    // ------------------------------------------------------------ shared rules
    static void requireNotNull(String label, Object value) throws ValidationException {
        if (value == null) {
            throw new ValidationException(label + " is required.");
        }
    }

    static void requireText(String label, String value, int min, int max) throws ValidationException {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(label + " is required.");
        }
        int length = value.trim().length();
        if (length < min || length > max) {
            throw new ValidationException(label + " must be " + min + "-" + max + " characters (got " + length + ").");
        }
    }

    static void requirePattern(String label, String value, String regex, String rule) throws ValidationException {
        if (value == null || !value.trim().matches(regex)) {
            throw new ValidationException(label + " " + rule);
        }
    }

    static void requireOneOf(String label, String value, String... allowed) throws ValidationException {
        if (value != null) {
            for (String option : allowed) {
                if (option.equals(value)) {
                    return;
                }
            }
        }
        throw new ValidationException(label + " must be one of " + String.join(", ", allowed) + " (got " + value + ").");
    }

    static void requireNotFuture(String label, LocalDate date) throws ValidationException {
        requireNotNull(label, date);
        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException(label + " (" + date + ") cannot be in the future.");
        }
    }

    /** earlier must be strictly before later. */
    static void requireBefore(String earlierLabel, LocalDate earlier, String laterLabel, LocalDate later)
            throws ValidationException {
        if (earlier != null && later != null && !earlier.isBefore(later)) {
            throw new ValidationException(earlierLabel + " (" + earlier + ") must be before " + laterLabel + " (" + later + ").");
        }
    }

    static void requireAmount(String label, BigDecimal value, boolean allowNegative) throws ValidationException {
        requireNotNull(label, value);
        if (value.stripTrailingZeros().scale() > 2) {
            throw new ValidationException(label + " can have at most 2 decimal places.");
        }
        if (!allowNegative && value.signum() < 0) {
            throw new ValidationException(label + " cannot be negative.");
        }
        if (value.abs().compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException(label + " cannot exceed " + MAX_AMOUNT.toPlainString() + ".");
        }
    }
}
