package com.auca.revenueofficer;

import com.auca.abstracts.TaxParty;
import com.auca.exceptions.UnauthorizedApprovalException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Validatable;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: staff member who approves refunds and clearances. TaxParty -> RevenueOfficer. */
public class RevenueOfficer extends TaxParty {
    private String staffNumber;
    private String department;
    private String role;
    private LocalDate hireDate;
    private BigDecimal approvalLimit;
    private boolean active;

    public RevenueOfficer(String partyId, String firstName, String lastName, String email,
                          String phoneNumber, LocalDate dateOfBirth,
                          String staffNumber, String department, String role,
                          LocalDate hireDate, BigDecimal approvalLimit, boolean active) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth); // constructor chaining
        this.staffNumber = clean(staffNumber);
        this.department = clean(department);
        this.role = role == null ? null : role.trim().toUpperCase();
        this.hireDate = hireDate;
        this.approvalLimit = approvalLimit;
        this.active = active;
    }

    @Override
    public String getPartyRole() {
        return "REVENUE OFFICER - " + role;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public String getDisplayName() {
        return "Officer " + super.getDisplayName() + " [" + staffNumber + "]";
    }

    /** Domain extension: throws if this officer may not approve the given amount. */
    public void checkCanApprove(BigDecimal amount, String what) throws UnauthorizedApprovalException {
        if (!active) {
            throw new UnauthorizedApprovalException("Officer " + staffNumber + " is INACTIVE and cannot approve " + what + ".");
        }
        if (amount != null && amount.compareTo(approvalLimit) > 0) {
            throw new UnauthorizedApprovalException("Officer " + staffNumber + " approval limit is "
                    + approvalLimit.toPlainString() + " but " + what + " is " + amount.toPlainString() + ".");
        }
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validatable.requirePattern("Staff number", staffNumber, "[A-Z0-9-]{3,20}", "must be 3-20 UPPERCASE letters, digits or hyphens.");
        Validatable.requireText("Department", department, 2, 60);
        Validatable.requireOneOf("Role", role, "ASSESSOR", "AUDITOR", "SUPERVISOR", "COMMISSIONER");
        Validatable.requireNotFuture("Hire date", hireDate);
        Validatable.requireBefore("Date of birth", getDateOfBirth(), "hire date", hireDate);
        Validatable.requireAmount("Approval limit", approvalLimit, false);
    }

    @Override
    public void printDetails() {
        super.printDetails();
        printField("Staff number", staffNumber);
        printField("Department", department);
        printField("Role", role);
        printField("Hire date", hireDate);
        printField("Approval limit", approvalLimit);
        printField("Active", active);
    }

    @Override
    public String getSummary() {
        return String.format("OFFICER     | %-10s | Staff %s | %s %s | %s | limit %s | %s",
                getId(), staffNumber, getFirstName(), getLastName(), role,
                approvalLimit.toPlainString(), active ? "ACTIVE" : "INACTIVE");
    }

    public String getStaffNumber() {
        return staffNumber;
    }

    public String getDepartment() {
        return department;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role == null ? null : role.trim().toUpperCase();
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public BigDecimal getApprovalLimit() {
        return approvalLimit;
    }

    public void setApprovalLimit(BigDecimal approvalLimit) {
        this.approvalLimit = approvalLimit;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
