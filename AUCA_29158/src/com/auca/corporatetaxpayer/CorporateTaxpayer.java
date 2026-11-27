package com.auca.corporatetaxpayer;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Validatable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Concrete class: a company registered for tax. TaxParty -> RegisteredTaxpayer -> CorporateTaxpayer.
 * Inherited first/last name, email, phone and date of birth belong to the company's contact person.
 */
public class CorporateTaxpayer extends RegisteredTaxpayer {
    private String companyRegistrationNo;
    private String legalName;
    private LocalDate incorporationDate;
    private String businessSector;
    private String authorizedRepresentative;
    private BigDecimal annualTurnover;

    public CorporateTaxpayer(String partyId, String firstName, String lastName, String email,
                             String phoneNumber, LocalDate dateOfBirth,
                             String tin, LocalDate registrationDate, String taxpayerStatus,
                             String district, String sector, String taxOffice,
                             String companyRegistrationNo, String legalName, LocalDate incorporationDate,
                             String businessSector, String authorizedRepresentative, BigDecimal annualTurnover) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth,
                tin, registrationDate, taxpayerStatus, district, sector, taxOffice); // constructor chaining
        this.companyRegistrationNo = clean(companyRegistrationNo);
        this.legalName = clean(legalName);
        this.incorporationDate = incorporationDate;
        this.businessSector = clean(businessSector);
        this.authorizedRepresentative = clean(authorizedRepresentative);
        this.annualTurnover = annualTurnover;
    }

    @Override
    public String getTaxpayerCategory() {
        return "CORPORATE";
    }

    @Override
    public BigDecimal getAnnualTurnover() {
        return annualTurnover;
    }

    @Override
    public LocalDate getEstablishedDate() {
        return incorporationDate;
    }

    @Override
    public String getDisplayName() {
        return legalName + " (TIN " + getTin() + ")";
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validatable.requirePattern("Company registration no", companyRegistrationNo, "[A-Z0-9-]{5,30}",
                "must be 5-30 UPPERCASE letters, digits or hyphens.");
        Validatable.requireText("Legal name", legalName, 3, 120);
        Validatable.requireNotFuture("Incorporation date", incorporationDate);
        Validatable.requireBefore("Incorporation date", incorporationDate, "registration date", getRegistrationDate());
        Validatable.requireText("Business sector", businessSector, 2, 60);
        Validatable.requireText("Authorized representative", authorizedRepresentative, 2, 60);
        Validatable.requireAmount("Annual turnover", annualTurnover, false);
    }

    @Override
    public void printDetails() {
        super.printDetails();
        printField("Company registration no", companyRegistrationNo);
        printField("Legal name", legalName);
        printField("Incorporation date", incorporationDate);
        printField("Business sector", businessSector);
        printField("Authorized representative", authorizedRepresentative);
        printField("Annual turnover", annualTurnover);
    }

    @Override
    public String getSummary() {
        return String.format("CORPORATE   | %-10s | TIN %s | %s | Reg %s | %s",
                getId(), getTin(), legalName, companyRegistrationNo, getTaxpayerStatus());
    }

    public String getCompanyRegistrationNo() {
        return companyRegistrationNo;
    }

    public String getLegalName() {
        return legalName;
    }

    public LocalDate getIncorporationDate() {
        return incorporationDate;
    }

    public String getBusinessSector() {
        return businessSector;
    }

    public String getAuthorizedRepresentative() {
        return authorizedRepresentative;
    }
}
