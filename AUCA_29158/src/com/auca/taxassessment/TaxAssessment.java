package com.auca.taxassessment;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.taxdeclaration.TaxDeclaration;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: the administration's assessment of a declaration. Status DRAFT -> CONFIRMED or CANCELLED. */
public class TaxAssessment implements Identifiable, Validatable {
    private String assessmentId;
    private TaxDeclaration declaration;
    private BigDecimal assessedTax;
    private BigDecimal adjustmentAmount;
    private LocalDate assessmentDate;
    private String status;

    public TaxAssessment(String assessmentId, TaxDeclaration declaration, BigDecimal assessedTax,
                         BigDecimal adjustmentAmount, LocalDate assessmentDate, String status) {
        this.assessmentId = assessmentId == null ? null : assessmentId.trim();
        this.declaration = declaration;
        this.assessedTax = assessedTax;
        this.adjustmentAmount = adjustmentAmount;
        this.assessmentDate = assessmentDate;
        this.status = status;
    }

    /** Domain extension: total = assessedTax + adjustmentAmount. */
    public BigDecimal getTotal() {
        return assessedTax.add(adjustmentAmount);
    }

    public RegisteredTaxpayer getTaxpayer() {
        return declaration.getObligation().getTaxpayer();
    }

    /** DRAFT -> CONFIRMED or CANCELLED only. */
    public void transitionTo(String newStatus) throws InvalidStatusTransitionException {
        if ("DRAFT".equals(status) && ("CONFIRMED".equals(newStatus) || "CANCELLED".equals(newStatus))) {
            status = newStatus;
            return;
        }
        throw new InvalidStatusTransitionException("Assessment " + assessmentId + " cannot move from "
                + status + " to " + newStatus + ". Only DRAFT -> CONFIRMED/CANCELLED is allowed.");
    }

    @Override
    public String getId() {
        return assessmentId;
    }

    @Override
    public String getDisplayName() {
        return "Assessment " + assessmentId + " total " + getTotal().toPlainString() + " (" + status + ")";
    }

    @Override
    public boolean isActive() {
        return !"CANCELLED".equals(status);
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Assessment ID", assessmentId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requireNotNull("Declaration", declaration);
        if ("REJECTED".equals(declaration.getStatus())) {
            throw new ValidationException("A REJECTED declaration cannot be assessed.");
        }
        Validatable.requireAmount("Assessed tax", assessedTax, false);
        Validatable.requireAmount("Adjustment amount", adjustmentAmount, true);
        if (getTotal().signum() < 0) {
            throw new InvalidTaxCalculationException("Assessment total (" + getTotal().toPlainString() + ") cannot be negative.");
        }
        Validatable.requireNotFuture("Assessment date", assessmentDate);
        if (assessmentDate.isBefore(declaration.getFilingDate())) {
            throw new ValidationException("Assessment date cannot be before the filing date (" + declaration.getFilingDate() + ").");
        }
        Validatable.requireOneOf("Assessment status", status, "DRAFT", "CONFIRMED", "CANCELLED");
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- TAX ASSESSMENT ----------------");
        Validatable.printField("Assessment ID", assessmentId);
        Validatable.printField("Declaration", declaration);
        Validatable.printField("Assessed tax", assessedTax);
        Validatable.printField("Adjustment amount", adjustmentAmount);
        Validatable.printField("Assessment date", assessmentDate);
        Validatable.printField("Status", status);
        Validatable.printField("Total (tax + adjustment)", getTotal());
    }

    @Override
    public String getSummary() {
        return String.format("ASSESSMENT  | %-10s | decl %s | TIN %s | tax %s | adj %s | total %s | %s",
                assessmentId, declaration.getId(), getTaxpayer().getTin(), assessedTax.toPlainString(),
                adjustmentAmount.toPlainString(), getTotal().toPlainString(), status);
    }

    public TaxDeclaration getDeclaration() {
        return declaration;
    }

    public BigDecimal getAssessedTax() {
        return assessedTax;
    }

    public BigDecimal getAdjustmentAmount() {
        return adjustmentAmount;
    }

    /** Authorized adjustment (menu 17). Caller revalidates and rolls back on failure. */
    public void setAdjustmentAmount(BigDecimal adjustmentAmount) {
        this.adjustmentAmount = adjustmentAmount;
    }

    public LocalDate getAssessmentDate() {
        return assessmentDate;
    }

    public String getStatus() {
        return status;
    }
}
