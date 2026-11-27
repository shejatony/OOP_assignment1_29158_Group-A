package com.auca.main;

import java.util.concurrent.Callable;
import java.util.function.Function;

/**
 * Reusable four-step smart form:
 *   STEP 1 identification / prerequisite, STEP 2 entity details,
 *   STEP 3 validation / calculations, STEP 4 review / save.
 * Typing BACK returns to the previous step, CANCEL discards everything.
 * Pressing Enter on a field keeps its current value. Only the invalid field is re-prompted.
 * Nothing is saved until the user chooses SAVE and the saver succeeds.
 */
public class Form {
    private static final int MAX_FIELDS = 24;
    private static final int NEXT = 1;
    private static final int BACK = 2;
    private static final int CANCEL = 3;

    private final String title;
    private final String[] labels = new String[MAX_FIELDS];
    private final String[] hints = new String[MAX_FIELDS];
    private final String[] values = new String[MAX_FIELDS];
    private final boolean[] auto = new boolean[MAX_FIELDS];
    @SuppressWarnings("unchecked")
    private final Function<String, String>[] checks = new Function[MAX_FIELDS];
    private final String[] prerequisiteNames = new String[MAX_FIELDS];
    private final Runnable[] prerequisiteActions = new Runnable[MAX_FIELDS];
    private final String[] stepNames = {"", "", ""};
    private final int[] stepFrom = new int[3];
    private final int[] stepTo = new int[3];
    private int count;
    private Callable<String> calculation;

    public Form(String title) {
        this.title = title;
    }

    /** Adds an input field and returns its index. */
    public int field(String label, String hint, Function<String, String> check) {
        labels[count] = label;
        hints[count] = hint;
        checks[count] = check;
        return count++;
    }

    /** Adds a field that is calculated by the system (shown in review, not typed). */
    public int autoField(String label, String hint) {
        int index = field(label, hint, null);
        auto[index] = true;
        values[index] = "(set in step 3)";
        return index;
    }

    /** When this field's value is not found, offer "Register prerequisite now". */
    public void prerequisite(int index, String name, Runnable registerAction) {
        prerequisiteNames[index] = name;
        prerequisiteActions[index] = registerAction;
    }

    public void step(int step, String name, int from, int toExclusive) {
        stepNames[step] = name;
        stepFrom[step] = from;
        stepTo[step] = toExclusive;
    }

    /** Step 3 hook: may set auto fields; returns text to show; throws to show a validation problem. */
    public void calculation(Callable<String> calculation) {
        this.calculation = calculation;
    }

    public String get(int index) {
        return values[index];
    }

    public String upper(int index) {
        return values[index] == null ? null : values[index].toUpperCase();
    }

    public void set(int index, String value) {
        values[index] = value;
    }

    /** Runs the form. Returns true only when the record was saved. */
    public boolean run(Callable<String> saver) {
        int step = 0;
        while (true) {
            if (step <= 2) {
                int result = fillStep(step);
                if (result == CANCEL) {
                    cancelled();
                    return false;
                }
                if (result == BACK) {
                    if (step == 0) {
                        System.out.println("  Already at step 1 (type CANCEL to leave the form).");
                    } else {
                        step--;
                    }
                    continue;
                }
                if (step == 2) {
                    runCalculation();
                }
                step++;
            } else {
                printReview();
                String choice = ConsoleIO.readLine("[1] SAVE  [2] EDIT FIELD  [3] BACK  [0] CANCEL : ").toUpperCase();
                if (choice.equals("1") || choice.equals("SAVE")) {
                    if (trySave(saver)) {
                        return true;
                    }
                } else if (choice.equals("2") || choice.equals("EDIT")) {
                    editField();
                } else if (choice.equals("3") || choice.equals("BACK")) {
                    step = 2;
                } else if (choice.equals("0") || choice.equals("CANCEL")) {
                    cancelled();
                    return false;
                } else {
                    System.out.println("  ! Unknown option '" + choice + "'. Choose 1, 2, 3 or 0.");
                }
            }
        }
    }

    private void cancelled() {
        System.out.println("  [CANCELLED] " + title + " - nothing was saved, no balance or status changed.");
    }

    private void printTop(String subtitle) {
        ConsoleIO.header(title);
        System.out.println("| " + subtitle);
        System.out.println("| (BACK = previous step, CANCEL = discard, Enter = keep current value)");
    }

    private int fillStep(int step) {
        printTop("STEP " + (step + 1) + " OF 4 - " + stepNames[step]);
        for (int i = stepFrom[step]; i < stepTo[step]; i++) {
            if (auto[i]) {
                System.out.printf("| %02d %-26s [%s] : %s (automatic)%n", i + 1, labels[i], hints[i], values[i]);
                continue;
            }
            int result = promptField(i);
            if (result != NEXT) {
                return result;
            }
        }
        while (true) {
            String nav = ConsoleIO.readLine("| NEXT / BACK / CANCEL  [Enter = NEXT] : ").toUpperCase();
            if (nav.isEmpty() || nav.equals("NEXT") || nav.equals("N")) {
                return NEXT;
            }
            if (nav.equals("BACK") || nav.equals("B")) {
                return BACK;
            }
            if (nav.equals("CANCEL") || nav.equals("C")) {
                return CANCEL;
            }
            System.out.println("  ! Type NEXT, BACK or CANCEL.");
        }
    }

    private int promptField(int i) {
        while (true) {
            String keep = values[i] == null ? "" : " {" + values[i] + "}";
            String input = ConsoleIO.readLine(String.format("| %02d %-26s [%s]%s : ", i + 1, labels[i], hints[i], keep));
            if (input.equalsIgnoreCase("BACK")) {
                return BACK;
            }
            if (input.equalsIgnoreCase("CANCEL")) {
                return CANCEL;
            }
            if (input.isEmpty() && values[i] != null) {
                input = values[i]; // keep the current value but check it again
            }
            String error;
            if (input.isEmpty()) {
                error = "This field is required (blank or only spaces is not allowed).";
            } else {
                try {
                    error = checks[i] == null ? null : checks[i].apply(input);
                } catch (RuntimeException e) {
                    error = ConsoleIO.describe(e);
                }
            }
            if (error == null) {
                values[i] = input;
                return NEXT;
            }
            System.out.println("  ! " + labels[i] + ": " + error);
            if (prerequisiteActions[i] != null) {
                String option = ConsoleIO.readLine("    [1] Register " + prerequisiteNames[i]
                        + " now  [2] Re-enter  [0] Cancel this form : ");
                if (option.equals("1")) {
                    System.out.println("  >> Opening the " + prerequisiteNames[i] + " form. Values already typed here are kept.");
                    prerequisiteActions[i].run();
                    printTop("RESUMING - " + stepNameOf(i) + " (enter the ID of the record you just created)");
                } else if (option.equals("0") || option.equalsIgnoreCase("CANCEL")) {
                    return CANCEL;
                } else if (option.equalsIgnoreCase("BACK")) {
                    return BACK;
                }
            }
        }
    }

    private String stepNameOf(int field) {
        for (int s = 0; s < 3; s++) {
            if (field >= stepFrom[s] && field < stepTo[s]) {
                return "STEP " + (s + 1) + " OF 4 - " + stepNames[s];
            }
        }
        return "";
    }

    private void runCalculation() {
        if (calculation == null) {
            return;
        }
        System.out.println("|---- STEP 3 VALIDATION / CALCULATIONS ----");
        try {
            String message = calculation.call();
            if (message != null) {
                System.out.println(message);
            }
            System.out.println("  [OK] All cross-field checks passed.");
        } catch (Exception e) {
            System.out.println("  [!] " + ConsoleIO.describe(e));
            System.out.println("      Use [2] EDIT FIELD in the review to correct it before saving.");
        }
    }

    private void printReview() {
        printTop("STEP 4 OF 4 - REVIEW ALL " + count + " FIELDS");
        for (int i = 0; i < count; i++) {
            System.out.printf("| %02d %-26s [%-40s] : %s%n", i + 1, labels[i], hints[i], values[i] == null ? "" : values[i]);
        }
        System.out.println("+" + ConsoleIO.repeat('-', 64) + "+");
    }

    private void editField() {
        String input = ConsoleIO.readLine("Field number to edit (1-" + count + ", Enter = back to review): ");
        if (input.isEmpty()) {
            return;
        }
        int number;
        try {
            number = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("  ! '" + input + "' is not a field number.");
            return;
        }
        if (number < 1 || number > count) {
            System.out.println("  ! Field number must be 1-" + count + ".");
            return;
        }
        if (auto[number - 1]) {
            System.out.println("  ! Field " + number + " is calculated automatically. Edit the fields it depends on.");
            return;
        }
        if (promptField(number - 1) != NEXT) {
            System.out.println("  Edit aborted - previous value kept.");
        }
        runCalculation();
    }

    private boolean trySave(Callable<String> saver) {
        for (int i = 0; i < count; i++) {
            if (!auto[i] && (values[i] == null || values[i].isEmpty())) {
                System.out.println("  ! Field " + (i + 1) + " (" + labels[i] + ") is empty.");
                return false;
            }
        }
        try {
            String message = saver.call();
            System.out.println("  [SAVED] " + message);
            return true;
        } catch (Exception e) {
            System.out.println("  [NOT SAVED] " + ConsoleIO.describe(e));
            System.out.println("  Nothing was changed. Use [2] EDIT FIELD to correct, then SAVE again.");
            return false;
        }
    }
}
