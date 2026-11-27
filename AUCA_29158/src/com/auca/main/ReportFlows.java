package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.abstracts.TaxParty;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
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
import java.util.function.Function;

import static com.auca.main.ConsoleIO.money;

/** Menu options 9-11 and 16-21: views, search, update, statements, balances, reports, polymorphism. */
public final class ReportFlows {
    private ReportFlows() {
    }

    // ================================================================ 9. view all
    public static void viewAll() {
        ConsoleIO.header("ALL RECORDS");
        Identifiable[] all = DataStore.allRecords();
        if (all.length == 0) {
            System.out.println("  No records saved yet.");
            return;
        }
        for (Identifiable record : all) {
            System.out.println("  " + ((Validatable) record).getSummary());
        }
        System.out.println("  Total records: " + all.length);
    }

    private static RegisteredTaxpayer askOptionalTaxpayer() {
        while (true) {
            String key = ConsoleIO.readLine("Filter by taxpayer TIN / party ID (Enter = all): ");
            if (key.isEmpty()) {
                return null;
            }
            RegisteredTaxpayer t = DataStore.findTaxpayer(key);
            if (t != null) {
                return t;
            }
            System.out.println("  ! No taxpayer with TIN/ID '" + key + "'. Try again or press Enter for all.");
        }
    }

    // ================================================================ 10. declarations
    public static void declarationHistory() {
        ConsoleIO.header("DECLARATION HISTORY");
        RegisteredTaxpayer filter = askOptionalTaxpayer();
        int shown = 0;
        for (int i = 0; i < DataStore.declarationCount; i++) {
            TaxDeclaration d = DataStore.declarations[i];
            if (filter == null || d.getObligation().getTaxpayer() == filter) {
                System.out.println("  " + d.getSummary() + (d.isLateFiling() ? "  [late]" : ""));
                shown++;
            }
        }
        System.out.println("  " + shown + " declaration(s).");
    }

    // ================================================================ 11. assessments
    public static void assessmentHistory() {
        ConsoleIO.header("ASSESSMENT HISTORY");
        RegisteredTaxpayer filter = askOptionalTaxpayer();
        int shown = 0;
        for (int i = 0; i < DataStore.assessmentCount; i++) {
            TaxAssessment a = DataStore.assessments[i];
            if (filter == null || a.getTaxpayer() == filter) {
                System.out.println("  " + a.getSummary());
                System.out.println("      paid " + money(DataStore.paymentsFor(a)) + " | penalties "
                        + money(DataStore.penaltiesFor(a.getDeclaration().getObligation()))
                        + " | balance " + money(DataStore.balance(a)) + " | overpaid " + money(DataStore.overpayment(a)));
                shown++;
            }
        }
        System.out.println("  " + shown + " assessment(s).");
    }

    // ================================================================ 16. search
    public static void search() {
        ConsoleIO.header("SEARCH RECORD BY ID / TIN");
        String key = ConsoleIO.readLine("Enter any ID, TIN, national ID, staff no, tax code or payment ref (Enter = cancel): ");
        if (key.isEmpty()) {
            return;
        }
        int found = 0;
        for (Identifiable r : DataStore.allRecords()) {
            boolean match = DataStore.same(r.getId(), key);
            if (r instanceof RegisteredTaxpayer && DataStore.same(((RegisteredTaxpayer) r).getTin(), key)) {
                match = true;
            }
            if (r instanceof IndividualTaxpayer && DataStore.same(((IndividualTaxpayer) r).getNationalId(), key)) {
                match = true;
            }
            if (r instanceof CorporateTaxpayer && DataStore.same(((CorporateTaxpayer) r).getCompanyRegistrationNo(), key)) {
                match = true;
            }
            if (r instanceof RevenueOfficer && DataStore.same(((RevenueOfficer) r).getStaffNumber(), key)) {
                match = true;
            }
            if (r instanceof TaxType && DataStore.same(((TaxType) r).getTaxCode(), key)) {
                match = true;
            }
            if (r instanceof TaxPayment && DataStore.same(((TaxPayment) r).getPaymentReference(), key)) {
                match = true;
            }
            if (match) {
                ((Validatable) r).printDetails(); // polymorphic call
                found++;
            }
        }
        System.out.println(found == 0 ? "  RecordNotFound: nothing matches '" + key + "'." : "  " + found + " match(es).");
    }

    // ================================================================ 17. update
    public static void update() {
        ConsoleIO.header("UPDATE ELIGIBLE RECORD");
        System.out.println("  [1] Taxpayer email / phone / status");
        System.out.println("  [2] Revenue officer role / approval limit / active");
        System.out.println("  [3] Tax type name / active");
        System.out.println("  [4] Reject a declaration (FILED/LATE -> REJECTED)");
        System.out.println("  [5] Authorized adjustment on an assessment");
        System.out.println("  [0] Back");
        int choice = ConsoleIO.readOption("Select: ", 0, 5);
        try {
            switch (choice) {
                case 1:
                    updateTaxpayer();
                    break;
                case 2:
                    updateOfficer();
                    break;
                case 3:
                    updateTaxType();
                    break;
                case 4:
                    rejectDeclaration();
                    break;
                case 5:
                    adjustAssessment();
                    break;
                default:
                    break;
            }
        } catch (Exception e) {
            System.out.println("  [NOT SAVED] " + ConsoleIO.describe(e) + " Original values kept.");
        }
    }

    /** Asks one new value; Enter = keep, CANCEL = abort the whole update. Re-prompts until valid. */
    private static String ask(String label, String hint, String current, Function<String, String> check) {
        while (true) {
            String v = ConsoleIO.readLine("  " + label + " [" + hint + "] {" + current + "} (Enter = keep, CANCEL = abort): ");
            if (v.isEmpty()) {
                return current;
            }
            if (v.equalsIgnoreCase("CANCEL")) {
                return null;
            }
            String error = check.apply(v);
            if (error == null) {
                return v;
            }
            System.out.println("  ! " + error);
        }
    }

    private static void aborted() {
        System.out.println("  [CANCELLED] Update aborted. Nothing changed.");
    }

    private static void updateTaxpayer() throws Exception {
        String key = ConsoleIO.readLine("Taxpayer TIN / party ID: ");
        RegisteredTaxpayer t = TaxFlows.requireTaxpayer(key);
        t.printDetails();
        String email = ask("Email", "valid email, max 120", t.getEmail(), Checks.email());
        if (email == null) { aborted(); return; }
        String phone = ask("Phone", "10-15 digits, optional +", t.getPhoneNumber(), Checks.phone());
        if (phone == null) { aborted(); return; }
        String status = ask("Status", "ACTIVE/SUSPENDED/DEREGISTERED", t.getTaxpayerStatus(),
                Checks.choice("ACTIVE", "SUSPENDED", "DEREGISTERED"));
        if (status == null) { aborted(); return; }
        String oldEmail = t.getEmail();
        String oldPhone = t.getPhoneNumber();
        t.setEmail(email);
        t.setPhoneNumber(phone);
        try {
            t.validate();
            if (!status.equalsIgnoreCase(t.getTaxpayerStatus())) {
                t.changeStatus(status); // may throw InvalidStatusTransitionException
            }
        } catch (ValidationException e) {
            t.setEmail(oldEmail); // rollback: record unchanged
            t.setPhoneNumber(oldPhone);
            throw e;
        }
        System.out.println("  [SAVED] " + t.getSummary());
    }

    private static void updateOfficer() throws Exception {
        RevenueOfficer o = TaxFlows.requireOfficer(ConsoleIO.readLine("Officer staff number / party ID: "));
        o.printDetails();
        String role = ask("Role", "ASSESSOR/AUDITOR/SUPERVISOR/COMMISSIONER", o.getRole(),
                Checks.choice("ASSESSOR", "AUDITOR", "SUPERVISOR", "COMMISSIONER"));
        if (role == null) { aborted(); return; }
        String limit = ask("Approval limit", "BigDecimal >= 0", o.getApprovalLimit().toPlainString(), Checks.money(false, false));
        if (limit == null) { aborted(); return; }
        String active = ask("Active", "YES/NO", o.isActive() ? "YES" : "NO", Checks.yesNo());
        if (active == null) { aborted(); return; }
        String oldRole = o.getRole();
        BigDecimal oldLimit = o.getApprovalLimit();
        boolean oldActive = o.isActive();
        o.setRole(role);
        o.setApprovalLimit(ConsoleIO.parseMoney(limit));
        o.setActive(ConsoleIO.parseYesNo(active));
        try {
            o.validate();
        } catch (ValidationException e) {
            o.setRole(oldRole);
            o.setApprovalLimit(oldLimit);
            o.setActive(oldActive);
            throw e;
        }
        System.out.println("  [SAVED] " + o.getSummary());
    }

    private static void updateTaxType() throws Exception {
        String key = ConsoleIO.readLine("Tax code / tax type ID: ");
        TaxType t = DataStore.findTaxType(key);
        if (t == null) {
            throw new com.auca.exceptions.RecordNotFoundException("No tax type '" + key + "'.");
        }
        t.printDetails();
        String name = ask("Tax name", "2-60 characters", t.getTaxName(), Checks.text(2, 60));
        if (name == null) { aborted(); return; }
        String active = ask("Active", "YES/NO", t.isActive() ? "YES" : "NO", Checks.yesNo());
        if (active == null) { aborted(); return; }
        String oldName = t.getTaxName();
        boolean oldActive = t.isActive();
        t.setTaxName(name);
        t.setActive(ConsoleIO.parseYesNo(active));
        try {
            t.validate();
        } catch (ValidationException e) {
            t.setTaxName(oldName);
            t.setActive(oldActive);
            throw e;
        }
        System.out.println("  [SAVED] " + t.getSummary() + "  (rate is locked once created; existing declarations depend on it)");
    }

    private static void rejectDeclaration() throws Exception {
        String id = ConsoleIO.readLine("Declaration ID to reject: ");
        TaxDeclaration d = DataStore.findDeclaration(id);
        if (d == null) {
            throw new com.auca.exceptions.RecordNotFoundException("No declaration with ID '" + id + "'.");
        }
        d.printDetails();
        if (ConsoleIO.readOption("Reject this declaration? [1] Yes  [0] No : ", 0, 1) == 0) {
            aborted();
            return;
        }
        d.transitionTo("REJECTED"); // ASSESSED/REJECTED -> InvalidStatusTransitionException
        System.out.println("  [SAVED] " + d.getSummary() + "  (a new declaration may now be filed for the obligation)");
    }

    private static void adjustAssessment() throws Exception {
        TaxAssessment a = TaxFlows.requireAssessment(ConsoleIO.readLine("Assessment ID: "));
        if ("CANCELLED".equals(a.getStatus())) {
            throw new com.auca.exceptions.InvalidStatusTransitionException("A CANCELLED assessment cannot be adjusted.");
        }
        a.printDetails();
        System.out.println("  Paid so far: " + money(DataStore.paymentsFor(a)) + " | balance " + money(DataStore.balance(a)));
        String adj = ask("Adjustment amount", "BigDecimal, may be negative; total >= 0",
                a.getAdjustmentAmount().toPlainString(), Checks.money(true, false));
        if (adj == null) { aborted(); return; }
        BigDecimal old = a.getAdjustmentAmount();
        a.setAdjustmentAmount(ConsoleIO.parseMoney(adj));
        try {
            a.validate(); // total cannot be negative -> InvalidTaxCalculationException
        } catch (ValidationException e) {
            a.setAdjustmentAmount(old);
            throw e;
        }
        System.out.println("  [SAVED] New total " + money(a.getTotal()) + " | balance " + money(DataStore.balance(a))
                + " | verified overpayment " + money(DataStore.overpayment(a)));
    }

    // ================================================================ 18. statement
    public static void statement() {
        ConsoleIO.header("TAXPAYER STATEMENT");
        String key = ConsoleIO.readLine("Taxpayer TIN / party ID (Enter = cancel): ");
        if (key.isEmpty()) {
            return;
        }
        RegisteredTaxpayer t = DataStore.findTaxpayer(key);
        if (t == null) {
            System.out.println("  RecordNotFound: no taxpayer with TIN/ID '" + key + "'.");
            return;
        }
        t.printDetails();
        BigDecimal assessed = BigDecimal.ZERO;
        BigDecimal pens = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal refunded = BigDecimal.ZERO;
        BigDecimal outstanding = BigDecimal.ZERO;
        BigDecimal overpaid = BigDecimal.ZERO;
        for (int i = 0; i < DataStore.obligationCount; i++) {
            TaxObligation o = DataStore.obligations[i];
            if (o.getTaxpayer() != t) {
                continue;
            }
            System.out.println("\n  " + o.getSummary());
            for (int j = 0; j < DataStore.declarationCount; j++) {
                if (DataStore.declarations[j].getObligation() == o) {
                    System.out.println("    " + DataStore.declarations[j].getSummary());
                }
            }
            for (int j = 0; j < DataStore.penaltyCount; j++) {
                if (DataStore.penalties[j].getObligation() == o) {
                    System.out.println("    " + DataStore.penalties[j].getSummary());
                }
            }
            pens = pens.add(DataStore.penaltiesFor(o));
            for (int j = 0; j < DataStore.assessmentCount; j++) {
                TaxAssessment a = DataStore.assessments[j];
                if (a.getDeclaration().getObligation() != o) {
                    continue;
                }
                System.out.println("    " + a.getSummary());
                for (int k = 0; k < DataStore.paymentCount; k++) {
                    if (DataStore.payments[k].getAssessment() == a) {
                        System.out.println("      " + DataStore.payments[k].getSummary());
                    }
                }
                if ("CONFIRMED".equals(a.getStatus())) {
                    assessed = assessed.add(a.getTotal());
                    paid = paid.add(DataStore.paymentsFor(a));
                    refunded = refunded.add(DataStore.approvedRefundsFor(a));
                    outstanding = outstanding.add(DataStore.balance(a));
                    overpaid = overpaid.add(DataStore.overpayment(a));
                }
            }
        }
        for (int i = 0; i < DataStore.refundCount; i++) {
            if (DataStore.refunds[i].getTaxpayer() == t) {
                System.out.println("  " + DataStore.refunds[i].getSummary());
            }
        }
        for (int i = 0; i < DataStore.clearanceCount; i++) {
            if (DataStore.clearances[i].getTaxpayer() == t) {
                System.out.println("  " + DataStore.clearances[i].getSummary());
            }
        }
        System.out.println("\n  ---- TOTALS (confirmed assessments) ----");
        System.out.println("  Assessed       : " + money(assessed));
        System.out.println("  Penalties      : " + money(pens));
        System.out.println("  Paid           : " + money(paid));
        System.out.println("  Refunds approved: " + money(refunded));
        System.out.println("  OUTSTANDING    : " + money(outstanding));
        System.out.println("  Overpayment    : " + money(overpaid));
        String blocker = DataStore.clearanceBlocker(t);
        System.out.println("  Clearance      : " + (blocker == null ? "ELIGIBLE" : "NOT ELIGIBLE - " + blocker));
    }

    // ================================================================ 19. outstanding
    public static void outstandingBalances() {
        ConsoleIO.header("OUTSTANDING BALANCES");
        BigDecimal total = BigDecimal.ZERO;
        int rows = 0;
        for (int i = 0; i < DataStore.assessmentCount; i++) {
            TaxAssessment a = DataStore.assessments[i];
            BigDecimal bal = DataStore.balance(a);
            if (bal.signum() > 0) {
                TaxObligation o = a.getDeclaration().getObligation();
                System.out.printf("  %-10s | TIN %s | %-6s | total %s + pen %s - paid %s = %s%s%n",
                        a.getId(), o.getTaxpayer().getTin(), o.getTaxType().getTaxCode(), money(a.getTotal()),
                        money(DataStore.penaltiesFor(o)), money(DataStore.paymentsFor(a)), money(bal),
                        DataStore.isOverdue(o) ? "  OVERDUE" : "");
                total = total.add(bal);
                rows++;
            }
        }
        for (int i = 0; i < DataStore.obligationCount; i++) {
            TaxObligation o = DataStore.obligations[i];
            if (DataStore.activeDeclaration(o) == null && DataStore.isOverdue(o)) {
                System.out.println("  " + o.getId() + " | TIN " + o.getTaxpayer().getTin() + " | NOT FILED, overdue since " + o.getDueDate());
                rows++;
            }
        }
        System.out.println(rows == 0 ? "  No outstanding balances." : "  Grand total outstanding: " + money(total));
    }

    // ================================================================ 20. reports
    public static void reports() {
        ConsoleIO.header("TAX REPORTS (illustrative figures)");
        System.out.println("  Records: individuals " + DataStore.individualCount + ", corporates " + DataStore.corporateCount
                + ", officers " + DataStore.officerCount + ", tax types " + DataStore.taxTypeCount
                + ", obligations " + DataStore.obligationCount + ", declarations " + DataStore.declarationCount
                + ", assessments " + DataStore.assessmentCount + ", payments " + DataStore.paymentCount
                + ", penalties " + DataStore.penaltyCount + ", refunds " + DataStore.refundCount
                + ", clearances " + DataStore.clearanceCount);

        System.out.println("\n  -- By tax type --");
        for (int i = 0; i < DataStore.taxTypeCount; i++) {
            TaxType tt = DataStore.taxTypes[i];
            BigDecimal declared = BigDecimal.ZERO;
            BigDecimal assessed = BigDecimal.ZERO;
            BigDecimal paid = BigDecimal.ZERO;
            int count = 0;
            for (int j = 0; j < DataStore.declarationCount; j++) {
                TaxDeclaration d = DataStore.declarations[j];
                if (d.getObligation().getTaxType() == tt && d.isActive()) {
                    declared = declared.add(d.getDeclaredTax());
                    count++;
                }
            }
            for (int j = 0; j < DataStore.assessmentCount; j++) {
                TaxAssessment a = DataStore.assessments[j];
                if (a.getDeclaration().getObligation().getTaxType() == tt && "CONFIRMED".equals(a.getStatus())) {
                    assessed = assessed.add(a.getTotal());
                    paid = paid.add(DataStore.paymentsFor(a));
                }
            }
            System.out.printf("  %-6s %-22s decl %3d | declared %15s | assessed %15s | collected %15s%n",
                    tt.getTaxCode(), tt.getTaxName(), count, money(declared), money(assessed), money(paid));
        }

        BigDecimal pens = BigDecimal.ZERO;
        for (int i = 0; i < DataStore.penaltyCount; i++) {
            pens = pens.add(DataStore.penalties[i].getPenaltyAmount());
        }
        BigDecimal refunded = BigDecimal.ZERO;
        int pendingRefunds = 0;
        for (int i = 0; i < DataStore.refundCount; i++) {
            TaxRefund r = DataStore.refunds[i];
            if ("APPROVED".equals(r.getStatus())) {
                refunded = refunded.add(r.getRequestedAmount());
            } else if ("PENDING".equals(r.getStatus())) {
                pendingRefunds++;
            }
        }
        BigDecimal outstanding = BigDecimal.ZERO;
        for (int i = 0; i < DataStore.assessmentCount; i++) {
            outstanding = outstanding.add(DataStore.balance(DataStore.assessments[i]));
        }
        int late = 0;
        for (int i = 0; i < DataStore.declarationCount; i++) {
            if (DataStore.declarations[i].isLateFiling()) {
                late++;
            }
        }
        int approvedClearances = 0;
        for (int i = 0; i < DataStore.clearanceCount; i++) {
            if ("APPROVED".equals(DataStore.clearances[i].getStatus())) {
                approvedClearances++;
            }
        }
        System.out.println("\n  -- Payments by method --");
        String[] methods = {"CASH", "BANK_TRANSFER", "MOBILE_MONEY", "CARD"};
        for (String m : methods) {
            BigDecimal sum = BigDecimal.ZERO;
            for (int i = 0; i < DataStore.paymentCount; i++) {
                if (m.equals(DataStore.payments[i].getPaymentMethod())) {
                    sum = sum.add(DataStore.payments[i].getAmount());
                }
            }
            System.out.printf("  %-14s %15s%n", m, money(sum));
        }
        System.out.println("\n  -- Compliance --");
        System.out.println("  Late declarations     : " + late);
        System.out.println("  Penalties charged     : " + money(pens));
        System.out.println("  Refunds approved      : " + money(refunded) + " (" + pendingRefunds + " pending)");
        System.out.println("  Total outstanding     : " + money(outstanding));
        System.out.println("  Clearances approved   : " + approvedClearances);
    }

    // ================================================================ 21. polymorphism
    public static void polymorphism() {
        ConsoleIO.header("POLYMORPHISM DEMONSTRATION");
        TaxParty[] parties = DataStore.allParties();
        Identifiable[] records = DataStore.allRecords();
        boolean temporary = false;
        if (parties.length == 0) {
            temporary = true;
            System.out.println("  (No saved parties yet - using 3 TEMPORARY objects that are NOT saved.)");
            LocalDate dob = LocalDate.of(1990, 1, 15);
            parties = new TaxParty[]{
                new IndividualTaxpayer("DEMO-I", "Aline", "Uwase", "aline@example.com", "0788000001", dob,
                        "100000001", LocalDate.of(2020, 1, 1), "ACTIVE", "Gasabo", "Remera", "Kigali HQ",
                        "1199080000000001", "Trader", "Aline Shop", LocalDate.of(2015, 5, 1), new BigDecimal("12000000.00"), true),
                new CorporateTaxpayer("DEMO-C", "Eric", "Mugisha", "eric@acme.rw", "0788000002", dob,
                        "100000002", LocalDate.of(2021, 3, 1), "ACTIVE", "Kicukiro", "Niboye", "Kigali HQ",
                        "RDB-2019-001", "ACME Ltd", LocalDate.of(2019, 2, 1), "Retail", "Eric Mugisha", new BigDecimal("90000000.00")),
                new RevenueOfficer("DEMO-O", "Grace", "Ineza", "grace@tams.rw", "0788000003", dob,
                        "STF-001", "Refunds", "SUPERVISOR", LocalDate.of(2018, 6, 1), new BigDecimal("5000000.00"), true)
            };
            records = new Identifiable[]{parties[0], parties[1], parties[2]};
        }

        System.out.println("\n  1) TaxParty[] - same method calls, different overridden behaviour:");
        for (TaxParty p : parties) {
            System.out.println("  - runtime class : " + p.getClass().getSimpleName());
            System.out.println("    getPartyRole(): " + p.getPartyRole());
            System.out.println("    getDisplayName(): " + p.getDisplayName());
            System.out.println("    getSummary()  : " + p.getSummary());
            if (p instanceof RegisteredTaxpayer) {
                RegisteredTaxpayer t = (RegisteredTaxpayer) p; // abstract-type reference
                System.out.println("    getTaxpayerCategory(): " + t.getTaxpayerCategory()
                        + " | turnover " + money(t.getAnnualTurnover()));
            }
        }

        System.out.println("\n  2) Identifiable[] - interface references to " + records.length + " objects of different classes:");
        for (Identifiable r : records) {
            String state;
            try {
                ((Validatable) r).validate(); // each class runs its own validate()
                state = "VALID";
            } catch (ValidationException e) {
                state = "INVALID (" + e.getMessage() + ")";
            }
            System.out.printf("  - %-20s id=%-12s active=%-5s %s | %s%n", r.getClass().getSimpleName(), r.getId(),
                    r.isActive(), state, r.getDisplayName());
        }
        if (temporary) {
            System.out.println("\n  Temporary demo objects discarded (nothing saved).");
        }
    }
}
