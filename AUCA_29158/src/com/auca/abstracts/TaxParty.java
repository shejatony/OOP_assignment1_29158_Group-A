package com.auca.abstracts;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;

import java.time.LocalDate;

/**
 * Level 1 abstract class: any person/party known to the tax administration.
 * Implements both interfaces. Cannot be instantiated.
 *
 * Documented abstract-class domain extension: getPartyRole() (role-specific, overridden by subclasses).
 */
public abstract class TaxParty implements Identifiable, Validatable {
    private String partyId;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private LocalDate dateOfBirth;

    protected TaxParty(String partyId, String firstName, String lastName, String email,
                       String phoneNumber, LocalDate dateOfBirth) {
        this.partyId = clean(partyId);
        this.firstName = clean(firstName);
        this.lastName = clean(lastName);
        this.email = clean(email);
        this.phoneNumber = clean(phoneNumber);
        this.dateOfBirth = dateOfBirth;
    }

    protected static String clean(String value) {
        return value == null ? null : value.trim();
    }

    /** Role-specific method: every concrete party describes its role differently. */
    public abstract String getPartyRole();

    @Override
    public String getId() {
        return partyId;
    }

    @Override
    public String getDisplayName() {
        return firstName + " " + lastName;
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Party ID", partyId, "[A-Za-z0-9-]{4,30}", "must be 4-30 letters, digits or hyphens.");
        Validatable.requireText("First name", firstName, 2, 60);
        Validatable.requireText("Last name", lastName, 2, 60);
        if (email == null || email.length() > 120 || !email.matches(EMAIL_PATTERN)) {
            throw new ValidationException("Email must be a valid address of at most 120 characters.");
        }
        Validatable.requirePattern("Phone number", phoneNumber, PHONE_PATTERN, "must be 10-15 digits with an optional leading +.");
        Validatable.requireNotFuture("Date of birth", dateOfBirth);
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- " + getPartyRole() + " ----------------");
        printField("Party ID", partyId);
        printField("First name", firstName);
        printField("Last name", lastName);
        printField("Email", email);
        printField("Phone number", phoneNumber);
        printField("Date of birth", dateOfBirth);
    }

    /** Helper used by all subclasses to print one labelled value. */
    protected static void printField(String label, Object value) {
        Validatable.printField(label, value);
    }

    public String getPartyId() {
        return partyId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = clean(firstName);
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = clean(lastName);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = clean(email);
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = clean(phoneNumber);
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }
}
