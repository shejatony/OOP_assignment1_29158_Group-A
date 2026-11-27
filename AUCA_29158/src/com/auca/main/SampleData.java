package com.auca.main;

import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxtype.TaxType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Optional starter records (only when started with --sample) so the demonstration is faster.
 * Every record is fully validated and saved through the normal DataStore add methods.
 * All values are fictional.
 */
final class SampleData {
    private SampleData() {
    }

    static void load() {
        try {
            add(new IndividualTaxpayer("IND-001", "Aline", "Uwase", "aline.uwase@example.com", "+250788111222",
                    LocalDate.of(1992, 4, 10), "123456789", LocalDate.of(2022, 1, 10), "ACTIVE",
                    "Gasabo", "Remera", "Kigali Main Office", "1199280012345678", "Trader", "Aline Boutique",
                    LocalDate.of(2018, 6, 1), new BigDecimal("15000000.00"), true));
            add(new CorporateTaxpayer("CORP-001", "Eric", "Mugisha", "eric@acme.rw", "0788333444",
                    LocalDate.of(1985, 9, 20), "987654321", LocalDate.of(2021, 3, 15), "ACTIVE",
                    "Kicukiro", "Niboye", "Kigali Main Office", "RDB-2019-0457", "ACME Trading Ltd",
                    LocalDate.of(2019, 2, 1), "Wholesale", "Eric Mugisha", new BigDecimal("250000000.00")));
            add(new RevenueOfficer("OFF-001", "Grace", "Ineza", "grace.ineza@tams.example", "0788555666",
                    LocalDate.of(1988, 1, 5), "STF-100", "Refunds", "SUPERVISOR",
                    LocalDate.of(2015, 7, 1), new BigDecimal("5000000.00"), true));
            add(new RevenueOfficer("OFF-002", "Jean", "Habimana", "jean.habimana@tams.example", "0788777888",
                    LocalDate.of(1990, 3, 3), "STF-200", "Refunds", "ASSESSOR",
                    LocalDate.of(2019, 9, 1), new BigDecimal("5000000.00"), false));
            add(new RevenueOfficer("OFF-003", "Claire", "Mukamana", "claire@tams.example", "0788999000",
                    LocalDate.of(1995, 11, 11), "STF-300", "Audit", "AUDITOR",
                    LocalDate.of(2021, 2, 1), new BigDecimal("1000.00"), true));
            add(new TaxType("TT-VAT", "VAT", "Value Added Tax (fictional)", new BigDecimal("18.00"), "MONTHLY", true));
            add(new TaxType("TT-CIT", "CIT", "Corporate Income Tax (fictional)", new BigDecimal("30.00"), "ANNUAL", true));
            System.out.println("[sample] Loaded: 1 individual (TIN 123456789), 1 corporate (TIN 987654321),");
            System.out.println("[sample] officers STF-100 (active, limit 5,000,000), STF-200 (INACTIVE), STF-300 (limit 1,000),");
            System.out.println("[sample] tax types VAT 18% and CIT 30%.");
        } catch (Exception e) {
            System.out.println("[sample] Could not load sample data: " + ConsoleIO.describe(e));
        }
    }

    private static void add(Object record) throws Exception {
        if (record instanceof IndividualTaxpayer) {
            ((IndividualTaxpayer) record).validate();
            DataStore.addIndividual((IndividualTaxpayer) record);
        } else if (record instanceof CorporateTaxpayer) {
            ((CorporateTaxpayer) record).validate();
            DataStore.addCorporate((CorporateTaxpayer) record);
        } else if (record instanceof RevenueOfficer) {
            ((RevenueOfficer) record).validate();
            DataStore.addOfficer((RevenueOfficer) record);
        } else if (record instanceof TaxType) {
            ((TaxType) record).validate();
            DataStore.addTaxType((TaxType) record);
        }
    }
}
