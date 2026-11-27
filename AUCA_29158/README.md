# TAMS – Tax Administration Management System (Java OOP practical)

Console application. Teaching simulation only: all rates, deadlines and amounts are **illustrative, not official tax law**.

## How to run (Java 8 or newer)

From inside this `AUCA_ID` folder:

**Windows (cmd / PowerShell)**
```
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp out com.auca.main.Main
```

**macOS / Linux**
```
javac -d out $(find src -name "*.java")
java -cp out com.auca.main.Main
```

Optional: `java -cp out com.auca.main.Main --sample` pre-loads a few fictional records to speed up the demo:
taxpayers TIN `123456789` (individual) and `987654321` (corporate), officers `STF-100` (active, limit 5,000,000),
`STF-200` (INACTIVE), `STF-300` (limit 1,000), and tax types `VAT` 18% and `CIT` 30%.

In IntelliJ: open the folder, mark `src` as *Sources Root*, run `com.auca.main.Main`.

## Package structure

| Package | Contents |
|---|---|
| `com.auca.interfaces` | `Identifiable`, `Validatable` (2 interfaces) |
| `com.auca.abstracts` | `TaxParty` (implements both), `RegisteredTaxpayer` extends TaxParty (2 abstract classes) |
| `com.auca.individualtaxpayer` … `com.auca.taxclearance` | the 11 concrete classes, each in its own lowercase package |
| `com.auca.exceptions` | the 9 custom exceptions |
| `com.auca.main` | `Main` (menu) + application helpers: `ConsoleIO` (single shared Scanner), `Checks` (field checks), `Form` (4-step smart form), `DataStore` (arrays only), `PartyFlows`, `TaxFlows`, `ReportFlows`, `SampleData` |

Inheritance: `TaxParty → RegisteredTaxpayer → IndividualTaxpayer / CorporateTaxpayer` (two abstract levels + hierarchical), `TaxParty → RevenueOfficer`.
The other 8 concrete classes implement both interfaces directly. Every class declares its own 6 private fields; constructors chain with `super(...)`.

Exception hierarchy: `InvalidTaxPeriodException`, `InvalidTaxCalculationException` and `InvalidStatusTransitionException` extend `ValidationException` (so `validate()` can throw them). The others extend `Exception`.

Documented domain extensions (public business methods beyond the interfaces): `getPartyRole()` (TaxParty), `getTaxpayerCategory()`, `getAnnualTurnover()`, `getEstablishedDate()`, `changeStatus()` (RegisteredTaxpayer), `TaxType.calculateTax()`, `TaxObligation.overlaps()`, `TaxDeclaration.getExpectedTax()/isLateFiling()/transitionTo()/reopen()`, `TaxAssessment.getTotal()/transitionTo()`, `Penalty.calculate()`, `RevenueOfficer.checkCanApprove()`, `TaxRefund.approve()/reject()`, `TaxClearance.decide()`.

## Business rules (where they live)

- Expected tax = taxable × rate / 100, HALF_UP, 2 dp; declared tax must match within 0.01 → `TaxDeclaration.validate()`
- Period start ≤ end, due date ≥ end → `TaxObligation.validate()`; overlap check → `DataStore.findOverlap()`
- One active declaration per obligation; late filing sets status LATE (filing date never changed)
- Assessment total = assessed + adjustment ≥ 0; DRAFT → CONFIRMED / CANCELLED
- Balance = assessment total + penalties − payments → `DataStore.balance()`; payment ≤ balance, unique reference
- Late-filing penalty = base × 5% (illustrative) → unique per obligation + type
- Refund needs a verified overpayment; officer must be active and within the approval limit
- Clearance APPROVED only if active, nothing overdue/unpaid, nothing unresolved → `DataStore.clearanceBlocker()`
- Nothing is stored until SAVE succeeds, so CANCEL never leaves partial records or changed balances/statuses.

## Form navigation

At any field: type `BACK` (previous step) or `CANCEL` (discard). Press Enter to keep the value already shown in `{ }`.
Step 4 review: `[1] SAVE  [2] EDIT FIELD  [3] BACK  [0] CANCEL`. If an ID you type does not exist, the form offers
**Register prerequisite now**; after saving it, you return to the same form with your values kept.

## Demonstration script (acceptance tests)

Start with `--sample`. Today's date in the examples is assumed to be late November 2026; adjust the dates if needed.

1. **Invalid / duplicate TIN**: option 1, type TIN `12345` (rejected) then `111222333` (accepted). Option 2, type TIN `123456789` → rejected as duplicate, then `CANCEL`.
2. **Impossible period**: option 5: `OBL-1`, `123456789`, `VAT`, start `2026-10-01`, end `2026-09-30`, due `2026-11-15` → InvalidTaxPeriodException in step 3 → EDIT field 5 to `2026-10-31` → SAVE.
3. **Wrong tax + late filing**: option 6: `DEC-1`, `OBL-1`, filing `2026-11-20` (after due date), taxable `100000`, declared `15000` → InvalidTaxCalculationException → EDIT field 5 to `18000` → SAVE (status LATE).
   Option 6 again with `OBL-1` → rejected (second active declaration).
4. **Penalty**: option 13: `PEN-1`, `OBL-1`, `LATE_FILING`, keep rate 5 → 900.00.
5. **Assess + confirm**: option 7: `ASM-1`, `DEC-1`, Enter (keeps 18000), adjustment `0`, date `2026-11-21` → SAVE. Option 8: `ASM-1` → 1 CONFIRM. Balance 18,900.
6. **Partial payments**: option 12: `PAY-1`, `ASM-1`, `REF-0001`, `10000`. Then `PAY-2` with reference `REF-0001` (duplicate, rejected) and amount `50000` (OverpaymentException) → correct to `8900`.
7. **Clearance with balance**: do 15 → 1 (request `CL-1`) and 15 → 2 (approve with `STF-100`) *before* step 6's second payment → PrerequisiteMissingException. After paying off the balance, approve again → APPROVED.
8. **Refund**: 14 → 1 on `ASM-1` → "No verified overpayment". Option 17 → 5, adjustment `-2000` → overpayment 2000. 14 → 1 request `RF-1` for 2000. 14 → 2 with `STF-200` (inactive) and `STF-300` (limit too low) → UnauthorizedApprovalException; `STF-100` → APPROVED.
9. **Cancel midway**: start option 12, type `CANCEL` at any field → option 19 shows the same balance as before.
10. Options 16, 17, 18, 19, 20 and 21 for search, update, statement, balances, reports and polymorphism.
