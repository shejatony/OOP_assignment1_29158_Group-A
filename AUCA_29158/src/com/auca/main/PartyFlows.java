package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.revenueofficer.RevenueOfficer;

import static com.auca.main.Checks.all;
import static com.auca.main.Checks.choice;
import static com.auca.main.Checks.email;
import static com.auca.main.Checks.money;
import static com.auca.main.Checks.pastDate;
import static com.auca.main.Checks.pattern;
import static com.auca.main.Checks.phone;
import static com.auca.main.Checks.text;
import static com.auca.main.Checks.yesNo;
import static com.auca.main.ConsoleIO.parseDate;
import static com.auca.main.ConsoleIO.parseMoney;
import static com.auca.main.ConsoleIO.parseYesNo;

/** Menu options 1, 2 and 3: register individual taxpayer, corporate taxpayer and revenue officer. */
public final class PartyFlows {
    private PartyFlows() {
    }

    // ---------------------------------------------------------------- shared field groups
    /** Fields 01-06: inherited TaxParty attributes. */
    private static void addPartyFields(Form f, String nameOwner, String dobLabel) {
        f.field("Party ID", "String, unique, 4-30 letters/digits/-",
                all(pattern("[A-Za-z0-9-]{4,30}", "Must be 4-30 letters, digits or hyphens (no spaces)."),
                        v -> DataStore.idExists(v) ? "ID '" + v + "' is already used by another record." : null));
        f.field(nameOwner + "first name", "String, 2-60", text(2, 60));
        f.field(nameOwner + "last name", "String, 2-60", text(2, 60));
        f.field("Email", "String, valid email, max 120", email());
        f.field("Phone", "String, 10-15 digits, optional +", phone());
        f.field(dobLabel, "LocalDate, YYYY-MM-DD, past", pastDate());
    }

    /** Fields 07-12: inherited RegisteredTaxpayer attributes. */
    private static void addTaxpayerFields(Form f) {
        f.field("TIN", "String, exactly 9 digits, unique",
                all(pattern("\\d{9}", "TIN must be exactly 9 digits (you typed a value of a different length or with letters)."),
                        v -> DataStore.tinExists(v) ? "TIN " + v + " is already registered to another taxpayer." : null));
        f.field("Registration date", "LocalDate, YYYY-MM-DD, not future", pastDate());
        f.field("Taxpayer status", "String, ACTIVE / SUSPENDED", choice("ACTIVE", "SUSPENDED"));
        f.field("District", "String, 2-60", text(2, 60));
        f.field("Sector", "String, 2-60", text(2, 60));
        f.field("Tax office", "String, 2-60", text(2, 60));
    }

    // ---------------------------------------------------------------- 1. individual
    public static RegisteredTaxpayer registerIndividual() {
        final Form f = new Form("REGISTER INDIVIDUAL TAXPAYER");
        addPartyFields(f, "", "Date of birth");
        f.step(0, "PERSONAL DETAILS (TaxParty)", 0, 6);
        addTaxpayerFields(f);
        f.step(1, "REGISTRATION DETAILS (RegisteredTaxpayer)", 6, 12);
        f.field("National ID", "String, exactly 16 digits, unique",
                all(pattern("\\d{16}", "National ID must be exactly 16 digits."),
                        v -> DataStore.nationalIdExists(v) ? "National ID " + v + " is already registered." : null));
        f.field("Occupation", "String, 2-60", text(2, 60));
        f.field("Business name", "String, 2-60", text(2, 60));
        f.field("Business start date", "LocalDate, YYYY-MM-DD, before reg.", pastDate());
        f.field("Annual turnover", "BigDecimal, 0-999999999999.99", money(false, false));
        f.field("Resident", "boolean, YES / NO", yesNo());
        f.step(2, "INDIVIDUAL DETAILS + VALIDATION", 12, 18);
        f.calculation(() -> {
            buildIndividual(f).validate();
            return "  Dates in order: birth < business start < registration.";
        });
        final RegisteredTaxpayer[] saved = new RegisteredTaxpayer[1];
        f.run(() -> {
            IndividualTaxpayer t = buildIndividual(f);
            t.validate();
            DataStore.addIndividual(t);
            saved[0] = t;
            return "Individual taxpayer " + t.getDisplayName() + " registered.";
        });
        return saved[0];
    }

    private static IndividualTaxpayer buildIndividual(Form f) {
        return new IndividualTaxpayer(f.get(0), f.get(1), f.get(2), f.get(3), f.get(4), parseDate(f.get(5)),
                f.get(6), parseDate(f.get(7)), f.upper(8), f.get(9), f.get(10), f.get(11),
                f.get(12), f.get(13), f.get(14), parseDate(f.get(15)), parseMoney(f.get(16)), parseYesNo(f.get(17)));
    }

    // ---------------------------------------------------------------- 2. corporate
    public static RegisteredTaxpayer registerCorporate() {
        final Form f = new Form("REGISTER CORPORATE TAXPAYER");
        addPartyFields(f, "Contact ", "Contact date of birth");
        f.step(0, "CONTACT PERSON (TaxParty)", 0, 6);
        addTaxpayerFields(f);
        f.step(1, "REGISTRATION DETAILS (RegisteredTaxpayer)", 6, 12);
        f.field("Company registration no", "String, 5-30 A-Z 0-9 -, unique",
                all(pattern("[A-Z0-9-]{5,30}", "Must be 5-30 UPPERCASE letters, digits or hyphens."),
                        v -> DataStore.companyNoExists(v) ? "Company number " + v + " already exists." : null));
        f.field("Legal name", "String, 3-120", text(3, 120));
        f.field("Incorporation date", "LocalDate, YYYY-MM-DD, before reg.", pastDate());
        f.field("Business sector", "String, 2-60", text(2, 60));
        f.field("Authorized representative", "String, 2-60", text(2, 60));
        f.field("Annual turnover", "BigDecimal, 0-999999999999.99", money(false, false));
        f.step(2, "COMPANY DETAILS + VALIDATION", 12, 18);
        f.calculation(() -> {
            buildCorporate(f).validate();
            return "  Incorporation date is before registration date.";
        });
        final RegisteredTaxpayer[] saved = new RegisteredTaxpayer[1];
        f.run(() -> {
            CorporateTaxpayer t = buildCorporate(f);
            t.validate();
            DataStore.addCorporate(t);
            saved[0] = t;
            return "Corporate taxpayer " + t.getDisplayName() + " registered.";
        });
        return saved[0];
    }

    private static CorporateTaxpayer buildCorporate(Form f) {
        return new CorporateTaxpayer(f.get(0), f.get(1), f.get(2), f.get(3), f.get(4), parseDate(f.get(5)),
                f.get(6), parseDate(f.get(7)), f.upper(8), f.get(9), f.get(10), f.get(11),
                f.get(12), f.get(13), parseDate(f.get(14)), f.get(15), f.get(16), parseMoney(f.get(17)));
    }

    /** Used as the "Register prerequisite now" action for any form that needs a taxpayer. */
    public static void registerAnyTaxpayer() {
        int type = ConsoleIO.readOption("  Taxpayer type: [1] Individual  [2] Corporate : ", 1, 2);
        if (type == 1) {
            registerIndividual();
        } else {
            registerCorporate();
        }
    }

    // ---------------------------------------------------------------- 3. officer
    public static void registerOfficer() {
        final Form f = new Form("REGISTER REVENUE OFFICER");
        addPartyFields(f, "", "Date of birth");
        f.step(0, "PERSONAL DETAILS (TaxParty)", 0, 6);
        f.field("Staff number", "String, 3-20 A-Z 0-9 -, unique",
                all(pattern("[A-Z0-9-]{3,20}", "Must be 3-20 UPPERCASE letters, digits or hyphens."),
                        v -> DataStore.staffNumberExists(v) ? "Staff number " + v + " already exists." : null));
        f.field("Department", "String, 2-60", text(2, 60));
        f.field("Role", "ASSESSOR/AUDITOR/SUPERVISOR/COMMISSIONER",
                choice("ASSESSOR", "AUDITOR", "SUPERVISOR", "COMMISSIONER"));
        f.field("Hire date", "LocalDate, YYYY-MM-DD, not future", pastDate());
        f.step(1, "EMPLOYMENT DETAILS", 6, 10);
        f.field("Approval limit", "BigDecimal, 0-999999999999.99", money(false, false));
        f.field("Active", "boolean, YES / NO", yesNo());
        f.step(2, "APPROVAL AUTHORITY + VALIDATION", 10, 12);
        f.calculation(() -> {
            RevenueOfficer o = buildOfficer(f);
            o.validate();
            return "  Officer may approve refunds up to " + ConsoleIO.money(o.getApprovalLimit())
                    + (o.isActive() ? "." : " (but is INACTIVE, so cannot approve anything).");
        });
        f.run(() -> {
            RevenueOfficer o = buildOfficer(f);
            o.validate();
            DataStore.addOfficer(o);
            return o.getDisplayName() + " registered.";
        });
    }

    private static RevenueOfficer buildOfficer(Form f) {
        return new RevenueOfficer(f.get(0), f.get(1), f.get(2), f.get(3), f.get(4), parseDate(f.get(5)),
                f.get(6), f.get(7), f.upper(8), parseDate(f.get(9)), parseMoney(f.get(10)), parseYesNo(f.get(11)));
    }
}
