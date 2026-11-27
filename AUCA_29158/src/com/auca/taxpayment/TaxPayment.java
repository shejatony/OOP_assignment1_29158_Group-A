package com.auca.taxpayment;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.taxassessment.TaxAssessment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: a (confirmed) payment against a CONFIRMED assessment. Partial payments are allowed. */
public class TaxPayment implements Identifiable, Validatable {
    private String paymentId;
    private TaxAssessment assessment;
    private String paymentReference;
    private BigDecimal amount;
    private LocalDate paymentDate;
    private String paymentMethod;

    public TaxPayment(String paymentId, TaxAssessment assessment, String paymentReference,
                      BigDecimal amount, LocalDate paymentDate, String paymentMethod) {
        this.paymentId = paymentId == null ? null : paymentId.trim();
        this.assessment = assessment;
        this.paymentReference = paymentReference == null ? null : paymentReference.trim().toUpperCase();
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod == null ? null : paymentMethod.trim().toUpperCase();
    }

    @Override
    public String getId() {
        return paymentId;
    }

    @Override
    public String getDisplayName() {
        return "Payment " + paymentReference + " of " + amount.toPlainString();
    }

    /** Saved payments are confirmed payments. */
    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    public void validate() throws ValidationException {
        Validatable.requirePattern("Payment ID", paymentId, "[A-Za-z0-9-]{2,30}", "must be 2-30 letters, digits or hyphens.");
        Validatable.requireNotNull("Assessment", assessment);
        Validatable.requirePattern("Payment reference", paymentReference, "[A-Z0-9-]{4,30}", "must be 4-30 letters, digits or hyphens.");
        Validatable.requireAmount("Payment amount", amount, false);
        if (amount.signum() <= 0) {
            throw new ValidationException("Payment amount must be greater than zero.");
        }
        Validatable.requireNotFuture("Payment date", paymentDate);
        if (paymentDate.isBefore(assessment.getAssessmentDate())) {
            throw new ValidationException("Payment date cannot be before the assessment date (" + assessment.getAssessmentDate() + ").");
        }
        Validatable.requireOneOf("Payment method", paymentMethod, "CASH", "BANK_TRANSFER", "MOBILE_MONEY", "CARD");
    }

    @Override
    public void printDetails() {
        System.out.println("---------------- TAX PAYMENT ----------------");
        Validatable.printField("Payment ID", paymentId);
        Validatable.printField("Assessment", assessment);
        Validatable.printField("Payment reference", paymentReference);
        Validatable.printField("Amount", amount);
        Validatable.printField("Payment date", paymentDate);
        Validatable.printField("Payment method", paymentMethod);
    }

    @Override
    public String getSummary() {
        return String.format("PAYMENT     | %-10s | asmt %s | ref %s | %s | %s | %s",
                paymentId, assessment.getId(), paymentReference, amount.toPlainString(), paymentDate, paymentMethod);
    }

    public TaxAssessment getAssessment() {
        return assessment;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }
}
