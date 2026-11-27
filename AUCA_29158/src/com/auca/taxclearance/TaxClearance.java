package com.auca.taxclearance;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.PrerequisiteMissingException;
import com.auca.exceptions.UnauthorizedApprovalException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.revenueofficer.RevenueOfficer;

import java.time.LocalDate;

/** Concrete class: a tax clearance request. Status PENDING -> APPROVED or REJECTED (decided by an officer). */
public class TaxClearance implements Identifiable, Validatable {
    private String clearanceId;
    private RegisteredTaxpayer taxpayer;
    private LocalDate requestDate;
    private LocalDate expiryDate;
    private String status;
    private RevenueOfficer approvedBy;

    public TaxClearance(String clearanceId, RegisteredTaxpayer taxpayer, LocalDate requestDate,
                        LocalDate expiryDate, String status, RevenueOfficer approvedBy) {
        this.clearanceId = clearanceId == null ? null : clearanceId.trim();
        this.taxpayer = taxpayer;
        this.requestDate = requestDate;
        this.expiryDate = expiryDate;
        this.status = status;
        this.approvedBy = approvedBy;
    }

    /**
     * Domain extension: decide the request. blockingReason comes from the cross-record check
     * (null = eligible). Nothing changes if a check fails.
     */
    public void decide(boolean approve, RevenueOfficer officer, String blockingReason)
            throws InvalidStatusTransitionException, UnauthorizedApprovalException, PrerequisiteMissingException {
        String target = approve ? "APPROVED" : "REJECTED";
        if (!"PENDING".equals(status)) {
            throw new InvalidStatusTransitionException("Clearance " + clearanceId + " is " + status + "; cannot move to " + target + ".");
        }
        if (officer == null || !officer.isActive()) {
            throw new UnauthorizedApprovalException("Only an ACTIVE revenue officer can decide a clearance.");
        }
        if (approve && blockingReason != null) {
            throw new PrerequisiteMissingException("Clearance cannot be APPROVED: " + blockingReason);
        }
        this.status = target;
        this.approvedBy = officer;
    }

    @Override
    public String getId() {
        return clearanceId;
    }

    @Override
    public String getDisplayName() {
        return "Clearance " + clearanceId + " (" + status + ")";
    }

    /** Active = approved and not yet expired. */
    @Override
    public boolean isActive() {
        return "APPROVED".equals(status) && !LocalDate.now().isAfter(expiryDate);
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Clearance ID", clearanceId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requireNotNull("Taxpayer", taxpayer);
        Validatable.requireNotFuture("Request date", requestDate);
        Validatable.requireNotNull("Expiry date", expiryDate);
        if (!expiryDate.isAfter(requestDate)) {
            throw new ValidationException("Expiry date (" + expiryDate + ") must be after request date (" + requestDate + ").");
        }
        Validatable.requireOneOf("Clearance status", status, "PENDING", "APPROVED", "REJECTED");
        if ("APPROVED".equals(status) && approvedBy == null) {
            throw new ValidationException("An APPROVED clearance must store the approving officer.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- TAX CLEARANCE ----------------");
        Validatable.printField("Clearance ID", clearanceId);
        Validatable.printField("Taxpayer", taxpayer);
        Validatable.printField("Request date", requestDate);
        Validatable.printField("Expiry date", expiryDate);
        Validatable.printField("Status", status);
        Validatable.printField("Approved/decided by", approvedBy);
    }

    @Override
    public String getSummary() {
        return String.format("CLEARANCE   | %-10s | TIN %s | %s -> %s | %s%s",
                clearanceId, taxpayer.getTin(), requestDate, expiryDate, status,
                approvedBy == null ? "" : " by " + approvedBy.getStaffNumber());
    }

    public RegisteredTaxpayer getTaxpayer() {
        return taxpayer;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public String getStatus() {
        return status;
    }

    public RevenueOfficer getApprovedBy() {
        return approvedBy;
    }
}
