package com.auca.taxrefund;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.OverpaymentException;
import com.auca.exceptions.UnauthorizedApprovalException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: a refund request for a verified overpayment. Status PENDING -> APPROVED or REJECTED. */
public class TaxRefund implements Identifiable, Validatable {
    private String refundId;
    private RegisteredTaxpayer taxpayer;
    private TaxAssessment assessment;
    private BigDecimal requestedAmount;
    private LocalDate requestDate;
    private String status;
    // additional fields (allowed by the brief) to store the decision
    private RevenueOfficer decidedBy;
    private LocalDate decisionDate;

    public TaxRefund(String refundId, RegisteredTaxpayer taxpayer, TaxAssessment assessment,
                     BigDecimal requestedAmount, LocalDate requestDate, String status) {
        this.refundId = refundId == null ? null : refundId.trim();
        this.taxpayer = taxpayer;
        this.assessment = assessment;
        this.requestedAmount = requestedAmount;
        this.requestDate = requestDate;
        this.status = status;
    }

    /**
     * Domain extension: approve after checking the officer and the verified overpayment.
     * Nothing changes if any check fails.
     */
    public void approve(RevenueOfficer officer, BigDecimal verifiedOverpayment)
            throws InvalidStatusTransitionException, UnauthorizedApprovalException, OverpaymentException {
        requirePending("APPROVED");
        if (officer == null) {
            throw new UnauthorizedApprovalException("An approving officer is required.");
        }
        officer.checkCanApprove(requestedAmount, "refund " + refundId);
        if (verifiedOverpayment == null || requestedAmount.compareTo(verifiedOverpayment) > 0) {
            throw new OverpaymentException("Refund " + requestedAmount.toPlainString() + " exceeds the verified overpayment "
                    + (verifiedOverpayment == null ? "0.00" : verifiedOverpayment.toPlainString()) + ".");
        }
        this.status = "APPROVED";
        this.decidedBy = officer;
        this.decisionDate = LocalDate.now();
    }

    public void reject(RevenueOfficer officer) throws InvalidStatusTransitionException, UnauthorizedApprovalException {
        requirePending("REJECTED");
        if (officer == null || !officer.isActive()) {
            throw new UnauthorizedApprovalException("Only an ACTIVE officer can reject a refund.");
        }
        this.status = "REJECTED";
        this.decidedBy = officer;
        this.decisionDate = LocalDate.now();
    }

    private void requirePending(String target) throws InvalidStatusTransitionException {
        if (!"PENDING".equals(status)) {
            throw new InvalidStatusTransitionException("Refund " + refundId + " is " + status + "; cannot move to " + target + ".");
        }
    }

    @Override
    public String getId() {
        return refundId;
    }

    @Override
    public String getDisplayName() {
        return "Refund " + refundId + " of " + requestedAmount.toPlainString() + " (" + status + ")";
    }

    @Override
    public boolean isActive() {
        return "PENDING".equals(status);
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Refund ID", refundId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requireNotNull("Taxpayer", taxpayer);
        Validatable.requireNotNull("Assessment", assessment);
        if (assessment.getTaxpayer() != taxpayer) {
            throw new ValidationException("Assessment " + assessment.getId() + " does not belong to taxpayer " + taxpayer.getTin() + ".");
        }
        Validatable.requireAmount("Requested amount", requestedAmount, false);
        if (requestedAmount.signum() <= 0) {
            throw new ValidationException("Requested amount must be greater than zero.");
        }
        Validatable.requireNotFuture("Request date", requestDate);
        Validatable.requireOneOf("Refund status", status, "PENDING", "APPROVED", "REJECTED");
        if ("APPROVED".equals(status) && decidedBy == null) {
            throw new ValidationException("An APPROVED refund must store the approving officer.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- TAX REFUND ----------------");
        Validatable.printField("Refund ID", refundId);
        Validatable.printField("Taxpayer", taxpayer);
        Validatable.printField("Assessment", assessment);
        Validatable.printField("Requested amount", requestedAmount);
        Validatable.printField("Request date", requestDate);
        Validatable.printField("Status", status);
        Validatable.printField("Decided by", decidedBy);
        Validatable.printField("Decision date", decisionDate);
    }

    @Override
    public String getSummary() {
        return String.format("REFUND      | %-10s | TIN %s | asmt %s | %s | %s | %s%s",
                refundId, taxpayer.getTin(), assessment.getId(), requestedAmount.toPlainString(), requestDate, status,
                decidedBy == null ? "" : " by " + decidedBy.getStaffNumber());
    }

    public RegisteredTaxpayer getTaxpayer() {
        return taxpayer;
    }

    public TaxAssessment getAssessment() {
        return assessment;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public String getStatus() {
        return status;
    }

    public RevenueOfficer getDecidedBy() {
        return decidedBy;
    }
}
