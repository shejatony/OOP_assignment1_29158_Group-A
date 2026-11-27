package com.auca.main;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Scanner;

/**
 * Console helper. Holds the ONE shared Scanner of the whole application.
 * Only nextLine() is used; numbers and dates are parsed explicitly.
 */
public final class ConsoleIO {
    public static final Scanner SCANNER = new Scanner(System.in);

    /** Strict YYYY-MM-DD: rejects 2025-02-30, 2025-13-01, 25-1-1 ... */
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private ConsoleIO() {
    }

    public static String readLine(String prompt) {
        System.out.print(prompt);
        if (!SCANNER.hasNextLine()) {
            System.out.println();
            System.out.println("Input stream closed. Exiting TAMS.");
            System.exit(0);
        }
        return SCANNER.nextLine().trim();
    }

    /** Reads a menu number in [min, max]. Never crashes on bad input. */
    public static int readOption(String prompt, int min, int max) {
        while (true) {
            String in = readLine(prompt);
            try {
                int value = Integer.parseInt(in);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("  ! Option must be between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  ! '" + in + "' is not a valid number.");
            }
        }
    }

    public static LocalDate parseDate(String value) {
        return LocalDate.parse(value.trim(), DATE_FORMAT);
    }

    public static BigDecimal parseMoney(String value) {
        return new BigDecimal(value.trim()).setScale(2, RoundingMode.UNNECESSARY);
    }

    public static boolean parseYesNo(String value) {
        return "YES".equalsIgnoreCase(value.trim()) || "Y".equalsIgnoreCase(value.trim());
    }

    public static String money(BigDecimal value) {
        return value == null ? "-" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    public static void header(String title) {
        int pad = Math.max(2, (64 - title.length() - 2) / 2);
        System.out.println();
        System.out.println("+" + repeat('-', pad) + " " + title + " " + repeat('-', pad) + "+");
    }

    /** User-friendly message for any exception: never shows a stack trace. */
    public static String describe(Throwable e) {
        if (e instanceof NumberFormatException) {
            return "Invalid number format.";
        }
        if (e instanceof DateTimeParseException) {
            return "Invalid date. Use YYYY-MM-DD with a real calendar date.";
        }
        if (e instanceof ArithmeticException) {
            return "Invalid amount (too many decimal places?).";
        }
        if (e instanceof NullPointerException) {
            return "A required value or record reference is missing.";
        }
        return e.getClass().getSimpleName() + ": " + e.getMessage();
    }
}
