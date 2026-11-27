package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.abstracts.TaxParty;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.DuplicateRecordException;
import com.auca.exceptions.ValidationException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.interfaces.Identifiable;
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

/**
 * In-memory storage using ONLY fixed-size typed arrays and integer counters (no collections).
 * Every add method re-checks capacity and uniqueness before storing, so a full array or a
 * duplicate save never corrupts existing data.
 */
public final class DataStore {
    static final IndividualTaxpayer[] individuals = new IndividualTaxpayer[100];
    static final CorporateTaxpayer[] corporates = new CorporateTaxpayer[100];
    static final RevenueOfficer[] officers = new RevenueOfficer[50];
    static final TaxType[] taxTypes = new TaxType[50];
    static final TaxObligation[] obligations = new TaxObligation[200];
    static final TaxDeclaration[] declarations = new TaxDeclaration[200];
    static final TaxAssessment[] assessments = new TaxAssessment[200];
    static final TaxPayment[] payments = new TaxPayment[300];
    static final Penalty[] penalties = new Penalty[200];
    static final TaxRefund[] refunds = new TaxRefund[100];
    static final TaxClearance[] clearances = new TaxClearance[100];

    static int individualCount;
    static int corporateCount;
    static int officerCount;
    static int taxTypeCount;
    static int obligationCount;
    static int declarationCount;
    static int assessmentCount;
    static int paymentCount;
    static int penaltyCount;
    static int refundCount;
    static int clearanceCount;

    private DataStore() {
    }

    static boolean same(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void ensureCapacity(int count, int capacity, String what) throws ValidationException {
        if (count >= capacity) {
            throw new ValidationException("Storage for " + what + " is full (" + capacity
                    + " records). Existing data is unchanged.");
        }
    }

    // ================================================================ uniqueness checks
    /** IDs are unique across ALL record types (party IDs, tax type IDs, obligation IDs, ...). */
    static boolean idExists(String id) {
        return findAny(id) != null;
    }

    static boolean tinExists(String tin) {
        for (int i = 0; i < individualCount; i++) {
            if (same(individuals[i].getTin(), tin)) {
                return true;
            }
        }
        for (int i = 0; i < corporateCount; i++) {
            if (same(corporates[i].getTin(), tin)) {
                return true;
            }
        }
        return false;
    }

    static boolean nationalIdExists(String nationalId) {
        for (int i = 0; i < individualCount; i++) {
            if (same(individuals[i].getNationalId(), nationalId)) {
                return true;
            }
        }
        return false;
    }

    static boolean companyNoExists(String companyNo) {
        for (int i = 0; i < corporateCount; i++) {
            if (same(corporates[i].getCompanyRegistrationNo(), companyNo)) {
                return true;
            }
        }
        return false;
    }

    static boolean staffNumberExists(String staffNumber) {
        for (int i = 0; i < officerCount; i++) {
            if (same(officers[i].getStaffNumber(), staffNumber)) {
                return true;
            }
        }
        return false;
    }

    static boolean taxCodeExists(String code) {
        for (int i = 0; i < taxTypeCount; i++) {
            if (same(taxTypes[i].getTaxCode(), code)) {
                return true;
            }
        }
        return false;
    }

    static boolean paymentReferenceExists(String reference) {
        for (int i = 0; i < paymentCount; i++) {
            if (same(payments[i].getPaymentReference(), reference)) {
                return true;
            }
        }
        return false;
    }

    private static void requireNewId(String id) throws DuplicateRecordException {
        if (idExists(id)) {
            throw new DuplicateRecordException("ID '" + id + "' is already used by another record.");
        }
    }

    // ================================================================ add (with re-validation of uniqueness)
    static void addIndividual(IndividualTaxpayer t) throws ValidationException, DuplicateRecordException {
        ensureCapacity(individualCount, individuals.length, "individual taxpayers");
        requireNewId(t.getId());
        if (tinExists(t.getTin())) {
            throw new DuplicateRecordException("TIN " + t.getTin() + " is already registered (TIN is unique across individual and corporate taxpayers).");
        }
        if (nationalIdExists(t.getNationalId())) {
            throw new DuplicateRecordException("National ID " + t.getNationalId() + " is already registered.");
        }
        individuals[individualCount++] = t;
    }

    static void addCorporate(CorporateTaxpayer t) throws ValidationException, DuplicateRecordException {
        ensureCapacity(corporateCount, corporates.length, "corporate taxpayers");
        requireNewId(t.getId());
        if (tinExists(t.getTin())) {
            throw new DuplicateRecordException("TIN " + t.getTin() + " is already registered (TIN is unique across individual and corporate taxpayers).");
        }
        if (companyNoExists(t.getCompanyRegistrationNo())) {
            throw new DuplicateRecordException("Company registration number " + t.getCompanyRegistrationNo() + " already exists.");
        }
        corporates[corporateCount++] = t;
    }

    static void addOfficer(RevenueOfficer o) throws ValidationException, DuplicateRecordException {
        ensureCapacity(officerCount, officers.length, "revenue officers");
        requireNewId(o.getId());
        if (staffNumberExists(o.getStaffNumber())) {
            throw new DuplicateRecordException("Staff number " + o.getStaffNumber() + " already exists.");
        }
        officers[officerCount++] = o;
    }

    static void addTaxType(TaxType t) throws ValidationException, DuplicateRecordException {
        ensureCapacity(taxTypeCount, taxTypes.length, "tax types");
        requireNewId(t.getId());
        if (taxCodeExists(t.getTaxCode())) {
            throw new DuplicateRecordException("Tax code " + t.getTaxCode() + " already exists.");
        }
        taxTypes[taxTypeCount++] = t;
    }

    static void addObligation(TaxObligation o) throws ValidationException, DuplicateRecordException {
        ensureCapacity(obligationCount, obligations.length, "obligations");
        requireNewId(o.getId());
        TaxObligation clash = findOverlap(o);
        if (clash != null) {
            throw new DuplicateRecordException("Period overlaps existing obligation " + clash.getId() + " ("
                    + clash.getPeriodStart() + " to " + clash.getPeriodEnd() + ") for the same taxpayer and tax type.");
        }
        obligations[obligationCount++] = o;
    }

    static void addDeclaration(TaxDeclaration d) throws ValidationException, DuplicateRecordException {
        ensureCapacity(declarationCount, declarations.length, "declarations");
        requireNewId(d.getId());
        TaxDeclaration existing = activeDeclaration(d.getObligation());
        if (existing != null) {
            throw new DuplicateRecordException("Obligation " + d.getObligation().getId() + " already has active declaration "
                    + existing.getId() + " (" + existing.getStatus() + "). Only one active declaration is allowed.");
        }
        declarations[declarationCount++] = d;
    }

    static void addAssessment(TaxAssessment a) throws ValidationException, DuplicateRecordException {
        ensureCapacity(assessmentCount, assessments.length, "assessments");
        requireNewId(a.getId());
        TaxAssessment existing = activeAssessment(a.getDeclaration());
        if (existing != null) {
            throw new DuplicateRecordException("Declaration " + a.getDeclaration().getId() + " already has assessment " + existing.getId() + ".");
        }
        assessments[assessmentCount++] = a;
    }

    static void addPayment(TaxPayment p) throws ValidationException, DuplicateRecordException {
        ensureCapacity(paymentCount, payments.length, "payments");
        requireNewId(p.getId());
        if (paymentReferenceExists(p.getPaymentReference())) {
            throw new DuplicateRecordException("Payment reference " + p.getPaymentReference() + " was already used.");
        }
        payments[paymentCount++] = p;
    }

    static void addPenalty(Penalty p) throws ValidationException, DuplicateRecordException {
        ensureCapacity(penaltyCount, penalties.length, "penalties");
        requireNewId(p.getId());
        if (findPenalty(p.getObligation(), p.getPenaltyType()) != null) {
            throw new DuplicateRecordException("A " + p.getPenaltyType() + " penalty already exists for obligation " + p.getObligation().getId() + ".");
        }
        penalties[penaltyCount++] = p;
    }

    static void addRefund(TaxRefund r) throws ValidationException, DuplicateRecordException {
        ensureCapacity(refundCount, refunds.length, "refunds");
        requireNewId(r.getId());
        if (hasPendingRefund(r.getAssessment())) {
            throw new DuplicateRecordException("Assessment " + r.getAssessment().getId() + " already has a PENDING refund.");
        }
        refunds[refundCount++] = r;
    }

    static void addClearance(TaxClearance c) throws ValidationException, DuplicateRecordException {
        ensureCapacity(clearanceCount, clearances.length, "clearances");
        requireNewId(c.getId());
        for (int i = 0; i < clearanceCount; i++) {
            if (clearances[i].getTaxpayer() == c.getTaxpayer() && "PENDING".equals(clearances[i].getStatus())) {
                throw new DuplicateRecordException("Taxpayer already has PENDING clearance request " + clearances[i].getId() + ".");
            }
        }
        clearances[clearanceCount++] = c;
    }

    // ================================================================ finders
    static RegisteredTaxpayer findTaxpayer(String key) {
        for (int i = 0; i < individualCount; i++) {
            if (same(individuals[i].getTin(), key) || same(individuals[i].getId(), key)) {
                return individuals[i];
            }
        }
        for (int i = 0; i < corporateCount; i++) {
            if (same(corporates[i].getTin(), key) || same(corporates[i].getId(), key)) {
                return corporates[i];
            }
        }
        return null;
    }

    static RevenueOfficer findOfficer(String key) {
        for (int i = 0; i < officerCount; i++) {
            if (same(officers[i].getStaffNumber(), key) || same(officers[i].getId(), key)) {
                return officers[i];
            }
        }
        return null;
    }

    static TaxType findTaxType(String key) {
        for (int i = 0; i < taxTypeCount; i++) {
            if (same(taxTypes[i].getTaxCode(), key) || same(taxTypes[i].getId(), key)) {
                return taxTypes[i];
            }
        }
        return null;
    }

    static TaxObligation findObligation(String id) {
        for (int i = 0; i < obligationCount; i++) {
            if (same(obligations[i].getId(), id)) {
                return obligations[i];
            }
        }
        return null;
    }

    static TaxDeclaration findDeclaration(String id) {
        for (int i = 0; i < declarationCount; i++) {
            if (same(declarations[i].getId(), id)) {
                return declarations[i];
            }
        }
        return null;
    }

    static TaxAssessment findAssessment(String id) {
        for (int i = 0; i < assessmentCount; i++) {
            if (same(assessments[i].getId(), id)) {
                return assessments[i];
            }
        }
        return null;
    }

    static TaxRefund findRefund(String id) {
        for (int i = 0; i < refundCount; i++) {
            if (same(refunds[i].getId(), id)) {
                return refunds[i];
            }
        }
        return null;
    }

    static TaxClearance findClearance(String id) {
        for (int i = 0; i < clearanceCount; i++) {
            if (same(clearances[i].getId(), id)) {
                return clearances[i];
            }
        }
        return null;
    }

    /** All records as one Identifiable[] (used by search, uniqueness and the polymorphism demo). */
    static Identifiable[] allRecords() {
        int total = individualCount + corporateCount + officerCount + taxTypeCount + obligationCount + declarationCount
                + assessmentCount + paymentCount + penaltyCount + refundCount + clearanceCount;
        Identifiable[] all = new Identifiable[total];
        int k = 0;
        for (int i = 0; i < individualCount; i++) all[k++] = individuals[i];
        for (int i = 0; i < corporateCount; i++) all[k++] = corporates[i];
        for (int i = 0; i < officerCount; i++) all[k++] = officers[i];
        for (int i = 0; i < taxTypeCount; i++) all[k++] = taxTypes[i];
        for (int i = 0; i < obligationCount; i++) all[k++] = obligations[i];
        for (int i = 0; i < declarationCount; i++) all[k++] = declarations[i];
        for (int i = 0; i < assessmentCount; i++) all[k++] = assessments[i];
        for (int i = 0; i < paymentCount; i++) all[k++] = payments[i];
        for (int i = 0; i < penaltyCount; i++) all[k++] = penalties[i];
        for (int i = 0; i < refundCount; i++) all[k++] = refunds[i];
        for (int i = 0; i < clearanceCount; i++) all[k++] = clearances[i];
        return all;
    }

    /** All parties as one TaxParty[] (polymorphism demo). */
    static TaxParty[] allParties() {
        TaxParty[] all = new TaxParty[individualCount + corporateCount + officerCount];
        int k = 0;
        for (int i = 0; i < individualCount; i++) all[k++] = individuals[i];
        for (int i = 0; i < corporateCount; i++) all[k++] = corporates[i];
        for (int i = 0; i < officerCount; i++) all[k++] = officers[i];
        return all;
    }

    static Identifiable findAny(String id) {
        Identifiable[] all = allRecords();
        for (Identifiable record : all) {
            if (same(record.getId(), id)) {
                return record;
            }
        }
        return null;
    }

    // ================================================================ cross-record business logic
    static TaxObligation findOverlap(TaxObligation candidate) {
        for (int i = 0; i < obligationCount; i++) {
            if (candidate.overlaps(obligations[i])) {
                return obligations[i];
            }
        }
        return null;
    }

    static TaxDeclaration activeDeclaration(TaxObligation obligation) {
        for (int i = 0; i < declarationCount; i++) {
            if (declarations[i].getObligation() == obligation && declarations[i].isActive()) {
                return declarations[i];
            }
        }
        return null;
    }

    static TaxAssessment activeAssessment(TaxDeclaration declaration) {
        for (int i = 0; i < assessmentCount; i++) {
            if (assessments[i].getDeclaration() == declaration && assessments[i].isActive()) {
                return assessments[i];
            }
        }
        return null;
    }

    static TaxAssessment confirmedAssessment(TaxObligation obligation) {
        for (int i = 0; i < assessmentCount; i++) {
            if (assessments[i].getDeclaration().getObligation() == obligation && "CONFIRMED".equals(assessments[i].getStatus())) {
                return assessments[i];
            }
        }
        return null;
    }

    static Penalty findPenalty(TaxObligation obligation, String type) {
        for (int i = 0; i < penaltyCount; i++) {
            if (penalties[i].getObligation() == obligation && same(penalties[i].getPenaltyType(), type)) {
                return penalties[i];
            }
        }
        return null;
    }

    static BigDecimal penaltiesFor(TaxObligation obligation) {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < penaltyCount; i++) {
            if (penalties[i].getObligation() == obligation) {
                sum = sum.add(penalties[i].getPenaltyAmount());
            }
        }
        return sum;
    }

    static BigDecimal paymentsFor(TaxAssessment assessment) {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < paymentCount; i++) {
            if (payments[i].getAssessment() == assessment) {
                sum = sum.add(payments[i].getAmount());
            }
        }
        return sum;
    }

    static BigDecimal approvedRefundsFor(TaxAssessment assessment) {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < refundCount; i++) {
            if (refunds[i].getAssessment() == assessment && "APPROVED".equals(refunds[i].getStatus())) {
                sum = sum.add(refunds[i].getRequestedAmount());
            }
        }
        return sum;
    }

    static boolean hasPendingRefund(TaxAssessment assessment) {
        for (int i = 0; i < refundCount; i++) {
            if (refunds[i].getAssessment() == assessment && "PENDING".equals(refunds[i].getStatus())) {
                return true;
            }
        }
        return false;
    }

    /** net = assessment total + penalties - confirmed payments + approved refunds already paid back. */
    private static BigDecimal net(TaxAssessment a) {
        return a.getTotal().add(penaltiesFor(a.getDeclaration().getObligation()))
                .subtract(paymentsFor(a)).add(approvedRefundsFor(a));
    }

    /** Balance = assessment total + applicable penalties - confirmed payments (never below zero). */
    static BigDecimal balance(TaxAssessment a) {
        if (!"CONFIRMED".equals(a.getStatus())) {
            return BigDecimal.ZERO;
        }
        BigDecimal n = net(a);
        return n.signum() > 0 ? n : BigDecimal.ZERO;
    }

    /** Verified overpayment = amount paid above what is owed (minus refunds already approved). */
    static BigDecimal overpayment(TaxAssessment a) {
        if (!"CONFIRMED".equals(a.getStatus())) {
            return BigDecimal.ZERO;
        }
        BigDecimal n = net(a);
        return n.signum() < 0 ? n.negate() : BigDecimal.ZERO;
    }

    /** Outstanding amount on an obligation: confirmed assessment balance, or unpaid penalties if not yet assessed. */
    static BigDecimal obligationBalance(TaxObligation o) {
        TaxAssessment a = confirmedAssessment(o);
        return a != null ? balance(a) : penaltiesFor(o);
    }

    static boolean isOverdue(TaxObligation o) {
        return LocalDate.now().isAfter(o.getDueDate());
    }

    /** Returns why a taxpayer cannot get clearance, or null if eligible. */
    static String clearanceBlocker(RegisteredTaxpayer t) {
        if (!t.isActive()) {
            return "taxpayer status is " + t.getTaxpayerStatus() + " (must be ACTIVE).";
        }
        for (int i = 0; i < obligationCount; i++) {
            TaxObligation o = obligations[i];
            if (o.getTaxpayer() != t) {
                continue;
            }
            TaxDeclaration d = activeDeclaration(o);
            if (d == null) {
                if (isOverdue(o)) {
                    return "obligation " + o.getId() + " is overdue (due " + o.getDueDate() + ") and not filed.";
                }
                continue;
            }
            if ("FILED".equals(d.getStatus()) || "LATE".equals(d.getStatus())) {
                return "declaration " + d.getId() + " is unresolved (" + d.getStatus() + ", not yet assessed).";
            }
            TaxAssessment a = activeAssessment(d);
            if (a != null && "DRAFT".equals(a.getStatus())) {
                return "assessment " + a.getId() + " is still DRAFT (unresolved).";
            }
            BigDecimal owed = obligationBalance(o);
            if (owed.signum() > 0) {
                return "obligation " + o.getId() + " has unpaid balance " + ConsoleIO.money(owed)
                        + (isOverdue(o) ? " (OVERDUE)." : ".");
            }
        }
        return null;
    }
}
