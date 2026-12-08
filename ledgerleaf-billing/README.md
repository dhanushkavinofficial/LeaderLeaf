# Ledgerleaf Billing

An offline Java 21 billing studio for creating itemized INR invoices. A forest-green Swing workspace pairs the invoice editor with a live summary. The billing engine runs inside the desktop application. The only runtime dependency is Java with desktop support.

**Suggested repository name** `ledgerleaf-billing`  
**GitHub description** Offline Java Swing billing software with live totals, invoice discounts, configurable tax and printable local receipts.  
**Topics** java, swing, desktop-application, invoicing, billing

## Run on Windows
1. Extract the entire ZIP. Open the folder containing this README.
2. In PowerShell, run `java -version`. Use Java 21 or newer. A Temurin 21 JDK also provides the compiler for development.
3. Double-click `run.bat`, or run `java -jar dist/ledgerleaf.jar` from this folder.

On Linux or macOS, use the same JAR command in a graphical desktop session. If Windows reports that Java is missing, add your JDK's bin folder to PATH and reopen the terminal. An UnsupportedClassVersionError means the launcher is using an older Java installation.

## Create your first invoice
1. Enter your business and customer names.
2. Enter an item, whole-number quantity and INR unit price. Click **Add item** or press Enter in the price field. To correct a row, select it, remove it and add its replacement.
3. Set the invoice discount and tax percentages. Click **Issue invoice** to save the receipt and lock the invoice in the app.
4. Use **Invoice archive** to open a saved HTML receipt in your default browser. Use the browser's Print command to print or select its PDF destination.
5. Click **New invoice** for the next customer. The business name carries forward for the session.

Try three units at ₹19.99, a 10% discount and 5% tax. The subtotal is ₹59.97, discount ₹6.00, tax ₹2.70 and invoice total ₹56.67.

## Storage and calculation rules
Final receipts live in the current user's home folder under `Ledgerleaf/invoices/`. Each filename contains the local date and a UUID. Copy this folder to back up your receipts. Drafts exist in memory until issued. Receipts are ordinary HTML files readable outside the app. They contain customer details and should stay outside the public repository.

The engine uses BigDecimal, sums quantity × unit price across lines, rounds the invoice discount to paise using HALF_UP, then applies and rounds tax on the discounted subtotal. Prices are tax-exclusive. The operator supplies one discount rate and one tax rate per invoice. This release supports INR and whole-unit quantities. Statutory GST invoice fields, payment tracking and inventory management are outside its scope.

## Source layout
| Location | Responsibility |
| --- | --- |
| src/ledgerleaf/App.java | Swing editor, draft state, actions and archive navigation |
| src/ledgerleaf/Billing.java | Input bounds, line items and decimal calculations |
| src/ledgerleaf/Archive.java | Escaped self-contained HTML receipts and local file writes |
| tests/ledgerleaf/BillingTest.java | Standalone billing and archive regression checks |
| dist/ledgerleaf.jar | Ready-to-run desktop application |
| .github/workflows/build.yml | Compile, test and package on GitHub Actions |

## Develop and test
In IntelliJ IDEA, open the extracted folder, select JDK 21 as the project SDK, mark `src` as Sources Root and run `ledgerleaf.App.main`. Standard Java 21 language level is sufficient.

On Windows, run `build.bat` after changing source. Then run these commands from the project directory:
```powershell
javac --release 21 -cp build -d test-build tests/ledgerleaf/BillingTest.java
java -cp "build;test-build" ledgerleaf.BillingTest
```
On Linux or macOS, the exact compile, test and package commands are in the workflow file.

## Publish on GitHub
Create an empty repository named `ledgerleaf-billing` on your GitHub account. From the extracted directory containing this README, substitute your username and run:
```bash
git init
git add .
git commit -m "Add Ledgerleaf desktop billing studio"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/ledgerleaf-billing.git
git push -u origin main
```
The included workflow builds and tests the code on push. Download the built JAR from the completed workflow run under **Actions**. For a public download, create a release tagged `v1.0.0` and attach the project ZIP or JAR. Users launch the downloaded app on their own computer.
