package com.auca.taxtype;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Concrete class: a (fictional) tax with its rate and filing frequency. */
public class TaxType implements Identifiable, Validatable {
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private String taxTypeId;
    private String taxCode;
    private String taxName;
    private BigDecimal rate;
    private String filingFrequency;
    private boolean active;

    public TaxType(String taxTypeId, String taxCode, String taxName, BigDecimal rate,
                   String filingFrequency, boolean active) {
        this.taxTypeId = taxTypeId == null ? null : taxTypeId.trim();
        this.taxCode = taxCode == null ? null : taxCode.trim().toUpperCase();
        this.taxName = taxName == null ? null : taxName.trim();
        this.rate = rate;
        this.filingFrequency = filingFrequency == null ? null : filingFrequency.trim().toUpperCase();
        this.active = active;
    }

    /** Domain extension: expected tax = taxableAmount x rate / 100, HALF_UP to 2 decimals. */
    public BigDecimal calculateTax(BigDecimal taxableAmount) {
        return taxableAmount.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getId() {
        return taxTypeId;
    }

    @Override
    public String getDisplayName() {
        return taxCode + " - " + taxName + " (" + rate.toPlainString() + "%)";
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Tax type ID", taxTypeId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requirePattern("Tax code", taxCode, "[A-Z0-9_]{2,10}", "must be 2-10 UPPERCASE letters, digits or _.");
        Validatable.requireText("Tax name", taxName, 2, 60);
        Validatable.requireAmount("Rate", rate, false);
        if (rate.compareTo(HUNDRED) > 0) {
            throw new ValidationException("Rate must be between 0 and 100 inclusive.");
        }
        Validatable.requireOneOf("Filing frequency", filingFrequency, "MONTHLY", "QUARTERLY", "ANNUAL");
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- TAX TYPE ----------------");
        Validatable.printField("Tax type ID", taxTypeId);
        Validatable.printField("Tax code", taxCode);
        Validatable.printField("Tax name", taxName);
        Validatable.printField("Rate (%)", rate);
        Validatable.printField("Filing frequency", filingFrequency);
        Validatable.printField("Active", active);
    }

    @Override
    public String getSummary() {
        return String.format("TAX TYPE    | %-10s | %s | %s | %s%% | %s | %s",
                taxTypeId, taxCode, taxName, rate.toPlainString(), filingFrequency, active ? "ACTIVE" : "INACTIVE");
    }

    public String getTaxCode() {
        return taxCode;
    }

    public String getTaxName() {
        return taxName;
    }

    public void setTaxName(String taxName) {
        this.taxName = taxName == null ? null : taxName.trim();
    }

    public BigDecimal getRate() {
        return rate;
    }

    public String getFilingFrequency() {
        return filingFrequency;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
