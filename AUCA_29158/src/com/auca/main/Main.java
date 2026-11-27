package com.auca.main;

/**
 * Tax Administration Management System (TAMS) - console application.
 * Teaching simulation: all rates, deadlines and amounts are illustrative, NOT official tax law.
 *
 * Run:  java -cp out com.auca.main.Main            (empty system)
 *       java -cp out com.auca.main.Main --sample   (pre-loads a few sample records for the demo)
 */
public class Main {

    public static void main(String[] args) {
        if (args.length > 0 && "--sample".equalsIgnoreCase(args[0])) {
            SampleData.load();
        }
        System.out.println("Tax Administration Management System (TAMS) - teaching simulation, figures are illustrative only.");
        boolean running = true;
        while (running) {
            printMenu();
            String input = ConsoleIO.readLine("Select option: ");
            int option;
            try {
                option = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("  ! '" + input + "' is not a menu number. Choose 0-21.");
                continue;
            }
            try {
                running = dispatch(option);
            } catch (RuntimeException e) {
                // Workflow boundary: recover and show the menu again, never a stack trace.
                System.out.println("  ! Operation stopped safely: " + ConsoleIO.describe(e));
            }
        }
        System.out.println("Goodbye. (Data is kept in memory only.)");
    }

    private static boolean dispatch(int option) {
        switch (option) {
            case 1: PartyFlows.registerIndividual(); break;
            case 2: PartyFlows.registerCorporate(); break;
            case 3: PartyFlows.registerOfficer(); break;
            case 4: TaxFlows.registerTaxType(); break;
            case 5: TaxFlows.createObligation(); break;
            case 6: TaxFlows.fileDeclaration(); break;
            case 7: TaxFlows.assessDeclaration(); break;
            case 8: TaxFlows.confirmAssessment(); break;
            case 9: ReportFlows.viewAll(); break;
            case 10: ReportFlows.declarationHistory(); break;
            case 11: ReportFlows.assessmentHistory(); break;
            case 12: TaxFlows.recordPayment(); break;
            case 13: TaxFlows.recordPenalty(); break;
            case 14: TaxFlows.refundMenu(); break;
            case 15: TaxFlows.clearanceMenu(); break;
            case 16: ReportFlows.search(); break;
            case 17: ReportFlows.update(); break;
            case 18: ReportFlows.statement(); break;
            case 19: ReportFlows.outstandingBalances(); break;
            case 20: ReportFlows.reports(); break;
            case 21: ReportFlows.polymorphism(); break;
            case 0: return false;
            default: System.out.println("  ! Unknown option " + option + ". Choose 0-21.");
        }
        return true;
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("================ TAX ADMINISTRATION MANAGEMENT ================");
        System.out.println(" 1 Register Individual Taxpayer      12 Record Tax Payment");
        System.out.println(" 2 Register Corporate Taxpayer       13 Calculate / Record Penalty");
        System.out.println(" 3 Register Revenue Officer          14 Request / Approve Refund");
        System.out.println(" 4 Register Tax Type                 15 Request / Issue Tax Clearance");
        System.out.println(" 5 Create Tax Obligation             16 Search Record by ID / TIN");
        System.out.println(" 6 File Tax Declaration              17 Update Eligible Record");
        System.out.println(" 7 Assess Declaration                18 View Taxpayer Statement");
        System.out.println(" 8 Confirm Assessment                19 View Outstanding Balances");
        System.out.println(" 9 View All Records                  20 View Tax Reports");
        System.out.println("10 View Declaration History          21 Demonstrate Polymorphism");
        System.out.println("11 View Assessment History            0 Exit");
    }
}
