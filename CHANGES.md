# What changed (and why)

## 1. Bugs fixed

| # | Problem in the original | Cause | Fix |
|---|-------------------------|-------|-----|
| 1 | **Payments were undone.** A shipment marked "Paid" went back to "Processed", and revenue showed $0. | Payment status was saved only in `shipments.txt`. The next database reload rewrote that file from MySQL. | MySQL is the only data source. Paying sets the shipment to Paid in the database. Amount paid and payment date come from the `payments` table through a JOIN. |
| 2 | Driver/clerk "In Transit" and "Delivered" updates were lost. | `DriverDashboardPanel` and `ClerkTrackShipmentPanel` saved only to the file. | Every status change goes through `ShipmentController` to the database. |
| 3 | Invoice amount differed between screens. | Two pricing formulas: `PaymentController.quote()` and `Shipment.getCost()`. | One formula (`PaymentController.quote`). `getCost()` was removed. |
| 4 | Editing a driver or clerk reset their password to the default. | Edit forms built a new object with `"driver123"` / `"clerk123"`. | DAOs have `updateDetails` (no password) and a separate `updatePassword`. |
| 5 | A driver could only ever get one shipment. | After the first assignment their status became "On Route", which made them "unavailable". The package list was never saved. | A driver's packages are counted from the shipment table. Capacity is checked against real data, and "On Route" is only a display label. |
| 6 | Some screens showed stale data. | Several `ShipmentController` instances, each with its own list. | One shared instance of each controller, created by the main frame. |
| 7 | Clerk email/phone vanished after restart. | `clerks` table had no such columns. | Columns added automatically by `SchemaManager`. |
| 8 | Manager password change was lost on restart. | Managers existed only in memory. | New `managers` table. |
| 9 | Logo didn't show outside Eclipse. | Loaded from the file path `src/image/...`. | Loaded from the classpath. |
| 10 | Each logout opened a new server socket and never closed it. | Socket created in `LoginPanel`'s constructor. | `SmartShipClient` keeps one connection, reconnects if needed and closes it on exit. |
| 11 | The server could send the same (old) user object twice. | `ObjectOutputStream` caches sent objects. | `out.reset()` after each login reply. |
| 12 | The window could freeze while logging in. | Login (network + database) ran on the Swing thread. | Runs in a `SwingWorker`. |

## 2. Security

* **Passwords are hashed** with PBKDF2-HMAC-SHA256, a random salt and 65,536 iterations (`util/PasswordUtil`).
  Old plain-text passwords still work and are upgraded to a hash automatically at the next login.
* Default staff/driver passwords must be changed at first login.
* Suspended customers and inactive clerks can't log in.
* Paying an invoice twice is impossible (`UPDATE … WHERE status='Unpaid'`). Store credit
  can't go negative (`UPDATE … WHERE credit_balance >= ?`).
* Card numbers are never stored, only "Card ending 1234".
* CSV backups never contain passwords.

## 3. New features (the "coming soon" items)

* **Online payment.** Customers pay invoices by card or store credit, and the receipt pops up.
* **Store credit (Manage Credit).** Top up by card, see the balance and history, pay with credit.
  Clerks can also take store credit at the counter.
* **Support tickets.** Customers open tickets and add follow-ups. Clerks and managers reply and close them.
* **Customer Accounts (clerk).** Search customers, see their activity, suspend or re-activate them, and issue a temporary password.
* **Pre-alerts.** Customers announce incoming online orders, and clerks mark them Arrived or Collected.
* **Authorized pickup.** Customers list up to 5 people who may collect for them. Clerks see this list at dispatch.
* **Pickup branch** is saved to the database (it used to be thrown away).
* **Manager Settings.** Change password, one-click CSV backup, server/database status, pricing table.
* **Reports.** Revenue by period, zone and service type, plus CSV export.
* **Operations Overview.** Bar chart of shipments per stage and a load bar for each driver.
* **Driver on/off duty** switch; off-duty drivers get no new assignments.
* **Live price quote** while a customer creates a shipment.
* **Cancel shipment** (customer, clerk or manager) before it is paid. The invoice is voided.
* **Print / save** any invoice or receipt.

## 4. Code structure

* Every screen is still its own panel file in `view/panel`, as the brief requires.
* Shared look-and-feel code moved to `view/util`. `DashboardShell` replaced about 200 copied lines in each
  of the three dashboards, and `UI` provides the buttons, tables, forms and headers.
* All input rules live in one place (`util/Validators`), so sign-up, profile and staff forms agree.
* The shipment life cycle lives in one place (`model/ShipmentStatus`).
* Controller methods return `null` on success or an error message, which the screen shows to the user.
* DAOs use three small helpers in `Database` (`query`, `update`, `insert`) instead of repeating JDBC boilerplate.

## 5. Portal redesign

Every role now uses a web-portal style layout:

* **App shell** (`view/AppShell`): white sidebar with the logo, an account card (e.g. *Your shipping account SSJ-50712*),
  a menu with icons where the current page is a filled green pill, and *Contact support* / *Sign out* at the bottom.
  The top bar shows a breadcrumb (*Customer portal / Overview*) and an avatar menu.
  The back buttons on each page are gone because the sidebar is always there.
* **Overview pages** for customers, clerks and managers: greeting banner, stat cards, quick-action cards and a short list.
  Customers can also follow a recent shipment on an icon stepper.
* **Customer pages:** My packages (status tabs, live search, date chips, package rows with icons and invoice links,
  and a package-details pop-up), My invoices (info banner, counted filter chips, Pay now), Support (two-panel conversations),
  a new **Shipping rates** calculator with a cost breakdown, a **Pre-alerts** page, and Account settings
  (summary card plus tabbed sections).
* **Components:** pill buttons with icons, filter chips, search boxes, info banners, empty states,
  two-line table cells with icons, and status pills. The icons are drawn with Java 2D (`view/util/Icons`), so no image files are needed.

## 6. Polish pass

- **Fonts:** headings use Segoe UI Semibold instead of the heavy Windows bold; the whole type scale is a little smaller and set in one place (`Theme.SCALE`). Custom-drawn text uses Windows ClearType smoothing so it matches normal labels.
- **Dropdowns:** every dropdown is now a white rounded box with a chevron, the same height as text fields (`FlatComboBoxUI`, installed app-wide).
- **Text fields:** rounded corners, roomier padding, green outline when focused, grey fill when read-only.
- **Scrollbars:** thin rounded scrollbars instead of the grey Windows ones (`FlatScrollBarUI`).
- **Filter rows:** filters have small captions above them ("STATUS", "ZONE") and line up with the search box and button (`UI.toolbar`, `UI.filter`).
- **Account settings:** the whole page scrolls, so nothing is cut off. The pickup-branch dropdown says "Choose a pickup branch" until one is saved.
- **Who can collect?** now lists the recipient named on the package first (no account needed), then the account holder, then the customer's authorized people, with a photo-ID reminder.

## 7. New palette, dark mode, crisp outlines

- **Palette:** slate greys with a burnt-orange "Ember" accent replace the green. All colours live in `Theme`; no panel hard-codes a colour any more. Other ready-made accents (blue, indigo, midnight, teal, plum) can be chosen by changing `Theme.PALETTE`.
- **Light / dark mode:** sun / moon button in the top bar of every page. The choice is remembered between runs (Java Preferences).
- **Cut-off boxes fixed:** outlines are now drawn half a pixel inside each box (`Theme.strokeRound`). Before, Windows display scaling (125% / 150%) clipped the left and top edge, so boxes looked cut off.

## 8. Forgot password (one-time code)

- **Login screen → "Forgot password?"** Customers enter their TRN or e-mail, choose **e-mail** or **text message**, and receive a 6-digit code.
- The code is valid for **5 minutes** and **one use**, with at most **5 wrong tries**. A new code can be requested after 60 seconds, which cancels the old one. Only a hash of the code is stored (`password_resets` table, created automatically).
- A correct code **signs the customer in** and immediately asks for a **new password**. That form can't be skipped, and the new password must differ from the old one.
- Sending: `util/Messenger` speaks SMTP directly (Gmail works with an App Password) and calls Twilio for SMS. No extra jars are needed. Optional settings go in a `smartship.properties` file. With nothing configured, the app runs in **demo mode** and shows the code on screen.
- Staff and drivers still have their passwords reset by a manager, as before.

## 9. Login artwork

- New original illustration on the login screen (`view/util/LoginArt.java`): a night-to-sunset sky, sun setting into the sea, Blue Mountains, a container ship and a dotted delivery route with pins. It is drawn in code, so it is sharp at any size and re-colours itself with the palette.
- The feature list uses drawn check icons. The old "✓" character showed as an empty box on Windows.
- The logo is re-coloured to the current palette automatically (white logo in dark mode).
