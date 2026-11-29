# SmartShip Jamaica

A shipping management system built in Java Swing with a MySQL database. It has four types of users: customers, clerks, managers and drivers. Customers book packages and pay invoices, clerks process them at the warehouse, managers oversee everything, and drivers deliver.

## Requirements

- JDK 21
- VS Code with the Extension Pack for Java
- USBWebserver (MySQL on port 3307, user `root`, password `usbw`)

The MySQL connector is already in the `lib` folder.

## Running it

1. Start USBWebserver.
2. Open the `Smartship` folder in VS Code.
3. In the Run and Debug panel, start **1. SmartShip Server**, then **2. SmartShip App**. You can also use **Run Server + App** to start both.

The database and tables are created automatically the first time it runs. The server is optional. If it isn't running, the app connects to the database directly.

To close everything, exit the app first, then stop the server, then stop USBWebserver.

## Logins

| Role     | Username             | Password      |
|----------|----------------------|---------------|
| Clerk    | `admin`              | `admin@123`   |
| Manager  | `manager`            | `manager123`  |
| Driver   | licence #, e.g. `1234AB` | `driver123` |
| Customer | TRN                  | set at sign-up |

Managers and drivers are asked to change the default password on first login.

For card payments use `4242 4242 4242 4242` with any future expiry date and any CVV. Payments are simulated.

## How a package moves

Pending → Received → Processing → Processed (invoiced) → Paid → Ready for Pickup → In Transit → Delivered

A shipment can be cancelled any time before it is paid.

## Forgot password

Customers can reset their password from the login screen using a 6-digit code that lasts 5 minutes. No email or SMS service is set up, so the code is shown on screen.

## Project layout

- `model` – data classes (Customer, Shipment, Payment, etc.)
- `controller` – the business rules
- `storage` – database access, one class per table
- `network` – the login server and client
- `util` – password hashing, input validation, formatting
- `view` – the main window, with one file per screen in `view/panel`
- USBWebserver v8.6 – download it from this repo's [Releases](https://github.com/Shanaldo/SmartShip.com/releases) page, unzip it anywhere and run `usbwebserver.exe`. It uses MySQL on port 3307 (user `root`, password `usbw`).

