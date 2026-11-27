package com.auca.penalty;

import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.taxobligation.TaxObligation;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Concrete class: an illustrative penalty (NOT a legal rate). penaltyAmount = baseAmount x penaltyRate / 100. */
public class Penalty implements Identifiable, Validatable {
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private String penaltyId;
    private TaxObligation obligation;
    private String penaltyType;
    private BigDecimal baseAmount;
    private BigDecimal penaltyRate;
    private BigDecimal penaltyAmount;

    public Penalty(String penaltyId, TaxObligation obligation, String penaltyType,
                   BigDecimal baseAmount, BigDecimal penaltyRate, BigDecimal penaltyAmount) {
        this.penaltyId = penaltyId == null ? null : penaltyId.trim();
        this.obligation = obligation;
        this.penaltyType = penaltyType == null ? null : penaltyType.trim().toUpperCase();
        this.baseAmount = baseAmount;
        this.penaltyRate = penaltyRate;
        this.penaltyAmount = penaltyAmount;
    }

    /** Domain extension: base x rate / 100 rounded HALF_UP to 2 decimals. */
    public static BigDecimal calculate(BigDecimal baseAmount, BigDecimal penaltyRate) {
        return baseAmount.multiply(penaltyRate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getId() {
        return penaltyId;
    }

    @Override
    public String getDisplayName() {
        return penaltyType + " penalty " + penaltyAmount.toPlainString();
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Penalty ID", penaltyId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requireNotNull("Obligation", obligation);
        Validatable.requireOneOf("Penalty type", penaltyType, "LATE_FILING", "LATE_PAYMENT");
        Validatable.requireAmount("Base amount", baseAmount, false);
        Validatable.requireAmount("Penalty rate", penaltyRate, false);
        if (penaltyRate.compareTo(HUNDRED) > 0) {
            throw new ValidationException("Penalty rate must be between 0 and 100.");
        }
        Validatable.requireAmount("Penalty amount", penaltyAmount, false);
        BigDecimal expected = calculate(baseAmount, penaltyRate);
        if (expected.compareTo(penaltyAmount) != 0) {
            throw new InvalidTaxCalculationException("Penalty amount " + penaltyAmount.toPlainString()
                    + " does not equal " + baseAmount.toPlainString() + " x " + penaltyRate.toPlainString()
                    + " / 100 = " + expected.toPlainString() + ".");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- PENALTY ----------------");
        Validatable.printField("Penalty ID", penaltyId);
        Validatable.printField("Obligation", obligation);
        Validatable.printField("Penalty type", penaltyType);
        Validatable.printField("Base amount", baseAmount);
        Validatable.printField("Penalty rate (%)", penaltyRate);
        Validatable.printField("Penalty amount", penaltyAmount);
    }

    @Override
    public String getSummary() {
        return String.format("PENALTY     | %-10s | obl %s | %s | base %s x %s%% = %s",
                penaltyId, obligation.getId(), penaltyType, baseAmount.toPlainString(),
                penaltyRate.toPlainString(), penaltyAmount.toPlainString());
    }

    public TaxObligation getObligation() {
        return obligation;
    }

    public String getPenaltyType() {
        return penaltyType;
    }

    public BigDecimal getBaseAmount() {
        return baseAmount;
    }

    public BigDecimal getPenaltyRate() {
        return penaltyRate;
    }

    public BigDecimal getPenaltyAmount() {
        return penaltyAmount;
    }
}
