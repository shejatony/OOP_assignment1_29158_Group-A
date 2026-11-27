package com.auca.main;

import com.auca.interfaces.Validatable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Function;

/**
 * Field-level checks used by the forms. Each check returns null when the value is valid,
 * or an error message so the form re-prompts ONLY that field.
 */
public final class Checks {
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private Checks() {
    }

    @SafeVarargs
    public static Function<String, String> all(Function<String, String>... checks) {
        return value -> {
            for (Function<String, String> check : checks) {
                String error = check.apply(value);
                if (error != null) {
                    return error;
                }
            }
            return null;
        };
    }

    public static Function<String, String> text(int min, int max) {
        return v -> v.length() < min || v.length() > max
                ? "Must be " + min + "-" + max + " characters (you typed " + v.length() + ")." : null;
    }

    public static Function<String, String> pattern(String regex, String message) {
        return v -> v.matches(regex) ? null : message;
    }

    public static Function<String, String> email() {
        return v -> v.length() <= 120 && v.matches(Validatable.EMAIL_PATTERN)
                ? null : "Enter a valid email of at most 120 characters, e.g. name@example.com.";
    }

    public static Function<String, String> phone() {
        return v -> v.matches(Validatable.PHONE_PATTERN) ? null : "Phone must be 10-15 digits, optional leading +.";
    }

    public static Function<String, String> date() {
        return v -> {
            try {
                ConsoleIO.parseDate(v);
                return null;
            } catch (DateTimeParseException e) {
                return "Invalid date '" + v + "'. Use YYYY-MM-DD with a real calendar date.";
            }
        };
    }

    public static Function<String, String> pastDate() {
        return v -> {
            try {
                LocalDate d = ConsoleIO.parseDate(v);
                return d.isAfter(LocalDate.now()) ? "Date cannot be in the future (today is " + LocalDate.now() + ")." : null;
            } catch (DateTimeParseException e) {
                return "Invalid date '" + v + "'. Use YYYY-MM-DD with a real calendar date.";
            }
        };
    }

    /** BigDecimal with max 2 decimals and max 999999999999.99. */
    public static Function<String, String> money(boolean allowNegative, boolean mustBePositive) {
        return v -> {
            if (!v.matches("-?\\d+(\\.\\d+)?")) {
                return "Enter a number like 1500 or 1500.50 (no commas, letters or spaces).";
            }
            try {
                BigDecimal amount = new BigDecimal(v);
                if (amount.scale() > 2) {
                    return "At most 2 decimal places.";
                }
                if (amount.abs().compareTo(Validatable.MAX_AMOUNT) > 0) {
                    return "Amount too large (max 999999999999.99).";
                }
                if (!allowNegative && amount.signum() < 0) {
                    return "Amount cannot be negative.";
                }
                if (mustBePositive && amount.signum() <= 0) {
                    return "Amount must be greater than zero.";
                }
                return null;
            } catch (NumberFormatException e) {
                return "Invalid number.";
            }
        };
    }

    public static Function<String, String> rate() {
        return all(money(false, false), v -> new BigDecimal(v).compareTo(HUNDRED) > 0 ? "Rate must be 0-100." : null);
    }

    public static Function<String, String> choice(String... options) {
        return v -> {
            for (String option : options) {
                if (option.equalsIgnoreCase(v)) {
                    return null;
                }
            }
            return "Choose one of: " + String.join(", ", options) + ".";
        };
    }

    public static Function<String, String> yesNo() {
        return choice("YES", "NO");
    }
}
