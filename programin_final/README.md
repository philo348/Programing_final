# Harbor • hospital management coursework

Use fictional data only. The main clinic starts empty. The separate demo has invented patients, stock, invoices, appointments and sign-ins.

## Run on Windows x64

1. Extract the entire ZIP to a new folder. Keep Hospital.jar and runtime together. Use a 64-bit JDK 21 on PATH or set JAVA_HOME to the JDK folder.
2. Run Run-Windows.bat. This uses the included Windows JavaFX 21.0.5 modules. You can run the prebuilt app offline. A Java installation is required.
3. Select **Explore the demo clinic**. Click a role button to sign in. First demo creation may take a few seconds. All demo passwords are `demo`. Usernames are `admin`, `desk`, `doctor`, `karim` (second doctor), `pharmacy` and `billing`. Sign out to switch.
4. For a clean start, select **Return to main workspace**. Create an administrator and remember the credentials. Use Staff to create the other accounts. Set up a doctor, add a weekly shift in Working hours, then select the doctor in Staff and toggle access to activate.

## Edit and build

Open the extracted Hospital folder containing pom.xml with File → Open Project in NetBeans. Run Project uses nbactions.xml. Alternatively run `mvn clean compile javafx:run` with JDK 21 and Maven. Maven needs network access on first use. The source root is src and the entry point is gui.Launcher. Avoid adding the same src folder to a second project.

The Windows launcher runs the supplied JAR. To refresh that JAR after editing, use Build-Windows.bat with a JDK on PATH. It compiles sources.txt and runs the two backend checks. Add any new source paths to sources.txt when using the batch build. Maven discovers Java files directly. The Windows modules are unnecessary for a Maven build on Linux or macOS.

## Walkthrough

- **Desk** — Search Patients by name, ID or phone. Relatives can share numbers. Select a row, book with a doctor or choose any eligible doctor and department. Choose a generated opening. Schedule provides day and seven-day ranges, check-in, urgency, cancellation, rescheduling and no-show. Only the appointment date allows check-in.
- **Doctor** — Call next, then select the called patient. Requeue or record a no-show if needed. Otherwise start the consultation, select the in-progress visit and open it. Add each prescription line before completing. Medical history keeps the original prescription.
- **Pharmacy** — Select the sample order and review it. Five units of Sample A were prescribed across two lines. Only three are in stock. Allow partial fill and dispense four units including one of Sample B. Sign out, reopen and add a batch of Sample A under Inventory. Dispense the final two units. Check the log. A fully supplied order cannot be filled again.
- **Billing** — The demo consultation has an invoice with EGP 200 outstanding. Select it to collect all or part of this balance. After dispensing, open Unbilled charges, select a charge, prepare an invoice and choose the items to include. Extra services and discounts are optional. Check the payment history and revenue.
- **Admin** — Review the dashboard, staff, department links, shifts, schedule and date-filtered reports. Department booking searches child specialties. Reports count each appointment under its direct department.

## Data and recovery

Main data is in %USERPROFILE%\\.harbor-clinic\\main\\clinic.zip and demo data is under demo. On other systems the base is the Java user home. To use a different directory, set the JVM property -Dclinic.home=PATH. Each save replaces a full snapshot. Use Refresh after a change in another window. If another session saves first, the app discards the stale edit and reloads. Reapply the action if still needed. A failed save may require re-entering the form.

Close the program before copying clinic.zip for a backup. To restore, close all sessions, back up the current snapshot and put the earlier copy in its place. Demo records retain their original dates. To reseed on another day, close all windows and rename the demo directory to a backup name. The next demo launch creates a separate dataset. No automatic migration of loose files is provided. Only open trusted snapshots made by this build.

## Checks and documentation

BackendReport.pdf explains the changes. BackendChanges.diff compares backend source against Hospital (3)(1).zip. Verification.txt records the packaged JAR checks. IntegrationCheck and RestartCheck use temporary folders. The optional JavaFX checks in checks/Smoke.java and checks/ActionCheck.java require a display or a headless JavaFX platform. Compile them with the JavaFX controls module and Hospital.jar on the classpath. Run gui.Smoke from a disposable directory for screenshots, or gui.ActionCheck for button tests. The included JAR excludes test classes.

The manual's separate academic deliverables such as UML, team contributions and the final course report are outside this backend change report.
