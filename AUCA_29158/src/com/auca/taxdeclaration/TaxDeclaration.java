package com.auca.taxdeclaration;

import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.InvalidTaxPeriodException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.taxobligation.TaxObligation;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Concrete class: a taxpayer's declaration for one obligation.
 * Status: FILED or LATE (decided by filing date vs due date) -> ASSESSED or REJECTED.
 */
public class TaxDeclaration implements Identifiable, Validatable {
    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private String declarationId;
    private TaxObligation obligation;
    private LocalDate filingDate;
    private BigDecimal taxableAmount;
    private BigDecimal declaredTax;
    private String status;

    public TaxDeclaration(String declarationId, TaxObligation obligation, LocalDate filingDate,
                          BigDecimal taxableAmount, BigDecimal declaredTax, String status) {
        this.declarationId = declarationId == null ? null : declarationId.trim();
        this.obligation = obligation;
        this.filingDate = filingDate;
        this.taxableAmount = taxableAmount;
        this.declaredTax = declaredTax;
        this.status = status;
    }

    /** Domain extension: filing after the due date is late. The filing date itself is never changed. */
    public boolean isLateFiling() {
        return filingDate != null && obligation != null && filingDate.isAfter(obligation.getDueDate());
    }

    /** Domain extension: expected tax from the TaxType rate. */
    public BigDecimal getExpectedTax() {
        return obligation.getTaxType().calculateTax(taxableAmount);
    }

    /** FILED/LATE -> ASSESSED or REJECTED. Everything else is refused. */
    public void transitionTo(String newStatus) throws InvalidStatusTransitionException {
        boolean open = "FILED".equals(status) || "LATE".equals(status);
        if (open && ("ASSESSED".equals(newStatus) || "REJECTED".equals(newStatus))) {
            status = newStatus;
            return;
        }
        throw new InvalidStatusTransitionException("Declaration " + declarationId + " cannot move from "
                + status + " to " + newStatus + ".");
    }

    /** Used when an assessment is cancelled: ASSESSED goes back to FILED or LATE. */
    public void reopen() throws InvalidStatusTransitionException {
        if (!"ASSESSED".equals(status)) {
            throw new InvalidStatusTransitionException("Only an ASSESSED declaration can be reopened (current " + status + ").");
        }
        status = isLateFiling() ? "LATE" : "FILED";
    }

    @Override
    public String getId() {
        return declarationId;
    }

    @Override
    public String getDisplayName() {
        return "Declaration " + declarationId + " (" + status + ")";
    }

    /** Active = not rejected. Only one active declaration is allowed per obligation. */
    @Override
    public boolean isActive() {
        return !"REJECTED".equals(status);
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Declaration ID", declarationId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requireNotNull("Obligation", obligation);
        Validatable.requireNotFuture("Filing date", filingDate);
        if (filingDate.isBefore(obligation.getPeriodStart())) {
            throw new InvalidTaxPeriodException("Filing date (" + filingDate + ") cannot be before the tax period starts ("
                    + obligation.getPeriodStart() + ").");
        }
        Validatable.requireAmount("Taxable amount", taxableAmount, false);
        Validatable.requireAmount("Declared tax", declaredTax, false);
        BigDecimal expected = getExpectedTax();
        if (declaredTax.subtract(expected).abs().compareTo(TOLERANCE) > 0) {
            throw new InvalidTaxCalculationException("Declared tax " + declaredTax.toPlainString()
                    + " does not match expected tax " + expected.toPlainString() + " ("
                    + taxableAmount.toPlainString() + " x " + obligation.getTaxType().getRate().toPlainString() + " / 100).");
        }
        Validatable.requireOneOf("Declaration status", status, "FILED", "LATE", "ASSESSED", "REJECTED");
        if (("FILED".equals(status) && isLateFiling()) || ("LATE".equals(status) && !isLateFiling())) {
            throw new ValidationException("Status " + status + " does not match the filing date vs due date.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- TAX DECLARATION ----------------");
        Validatable.printField("Declaration ID", declarationId);
        Validatable.printField("Obligation", obligation);
        Validatable.printField("Filing date", filingDate);
        Validatable.printField("Taxable amount", taxableAmount);
        Validatable.printField("Declared tax", declaredTax);
        Validatable.printField("Status", status);
    }

    @Override
    public String getSummary() {
        return String.format("DECLARATION | %-10s | obl %s | TIN %s | filed %s | taxable %s | tax %s | %s",
                declarationId, obligation.getId(), obligation.getTaxpayer().getTin(), filingDate,
                taxableAmount.toPlainString(), declaredTax.toPlainString(), status);
    }

    public TaxObligation getObligation() {
        return obligation;
    }

    public LocalDate getFilingDate() {
        return filingDate;
    }

    public BigDecimal getTaxableAmount() {
        return taxableAmount;
    }

    public BigDecimal getDeclaredTax() {
        return declaredTax;
    }

    public String getStatus() {
        return status;
    }
}
