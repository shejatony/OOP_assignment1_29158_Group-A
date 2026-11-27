package com.auca.individualtaxpayer;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Validatable;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: a natural person registered for tax. TaxParty -> RegisteredTaxpayer -> IndividualTaxpayer. */
public class IndividualTaxpayer extends RegisteredTaxpayer {
    private String nationalId;
    private String occupation;
    private String businessName;
    private LocalDate businessStartDate;
    private BigDecimal annualTurnover;
    private boolean resident;

    public IndividualTaxpayer(String partyId, String firstName, String lastName, String email,
                              String phoneNumber, LocalDate dateOfBirth,
                              String tin, LocalDate registrationDate, String taxpayerStatus,
                              String district, String sector, String taxOffice,
                              String nationalId, String occupation, String businessName,
                              LocalDate businessStartDate, BigDecimal annualTurnover, boolean resident) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth,
                tin, registrationDate, taxpayerStatus, district, sector, taxOffice); // constructor chaining
        this.nationalId = clean(nationalId);
        this.occupation = clean(occupation);
        this.businessName = clean(businessName);
        this.businessStartDate = businessStartDate;
        this.annualTurnover = annualTurnover;
        this.resident = resident;
    }

    @Override
    public String getTaxpayerCategory() {
        return "INDIVIDUAL";
    }

    @Override
    public BigDecimal getAnnualTurnover() {
        return annualTurnover;
    }

    @Override
    public LocalDate getEstablishedDate() {
        return businessStartDate;
    }

    @Override
    public String getDisplayName() {
        return super.getDisplayName() + " t/a " + businessName;
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validatable.requirePattern("National ID", nationalId, "\\d{16}", "must be exactly 16 digits.");
        Validatable.requireText("Occupation", occupation, 2, 60);
        Validatable.requireText("Business name", businessName, 2, 60);
        Validatable.requireNotFuture("Business start date", businessStartDate);
        Validatable.requireBefore("Date of birth", getDateOfBirth(), "business start date", businessStartDate);
        Validatable.requireBefore("Business start date", businessStartDate, "registration date", getRegistrationDate());
        Validatable.requireAmount("Annual turnover", annualTurnover, false);
    }

    @Override
    public void printDetails() {
        super.printDetails();
        printField("National ID", nationalId);
        printField("Occupation", occupation);
        printField("Business name", businessName);
        printField("Business start date", businessStartDate);
        printField("Annual turnover", annualTurnover);
        printField("Resident", resident);
    }

    @Override
    public String getSummary() {
        return String.format("INDIVIDUAL  | %-10s | TIN %s | %s %s | NID %s | %s | %s",
                getId(), getTin(), getFirstName(), getLastName(), nationalId, businessName, getTaxpayerStatus());
    }

    public String getNationalId() {
        return nationalId;
    }

    public String getOccupation() {
        return occupation;
    }

    public String getBusinessName() {
        return businessName;
    }

    public LocalDate getBusinessStartDate() {
        return businessStartDate;
    }

    public boolean isResident() {
        return resident;
    }
}
