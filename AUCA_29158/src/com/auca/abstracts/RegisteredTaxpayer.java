package com.auca.abstracts;

import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Validatable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Level 2 abstract class: a party registered with a TIN. Extends TaxParty.
 * Parent of IndividualTaxpayer and CorporateTaxpayer (hierarchical inheritance). Cannot be instantiated.
 *
 * Documented abstract-class domain extensions: getTaxpayerCategory(), getAnnualTurnover(),
 * getEstablishedDate() and changeStatus(...).
 */
public abstract class RegisteredTaxpayer extends TaxParty {
    private String tin;
    private LocalDate registrationDate;
    private String taxpayerStatus;
    private String district;
    private String sector;
    private String taxOffice;

    protected RegisteredTaxpayer(String partyId, String firstName, String lastName, String email,
                                 String phoneNumber, LocalDate dateOfBirth,
                                 String tin, LocalDate registrationDate, String taxpayerStatus,
                                 String district, String sector, String taxOffice) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth); // constructor chaining
        this.tin = clean(tin);
        this.registrationDate = registrationDate;
        this.taxpayerStatus = taxpayerStatus == null ? null : taxpayerStatus.trim().toUpperCase();
        this.district = clean(district);
        this.sector = clean(sector);
        this.taxOffice = clean(taxOffice);
    }

    /** INDIVIDUAL or CORPORATE. */
    public abstract String getTaxpayerCategory();

    public abstract BigDecimal getAnnualTurnover();

    /** Business start date / incorporation date that must precede registration. */
    public abstract LocalDate getEstablishedDate();

    @Override
    public String getPartyRole() {
        return "REGISTERED TAXPAYER - " + getTaxpayerCategory();
    }

    @Override
    public boolean isActive() {
        return "ACTIVE".equals(taxpayerStatus);
    }

    @Override
    public String getDisplayName() {
        return super.getDisplayName() + " (TIN " + tin + ")";
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validatable.requirePattern("TIN", tin, "\\d{9}", "must be exactly 9 digits.");
        Validatable.requireNotFuture("Registration date", registrationDate);
        Validatable.requireBefore("Date of birth", getDateOfBirth(), "registration date", registrationDate);
        Validatable.requireOneOf("Taxpayer status", taxpayerStatus, "ACTIVE", "SUSPENDED", "DEREGISTERED");
        Validatable.requireText("District", district, 2, 60);
        Validatable.requireText("Sector", sector, 2, 60);
        Validatable.requireText("Tax office", taxOffice, 2, 60);
    }

    /** Allowed: ACTIVE <-> SUSPENDED, ACTIVE/SUSPENDED -> DEREGISTERED. DEREGISTERED is final. */
    public void changeStatus(String newStatus) throws InvalidStatusTransitionException {
        String target = newStatus == null ? "" : newStatus.trim().toUpperCase();
        if (!target.equals("ACTIVE") && !target.equals("SUSPENDED") && !target.equals("DEREGISTERED")) {
            throw new InvalidStatusTransitionException("Unknown taxpayer status '" + newStatus + "'.");
        }
        if (target.equals(taxpayerStatus)) {
            throw new InvalidStatusTransitionException("Taxpayer is already " + target + ".");
        }
        if ("DEREGISTERED".equals(taxpayerStatus)) {
            throw new InvalidStatusTransitionException("A DEREGISTERED taxpayer cannot change to " + target + ".");
        }
        this.taxpayerStatus = target;
    }

    @Override
    public void printDetails() {
        super.printDetails();
        printField("TIN", tin);
        printField("Registration date", registrationDate);
        printField("Taxpayer status", taxpayerStatus);
        printField("District", district);
        printField("Sector", sector);
        printField("Tax office", taxOffice);
    }

    public String getTin() {
        return tin;
    }

    public LocalDate getRegistrationDate() {
        return registrationDate;
    }

    public String getTaxpayerStatus() {
        return taxpayerStatus;
    }

    public String getDistrict() {
        return district;
    }

    public String getSector() {
        return sector;
    }

    public String getTaxOffice() {
        return taxOffice;
    }
}
