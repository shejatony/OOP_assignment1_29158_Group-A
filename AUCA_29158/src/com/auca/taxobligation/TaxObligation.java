package com.auca.taxobligation;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidTaxPeriodException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.taxtype.TaxType;

import java.time.LocalDate;

/** Concrete class: one taxpayer must file one tax type for one period. Holds object references, not text IDs. */
public class TaxObligation implements Identifiable, Validatable {
    private String obligationId;
    private RegisteredTaxpayer taxpayer;
    private TaxType taxType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private LocalDate dueDate;

    public TaxObligation(String obligationId, RegisteredTaxpayer taxpayer, TaxType taxType,
                         LocalDate periodStart, LocalDate periodEnd, LocalDate dueDate) {
        this.obligationId = obligationId == null ? null : obligationId.trim();
        this.taxpayer = taxpayer;
        this.taxType = taxType;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.dueDate = dueDate;
    }

    /** Domain extension: same taxpayer + same tax type + periods that share at least one day. */
    public boolean overlaps(TaxObligation other) {
        return other != null && other != this
                && other.taxpayer == taxpayer && other.taxType == taxType
                && !other.periodEnd.isBefore(periodStart) && !other.periodStart.isAfter(periodEnd);
    }

    @Override
    public String getId() {
        return obligationId;
    }

    @Override
    public String getDisplayName() {
        return taxType.getTaxCode() + " " + periodStart + " to " + periodEnd + " for " + taxpayer.getTin();
    }

    /** Active when both the taxpayer and the tax type are active. */
    @Override
    public boolean isActive() {
        return taxpayer != null && taxType != null && taxpayer.isActive() && taxType.isActive();
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Obligation ID", obligationId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requireNotNull("Taxpayer", taxpayer);
        Validatable.requireNotNull("Tax type", taxType);
        Validatable.requireNotNull("Period start", periodStart);
        Validatable.requireNotNull("Period end", periodEnd);
        Validatable.requireNotNull("Due date", dueDate);
        if (periodStart.isAfter(periodEnd)) {
            throw new InvalidTaxPeriodException("Period start (" + periodStart + ") must be on or before period end (" + periodEnd + ").");
        }
        if (dueDate.isBefore(periodEnd)) {
            throw new InvalidTaxPeriodException("Due date (" + dueDate + ") must not be before period end (" + periodEnd + ").");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- TAX OBLIGATION ----------------");
        Validatable.printField("Obligation ID", obligationId);
        Validatable.printField("Taxpayer", taxpayer);
        Validatable.printField("Tax type", taxType);
        Validatable.printField("Period start", periodStart);
        Validatable.printField("Period end", periodEnd);
        Validatable.printField("Due date", dueDate);
    }

    @Override
    public String getSummary() {
        return String.format("OBLIGATION  | %-10s | TIN %s | %s | %s..%s | due %s",
                obligationId, taxpayer.getTin(), taxType.getTaxCode(), periodStart, periodEnd, dueDate);
    }

    public RegisteredTaxpayer getTaxpayer() {
        return taxpayer;
    }

    public TaxType getTaxType() {
        return taxType;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }
}
