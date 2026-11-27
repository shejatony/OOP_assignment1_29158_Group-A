package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.DuplicateRecordException;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.OverpaymentException;
import com.auca.exceptions.PrerequisiteMissingException;
import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.ValidationException;
import com.auca.penalty.Penalty;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxclearance.TaxClearance;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxpayment.TaxPayment;
import com.auca.taxrefund.TaxRefund;
import com.auca.taxtype.TaxType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.function.Function;

import static com.auca.main.Checks.all;
import static com.auca.main.Checks.choice;
import static com.auca.main.Checks.date;
import static com.auca.main.Checks.money;
import static com.auca.main.Checks.pastDate;
import static com.auca.main.Checks.pattern;
import static com.auca.main.Checks.rate;
import static com.auca.main.Checks.text;
import static com.auca.main.Checks.yesNo;
import static com.auca.main.ConsoleIO.money;
import static com.auca.main.ConsoleIO.parseDate;
import static com.auca.main.ConsoleIO.parseMoney;
import static com.auca.main.ConsoleIO.parseYesNo;

/** Menu options 4-8 and 12-15: tax types, obligations, declarations, assessments, payments, penalties, refunds, clearances. */
public final class TaxFlows {
    private static final String ID_HINT = "String, unique, 2-30 letters/digits/-";

    private TaxFlows() {
    }

    private static Function<String, String> newId() {
        return all(pattern("[A-Za-z0-9-]{2,30}", "Must be 2-30 letters, digits or hyphens (no spaces)."),
                v -> DataStore.idExists(v) ? "ID '" + v + "' is already used by another record." : null);
    }

    // ---------------------------------------------------------------- reference lookups (re-checked at save time)
    static RegisteredTaxpayer requireTaxpayer(String key) throws RecordNotFoundException {
        RegisteredTaxpayer t = DataStore.findTaxpayer(key);
        if (t == null) {
            throw new RecordNotFoundException("No taxpayer with TIN or party ID '" + key + "'.");
        }
        return t;
    }

    static RevenueOfficer requireOfficer(String key) throws RecordNotFoundException {
        RevenueOfficer o = DataStore.findOfficer(key);
        if (o == null) {
            throw new RecordNotFoundException("No revenue officer with staff number or ID '" + key + "'.");
        }
        return o;
    }

    private static TaxType requireTaxType(String key) throws RecordNotFoundException {
        TaxType t = DataStore.findTaxType(key);
        if (t == null) {
            throw new RecordNotFoundException("No tax type with code or ID '" + key + "'.");
        }
        return t;
    }

    private static TaxObligation requireObligation(String id) throws RecordNotFoundException {
        TaxObligation o = DataStore.findObligation(id);
        if (o == null) {
            throw new RecordNotFoundException("No obligation with ID '" + id + "'.");
        }
        return o;
    }

    private static TaxDeclaration requireDeclaration(String id) throws RecordNotFoundException {
        TaxDeclaration d = DataStore.findDeclaration(id);
        if (d == null) {
            throw new RecordNotFoundException("No declaration with ID '" + id + "'.");
        }
        return d;
    }

    static TaxAssessment requireAssessment(String id) throws RecordNotFoundException {
        TaxAssessment a = DataStore.findAssessment(id);
        if (a == null) {
            throw new RecordNotFoundException("No assessment with ID '" + id + "'.");
        }
        return a;
    }

    // ================================================================ 4. tax type
    public static void registerTaxType() {
        final Form f = new Form("REGISTER TAX TYPE");
        f.field("Tax type ID", ID_HINT, newId());
        f.field("Tax code", "String, 2-10 A-Z 0-9 _, unique",
                all(pattern("[A-Z0-9_]{2,10}", "Must be 2-10 UPPERCASE letters, digits or _ (e.g. VAT, PAYE)."),
                        v -> DataStore.taxCodeExists(v) ? "Tax code " + v + " already exists." : null));
        f.step(0, "IDENTIFICATION", 0, 2);
        f.field("Tax name", "String, 2-60", text(2, 60));
        f.field("Rate (%)", "BigDecimal, 0-100, 2 dp (fictional)", rate());
        f.field("Filing frequency", "MONTHLY / QUARTERLY / ANNUAL", choice("MONTHLY", "QUARTERLY", "ANNUAL"));
        f.field("Active", "boolean, YES / NO", yesNo());
        f.step(1, "TAX DETAILS", 2, 6);
        f.step(2, "VALIDATION / SAMPLE CALCULATION", 6, 6);
        f.calculation(() -> {
            TaxType t = buildTaxType(f);
            t.validate();
            BigDecimal sample = new BigDecimal("100000.00");
            return "  Sample: tax on " + money(sample) + " = 100000.00 x " + t.getRate().toPlainString()
                    + " / 100 = " + money(t.calculateTax(sample)) + " (HALF_UP, 2 dp). Illustrative rate only.";
        });
        f.run(() -> {
            TaxType t = buildTaxType(f);
            t.validate();
            DataStore.addTaxType(t);
            return "Tax type " + t.getDisplayName() + " registered.";
        });
    }

    private static TaxType buildTaxType(Form f) {
        return new TaxType(f.get(0), f.upper(1), f.get(2), parseMoney(f.get(3)), f.upper(4), parseYesNo(f.get(5)));
    }

    // ================================================================ 5. obligation
    public static void createObligation() {
        final Form f = new Form("CREATE TAX OBLIGATION");
        f.field("Obligation ID", ID_HINT, newId());
        int tp = f.field("Taxpayer (TIN or party ID)", "RegisteredTaxpayer, must be ACTIVE", v -> {
            RegisteredTaxpayer t = DataStore.findTaxpayer(v);
            if (t == null) {
                return "No taxpayer with TIN/ID '" + v + "'.";
            }
            return t.isActive() ? null : "Taxpayer " + t.getTin() + " is " + t.getTaxpayerStatus() + "; must be ACTIVE.";
        });
        f.prerequisite(tp, "a taxpayer", PartyFlows::registerAnyTaxpayer);
        int tt = f.field("Tax type (code or ID)", "TaxType, must be active", v -> {
            TaxType t = DataStore.findTaxType(v);
            if (t == null) {
                return "No tax type with code/ID '" + v + "'.";
            }
            return t.isActive() ? null : "Tax type " + t.getTaxCode() + " is INACTIVE.";
        });
        f.prerequisite(tt, "a tax type", TaxFlows::registerTaxType);
        f.step(0, "IDENTIFICATION / PREREQUISITES", 0, 3);
        f.field("Period start", "LocalDate, YYYY-MM-DD", date());
        f.field("Period end", "LocalDate, YYYY-MM-DD, >= start", date());
        f.field("Due date", "LocalDate, YYYY-MM-DD, >= period end", date());
        f.step(1, "TAX PERIOD", 3, 6);
        f.step(2, "PERIOD VALIDATION / OVERLAP CHECK", 6, 6);
        f.calculation(() -> {
            TaxObligation o = buildObligation(f);
            o.validate();
            TaxObligation clash = DataStore.findOverlap(o);
            if (clash != null) {
                throw new DuplicateRecordException("Period overlaps obligation " + clash.getId() + " ("
                        + clash.getPeriodStart() + " to " + clash.getPeriodEnd() + ") for the same taxpayer and tax type.");
            }
            long days = ChronoUnit.DAYS.between(o.getPeriodStart(), o.getPeriodEnd()) + 1;
            return "  Period length " + days + " day(s); filing is due " + o.getDueDate() + ". No overlap found.";
        });
        f.run(() -> {
            TaxObligation o = buildObligation(f);
            if (!o.getTaxpayer().isActive() || !o.getTaxType().isActive()) {
                throw new PrerequisiteMissingException("Taxpayer and tax type must both be active.");
            }
            o.getTaxpayer().validate(); // revalidate related records at save time
            o.getTaxType().validate();
            o.validate();
            DataStore.addObligation(o);
            return "Obligation " + o.getId() + " created: " + o.getDisplayName() + ".";
        });
    }

    private static TaxObligation buildObligation(Form f) throws RecordNotFoundException {
        return new TaxObligation(f.get(0), requireTaxpayer(f.get(1)), requireTaxType(f.get(2)),
                parseDate(f.get(3)), parseDate(f.get(4)), parseDate(f.get(5)));
    }

    // ================================================================ 6. declaration
    public static void fileDeclaration() {
        final Form f = new Form("FILE TAX DECLARATION");
        f.field("Declaration ID", ID_HINT, newId());
        int ob = f.field("Obligation ID", "TaxObligation, active, not yet declared", v -> {
            TaxObligation o = DataStore.findObligation(v);
            if (o == null) {
                return "No obligation with ID '" + v + "'.";
            }
            if (!o.isActive()) {
                return "Obligation " + o.getId() + " is not active (taxpayer or tax type inactive).";
            }
            TaxDeclaration d = DataStore.activeDeclaration(o);
            return d == null ? null : "Obligation already has active declaration " + d.getId() + " (" + d.getStatus()
                    + "). Only one active declaration per obligation.";
        });
        f.prerequisite(ob, "a tax obligation", TaxFlows::createObligation);
        f.step(0, "IDENTIFICATION / PREREQUISITE", 0, 2);
        f.field("Filing date", "LocalDate, YYYY-MM-DD, not future", pastDate());
        f.field("Taxable amount", "BigDecimal, >= 0, 2 dp", money(false, false));
        f.field("Declared tax", "BigDecimal, = taxable x rate / 100", money(false, false));
        f.step(1, "DECLARATION DETAILS", 2, 5);
        final int status = f.autoField("Status", "FILED / LATE (from due date)");
        f.step(2, "TAX CALCULATION / LATE CHECK", 5, 6);
        f.calculation(() -> {
            TaxDeclaration d = buildDeclaration(f, status);
            TaxObligation o = d.getObligation();
            StringBuilder sb = new StringBuilder();
            sb.append("  Expected tax = ").append(money(d.getTaxableAmount())).append(" x ")
                    .append(o.getTaxType().getRate().toPlainString()).append(" / 100 = ").append(money(d.getExpectedTax()));
            sb.append("\n  Declared tax = ").append(money(d.getDeclaredTax()));
            if (d.isLateFiling()) {
                long late = ChronoUnit.DAYS.between(o.getDueDate(), d.getFilingDate());
                sb.append("\n  Filing date ").append(d.getFilingDate()).append(" is ").append(late)
                        .append(" day(s) after due date ").append(o.getDueDate()).append(" -> status LATE (filing date kept).");
            } else {
                sb.append("\n  Filed on time (due ").append(o.getDueDate()).append(") -> status FILED.");
            }
            System.out.println(sb);
            d.validate();
            return null;
        });
        f.run(() -> {
            TaxDeclaration d = buildDeclaration(f, status);
            if (!d.getObligation().isActive()) {
                throw new PrerequisiteMissingException("Obligation " + d.getObligation().getId() + " is no longer active.");
            }
            d.getObligation().validate();
            d.validate();
            DataStore.addDeclaration(d);
            return "Declaration " + d.getId() + " saved with status " + d.getStatus() + ".";
        });
    }

    private static TaxDeclaration buildDeclaration(Form f, int statusField) throws RecordNotFoundException {
        TaxObligation o = requireObligation(f.get(1));
        LocalDate filing = parseDate(f.get(2));
        String status = filing.isAfter(o.getDueDate()) ? "LATE" : "FILED";
        f.set(statusField, status);
        return new TaxDeclaration(f.get(0), o, filing, parseMoney(f.get(3)), parseMoney(f.get(4)), status);
    }

    // ================================================================ 7. assessment
    public static void assessDeclaration() {
        final Form f = new Form("ASSESS DECLARATION");
        f.field("Assessment ID", ID_HINT, newId());
        int dc = f.field("Declaration ID", "TaxDeclaration, FILED or LATE", v -> {
            TaxDeclaration d = DataStore.findDeclaration(v);
            if (d == null) {
                return "No declaration with ID '" + v + "'.";
            }
            if ("REJECTED".equals(d.getStatus())) {
                return "Declaration " + d.getId() + " is REJECTED. A rejected declaration cannot be assessed.";
            }
            if (DataStore.activeAssessment(d) != null || "ASSESSED".equals(d.getStatus())) {
                return "Declaration " + d.getId() + " is already assessed.";
            }
            if (f.get(2) == null) {
                f.set(2, d.getDeclaredTax().toPlainString()); // suggest the declared tax as default
            }
            return null;
        });
        f.prerequisite(dc, "a tax declaration", TaxFlows::fileDeclaration);
        f.step(0, "IDENTIFICATION / PREREQUISITE", 0, 2);
        f.field("Assessed tax", "BigDecimal, >= 0 (Enter = declared)", money(false, false));
        f.field("Adjustment amount", "BigDecimal, may be negative, 2 dp", money(true, false));
        f.field("Assessment date", "LocalDate, YYYY-MM-DD, not future", pastDate());
        f.step(1, "ASSESSMENT DETAILS", 2, 5);
        final int status = f.autoField("Status", "DRAFT on creation");
        f.step(2, "TOTAL CALCULATION", 5, 6);
        f.calculation(() -> {
            TaxAssessment a = buildAssessment(f, status);
            a.validate();
            return "  Total = assessed " + money(a.getAssessedTax()) + " + adjustment " + money(a.getAdjustmentAmount())
                    + " = " + money(a.getTotal()) + "  (declared was " + money(a.getDeclaration().getDeclaredTax()) + ")";
        });
        f.run(() -> {
            TaxAssessment a = buildAssessment(f, status);
            TaxDeclaration d = a.getDeclaration();
            if (!"FILED".equals(d.getStatus()) && !"LATE".equals(d.getStatus())) {
                throw new InvalidStatusTransitionException("Declaration " + d.getId() + " is " + d.getStatus() + " and cannot be assessed.");
            }
            d.validate();
            a.validate();
            DataStore.addAssessment(a);
            d.transitionTo("ASSESSED");
            return "Assessment " + a.getId() + " created as DRAFT (total " + money(a.getTotal()) + "). Use option 8 to confirm.";
        });
    }

    private static TaxAssessment buildAssessment(Form f, int statusField) throws RecordNotFoundException {
        f.set(statusField, "DRAFT");
        return new TaxAssessment(f.get(0), requireDeclaration(f.get(1)), parseMoney(f.get(2)),
                parseMoney(f.get(3)), parseDate(f.get(4)), "DRAFT");
    }

    // ================================================================ 8. confirm assessment
    public static void confirmAssessment() {
        ConsoleIO.header("CONFIRM ASSESSMENT");
        int drafts = 0;
        for (int i = 0; i < DataStore.assessmentCount; i++) {
            if ("DRAFT".equals(DataStore.assessments[i].getStatus())) {
                System.out.println("  " + DataStore.assessments[i].getSummary());
                drafts++;
            }
        }
        if (drafts == 0) {
            System.out.println("  No DRAFT assessments. Create one with option 7 first.");
            return;
        }
        String id = ConsoleIO.readLine("Assessment ID to decide (Enter = cancel): ");
        if (id.isEmpty()) {
            System.out.println("  Cancelled. Nothing changed.");
            return;
        }
        try {
            TaxAssessment a = requireAssessment(id);
            a.printDetails();
            int choice = ConsoleIO.readOption("[1] CONFIRM  [2] CANCEL THIS ASSESSMENT  [0] Back (no change) : ", 0, 2);
            if (choice == 0) {
                System.out.println("  Nothing changed.");
                return;
            }
            if (choice == 1) {
                a.getDeclaration().validate(); // revalidate related records
                a.validate();
                a.transitionTo("CONFIRMED");
                System.out.println("  [SAVED] Assessment " + a.getId() + " CONFIRMED. Payable balance: " + money(DataStore.balance(a)));
            } else {
                a.transitionTo("CANCELLED");
                a.getDeclaration().reopen();
                System.out.println("  [SAVED] Assessment " + a.getId() + " CANCELLED; declaration " + a.getDeclaration().getId()
                        + " is back to " + a.getDeclaration().getStatus() + ".");
            }
        } catch (Exception e) {
            System.out.println("  [NOT SAVED] " + ConsoleIO.describe(e));
        }
    }

    // ================================================================ 12. payment
    public static void recordPayment() {
        final Form f = new Form("RECORD TAX PAYMENT");
        f.field("Payment ID", ID_HINT, newId());
        int as = f.field("Assessment ID", "TaxAssessment, CONFIRMED, balance > 0", v -> {
            TaxAssessment a = DataStore.findAssessment(v);
            if (a == null) {
                return "No assessment with ID '" + v + "'.";
            }
            if (!"CONFIRMED".equals(a.getStatus())) {
                return "Payments require a CONFIRMED assessment (" + a.getId() + " is " + a.getStatus() + ").";
            }
            BigDecimal balance = DataStore.balance(a);
            if (balance.signum() <= 0) {
                return "Assessment " + a.getId() + " has no outstanding balance.";
            }
            System.out.println("    Outstanding balance on " + a.getId() + ": " + money(balance));
            return null;
        });
        f.prerequisite(as, "an assessment confirmation (option 8)", TaxFlows::confirmAssessment);
        f.field("Payment reference", "String, 4-30 A-Z 0-9 -, globally unique",
                all(pattern("[A-Za-z0-9-]{4,30}", "Must be 4-30 letters, digits or hyphens."),
                        v -> DataStore.paymentReferenceExists(v) ? "Payment reference " + v.toUpperCase() + " was already used." : null));
        f.step(0, "IDENTIFICATION / PREREQUISITE", 0, 3);
        f.field("Amount", "BigDecimal, > 0, <= outstanding balance", money(false, true));
        f.field("Payment date", "LocalDate, YYYY-MM-DD, not future", pastDate());
        f.field("Payment method", "CASH/BANK_TRANSFER/MOBILE_MONEY/CARD", choice("CASH", "BANK_TRANSFER", "MOBILE_MONEY", "CARD"));
        f.step(1, "PAYMENT DETAILS", 3, 6);
        f.step(2, "BALANCE CALCULATION", 6, 6);
        f.calculation(() -> {
            TaxPayment p = buildPayment(f);
            p.validate();
            BigDecimal balance = checkPaymentAllowed(p);
            return "  Balance before " + money(balance) + " - payment " + money(p.getAmount())
                    + " = balance after " + money(balance.subtract(p.getAmount()));
        });
        f.run(() -> {
            TaxPayment p = buildPayment(f);
            p.validate();
            checkPaymentAllowed(p);
            DataStore.addPayment(p);
            return "Payment " + p.getPaymentReference() + " of " + money(p.getAmount()) + " recorded. New balance: "
                    + money(DataStore.balance(p.getAssessment())) + ".";
        });
    }

    private static TaxPayment buildPayment(Form f) throws RecordNotFoundException {
        return new TaxPayment(f.get(0), requireAssessment(f.get(1)), f.upper(2), parseMoney(f.get(3)),
                parseDate(f.get(4)), f.upper(5));
    }

    /** Payment rules: CONFIRMED assessment, unique reference, amount <= outstanding balance. Returns balance. */
    private static BigDecimal checkPaymentAllowed(TaxPayment p)
            throws PrerequisiteMissingException, DuplicateRecordException, OverpaymentException {
        TaxAssessment a = p.getAssessment();
        if (!"CONFIRMED".equals(a.getStatus())) {
            throw new PrerequisiteMissingException("Assessment " + a.getId() + " is " + a.getStatus() + "; payments need CONFIRMED.");
        }
        if (DataStore.paymentReferenceExists(p.getPaymentReference())) {
            throw new DuplicateRecordException("Payment reference " + p.getPaymentReference() + " was already used.");
        }
        BigDecimal balance = DataStore.balance(a);
        if (p.getAmount().compareTo(balance) > 0) {
            throw new OverpaymentException("Payment " + money(p.getAmount()) + " exceeds the outstanding balance "
                    + money(balance) + ". Partial payments are allowed, overpayments are not.");
        }
        return balance;
    }

    // ================================================================ 13. penalty
    public static void recordPenalty() {
        final Form f = new Form("CALCULATE / RECORD PENALTY");
        f.field("Penalty ID", ID_HINT, newId());
        int ob = f.field("Obligation ID", "TaxObligation", v -> DataStore.findObligation(v) == null
                ? "No obligation with ID '" + v + "'." : null);
        f.prerequisite(ob, "a tax obligation", TaxFlows::createObligation);
        f.field("Penalty type", "LATE_FILING / LATE_PAYMENT", choice("LATE_FILING", "LATE_PAYMENT"));
        f.step(0, "IDENTIFICATION / PREREQUISITE", 0, 3);
        final int base = f.autoField("Base amount", "BigDecimal, from declaration/balance");
        f.field("Penalty rate (%)", "BigDecimal 0-100 (illustrative 5)", rate());
        final int amount = f.autoField("Penalty amount", "base x rate / 100, HALF_UP");
        f.set(4, "5.00");
        f.step(1, "PENALTY DETAILS", 3, 6);
        f.step(2, "PENALTY CALCULATION", 6, 6);
        f.calculation(() -> {
            Penalty p = buildPenalty(f, base, amount);
            return "  Penalty = " + money(p.getBaseAmount()) + " x " + p.getPenaltyRate().toPlainString() + " / 100 = "
                    + money(p.getPenaltyAmount()) + "  (illustrative rate, not a legal rate)";
        });
        f.run(() -> {
            Penalty p = buildPenalty(f, base, amount);
            DataStore.addPenalty(p);
            return p.getPenaltyType() + " penalty " + money(p.getPenaltyAmount()) + " recorded on obligation "
                    + p.getObligation().getId() + ".";
        });
    }

    /** Works out the base amount, checks eligibility and uniqueness, then calculates the penalty. */
    private static Penalty buildPenalty(Form f, int baseField, int amountField) throws Exception {
        TaxObligation o = requireObligation(f.get(1));
        String type = f.upper(2);
        BigDecimal rate = parseMoney(f.get(4));
        if (DataStore.findPenalty(o, type) != null) {
            throw new DuplicateRecordException("A " + type + " penalty already exists for obligation " + o.getId() + ".");
        }
        BigDecimal baseAmount;
        if ("LATE_FILING".equals(type)) {
            TaxDeclaration d = DataStore.activeDeclaration(o);
            if (d == null) {
                throw new PrerequisiteMissingException("No declaration has been filed for obligation " + o.getId() + " yet.");
            }
            if (!d.isLateFiling()) {
                throw new ValidationException("Declaration " + d.getId() + " was filed on time; no late-filing penalty applies.");
            }
            baseAmount = d.getDeclaredTax();
        } else {
            TaxAssessment a = DataStore.confirmedAssessment(o);
            if (a == null) {
                throw new PrerequisiteMissingException("Obligation " + o.getId() + " has no CONFIRMED assessment yet.");
            }
            if (!DataStore.isOverdue(o)) {
                throw new ValidationException("Obligation is not overdue yet (due " + o.getDueDate() + ").");
            }
            baseAmount = a.getTotal().subtract(DataStore.paymentsFor(a));
            if (baseAmount.signum() <= 0) {
                throw new ValidationException("Nothing is unpaid on assessment " + a.getId() + "; no late-payment penalty.");
            }
        }
        BigDecimal penaltyAmount = Penalty.calculate(baseAmount, rate);
        f.set(baseField, baseAmount.toPlainString());
        f.set(amountField, penaltyAmount.toPlainString());
        Penalty p = new Penalty(f.get(0), o, type, baseAmount, rate, penaltyAmount);
        p.validate();
        return p;
    }

    // ================================================================ 14. refunds
    public static void refundMenu() {
        ConsoleIO.header("REFUNDS");
        int choice = ConsoleIO.readOption("[1] Request refund  [2] Approve / reject refund  [0] Back : ", 0, 2);
        if (choice == 1) {
            requestRefund();
        } else if (choice == 2) {
            decideRefund();
        }
    }

    private static void requestRefund() {
        final Form f = new Form("REQUEST TAX REFUND");
        f.field("Refund ID", ID_HINT, newId());
        int tp = f.field("Taxpayer (TIN or party ID)", "RegisteredTaxpayer", v -> DataStore.findTaxpayer(v) == null
                ? "No taxpayer with TIN/ID '" + v + "'." : null);
        f.prerequisite(tp, "a taxpayer", PartyFlows::registerAnyTaxpayer);
        f.field("Assessment ID", "TaxAssessment of this taxpayer, overpaid", v -> {
            TaxAssessment a = DataStore.findAssessment(v);
            if (a == null) {
                return "No assessment with ID '" + v + "'.";
            }
            if (a.getTaxpayer() != DataStore.findTaxpayer(f.get(1))) {
                return "Assessment " + a.getId() + " belongs to another taxpayer (TIN " + a.getTaxpayer().getTin() + ").";
            }
            if (DataStore.hasPendingRefund(a)) {
                return "Assessment " + a.getId() + " already has a PENDING refund request.";
            }
            BigDecimal over = DataStore.overpayment(a);
            if (over.signum() <= 0) {
                return "No verified overpayment on " + a.getId() + " (balance " + money(DataStore.balance(a))
                        + "). A refund cannot be requested.";
            }
            System.out.println("    Verified overpayment on " + a.getId() + ": " + money(over));
            return null;
        });
        f.step(0, "IDENTIFICATION / PREREQUISITES", 0, 3);
        f.field("Requested amount", "BigDecimal, > 0, <= overpayment", money(false, true));
        f.field("Request date", "LocalDate, YYYY-MM-DD, not future", pastDate());
        f.step(1, "REFUND DETAILS", 3, 5);
        final int status = f.autoField("Status", "PENDING on creation");
        f.step(2, "OVERPAYMENT VERIFICATION", 5, 6);
        f.calculation(() -> {
            TaxRefund r = buildRefund(f, status);
            BigDecimal over = checkRefundAllowed(r);
            return "  Verified overpayment " + money(over) + "; requested " + money(r.getRequestedAmount()) + ".";
        });
        f.run(() -> {
            TaxRefund r = buildRefund(f, status);
            checkRefundAllowed(r);
            DataStore.addRefund(r);
            return "Refund " + r.getId() + " of " + money(r.getRequestedAmount()) + " is PENDING approval.";
        });
    }

    private static TaxRefund buildRefund(Form f, int statusField) throws RecordNotFoundException {
        f.set(statusField, "PENDING");
        return new TaxRefund(f.get(0), requireTaxpayer(f.get(1)), requireAssessment(f.get(2)),
                parseMoney(f.get(3)), parseDate(f.get(4)), "PENDING");
    }

    private static BigDecimal checkRefundAllowed(TaxRefund r) throws ValidationException, OverpaymentException, PrerequisiteMissingException {
        r.validate();
        BigDecimal over = DataStore.overpayment(r.getAssessment());
        if (over.signum() <= 0) {
            throw new PrerequisiteMissingException("No verified overpayment on assessment " + r.getAssessment().getId() + ".");
        }
        if (r.getRequestedAmount().compareTo(over) > 0) {
            throw new OverpaymentException("Requested refund " + money(r.getRequestedAmount())
                    + " exceeds the verified overpayment " + money(over) + ".");
        }
        return over;
    }

    private static void decideRefund() {
        ConsoleIO.header("APPROVE / REJECT REFUND");
        int pending = 0;
        for (int i = 0; i < DataStore.refundCount; i++) {
            if ("PENDING".equals(DataStore.refunds[i].getStatus())) {
                System.out.println("  " + DataStore.refunds[i].getSummary());
                pending++;
            }
        }
        if (pending == 0) {
            System.out.println("  No PENDING refunds.");
            return;
        }
        String id = ConsoleIO.readLine("Refund ID (Enter = cancel): ");
        if (id.isEmpty()) {
            System.out.println("  Cancelled. Nothing changed.");
            return;
        }
        try {
            TaxRefund r = DataStore.findRefund(id);
            if (r == null) {
                throw new RecordNotFoundException("No refund with ID '" + id + "'.");
            }
            r.printDetails();
            String staff = ConsoleIO.readLine("Officer staff number (Enter = cancel): ");
            if (staff.isEmpty()) {
                System.out.println("  Cancelled. Nothing changed.");
                return;
            }
            RevenueOfficer officer = requireOfficer(staff);
            System.out.println("  Officer: " + officer.getSummary());
            System.out.println("  Verified overpayment now: " + money(DataStore.overpayment(r.getAssessment())));
            int choice = ConsoleIO.readOption("[1] APPROVE  [2] REJECT  [0] Cancel (no change) : ", 0, 2);
            if (choice == 0) {
                System.out.println("  Cancelled. Nothing changed.");
            } else if (choice == 1) {
                r.approve(officer, DataStore.overpayment(r.getAssessment()));
                System.out.println("  [SAVED] Refund " + r.getId() + " APPROVED by " + officer.getDisplayName() + ".");
            } else {
                r.reject(officer);
                System.out.println("  [SAVED] Refund " + r.getId() + " REJECTED by " + officer.getDisplayName() + ".");
            }
        } catch (Exception e) {
            System.out.println("  [NOT SAVED] " + ConsoleIO.describe(e));
        }
    }

    // ================================================================ 15. clearance
    public static void clearanceMenu() {
        ConsoleIO.header("TAX CLEARANCE");
        int choice = ConsoleIO.readOption("[1] Request clearance  [2] Issue decision (approve/reject)  [0] Back : ", 0, 2);
        if (choice == 1) {
            requestClearance();
        } else if (choice == 2) {
            issueClearance();
        }
    }

    private static void requestClearance() {
        final Form f = new Form("REQUEST TAX CLEARANCE");
        f.field("Clearance ID", ID_HINT, newId());
        int tp = f.field("Taxpayer (TIN or party ID)", "RegisteredTaxpayer", v -> DataStore.findTaxpayer(v) == null
                ? "No taxpayer with TIN/ID '" + v + "'." : null);
        f.prerequisite(tp, "a taxpayer", PartyFlows::registerAnyTaxpayer);
        f.step(0, "IDENTIFICATION / PREREQUISITE", 0, 2);
        f.field("Request date", "LocalDate, YYYY-MM-DD, not future", pastDate());
        f.field("Expiry date", "LocalDate, YYYY-MM-DD, after request", date());
        f.step(1, "VALIDITY PERIOD", 2, 4);
        final int status = f.autoField("Status", "PENDING until an officer decides");
        final int officer = f.autoField("Approved by", "RevenueOfficer, set at decision");
        f.step(2, "ELIGIBILITY PRE-CHECK", 4, 6);
        f.calculation(() -> {
            TaxClearance c = buildClearance(f, status, officer);
            c.validate();
            String blocker = DataStore.clearanceBlocker(c.getTaxpayer());
            return blocker == null ? "  Pre-check: taxpayer currently ELIGIBLE for clearance."
                    : "  Pre-check: NOT eligible yet - " + blocker + " (request can still be saved; an officer will decide).";
        });
        f.run(() -> {
            TaxClearance c = buildClearance(f, status, officer);
            c.getTaxpayer().validate();
            c.validate();
            DataStore.addClearance(c);
            return "Clearance request " + c.getId() + " saved as PENDING. Use 15 -> 2 to issue a decision.";
        });
    }

    private static TaxClearance buildClearance(Form f, int statusField, int officerField) throws RecordNotFoundException {
        f.set(statusField, "PENDING");
        f.set(officerField, "(none yet)");
        return new TaxClearance(f.get(0), requireTaxpayer(f.get(1)), parseDate(f.get(2)), parseDate(f.get(3)), "PENDING", null);
    }

    private static void issueClearance() {
        ConsoleIO.header("ISSUE TAX CLEARANCE DECISION");
        int pending = 0;
        for (int i = 0; i < DataStore.clearanceCount; i++) {
            if ("PENDING".equals(DataStore.clearances[i].getStatus())) {
                System.out.println("  " + DataStore.clearances[i].getSummary());
                pending++;
            }
        }
        if (pending == 0) {
            System.out.println("  No PENDING clearance requests. Use 15 -> 1 first.");
            return;
        }
        String id = ConsoleIO.readLine("Clearance ID (Enter = cancel): ");
        if (id.isEmpty()) {
            System.out.println("  Cancelled. Nothing changed.");
            return;
        }
        try {
            TaxClearance c = DataStore.findClearance(id);
            if (c == null) {
                throw new RecordNotFoundException("No clearance with ID '" + id + "'.");
            }
            String blocker = DataStore.clearanceBlocker(c.getTaxpayer());
            System.out.println("  Taxpayer: " + c.getTaxpayer().getDisplayName());
            System.out.println("  Eligibility: " + (blocker == null ? "ELIGIBLE (active, nothing overdue/unpaid, nothing unresolved)"
                    : "NOT ELIGIBLE - " + blocker));
            String staff = ConsoleIO.readLine("Deciding officer staff number (Enter = cancel): ");
            if (staff.isEmpty()) {
                System.out.println("  Cancelled. Nothing changed.");
                return;
            }
            RevenueOfficer officer = requireOfficer(staff);
            int choice = ConsoleIO.readOption("[1] APPROVE  [2] REJECT  [0] Cancel (no change) : ", 0, 2);
            if (choice == 0) {
                System.out.println("  Cancelled. Nothing changed.");
                return;
            }
            c.decide(choice == 1, officer, DataStore.clearanceBlocker(c.getTaxpayer()));
            System.out.println("  [SAVED] Clearance " + c.getId() + " " + c.getStatus() + " by " + officer.getDisplayName()
                    + (choice == 1 ? ", valid until " + c.getExpiryDate() + "." : "."));
        } catch (Exception e) {
            System.out.println("  [NOT SAVED] " + ConsoleIO.describe(e));
        }
    }
}
