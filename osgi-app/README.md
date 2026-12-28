# Book-My-Bus on OSGi (Apache Karaf): Module 2

Module 2 (Route, Fleet & Trip Scheduling) runs as OSGi bundles on Apache Karaf 4.4, wired with Declarative Services. It has no web front end: you work through the Karaf shell, where the commands are in the `fleet:` scope.

| Bundle | What it holds |
|---|---|
| `bookmybus-api` | Model POJOs, DTOs, exceptions and the service interfaces (`FleetService`, `DatabaseService`, `FeedbackService`, `TripPassengerProvider`). It is the only bundle that exports packages. |
| `bookmybus-persistence` | `DatabaseServiceImpl`: plain JDBC to MySQL 8 (Connector/J is embedded). It is the only bundle that knows the DB credentials. |
| `bookmybus-fleet` | `FleetServiceImpl`: all the Module 2 business rules. It needs `DatabaseService`. `FeedbackService` (Module 5) and `TripPassengerProvider` (Module 3) are optional. |
| `bookmybus-commands` | 45 Karaf shell commands (`fleet:*`) that call `FleetService`. |
| `bookmybus-features` | `features.xml`, which installs everything with one command. |

## Build

You need JDK 17 and Maven 3.8+.

```
cd osgi-app
mvn clean install
```

## Run

1. Start MySQL 8. The `bookmybus` database is created on first use, and the tables are created when the fleet bundle starts.
2. Start Karaf with JDK 17 and the DB password in an environment variable. The DB user defaults to `root`; set `DB_USERNAME` to change it.
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
   $env:DB_PASSWORD = "<your mysql password>"
   C:\Tools\apache-karaf-4.4.14\bin\karaf.bat
   ```
3. In the Karaf console:
   ```
   feature:repo-add mvn:com.bookmybus/bookmybus-features/1.0.0-SNAPSHOT/xml/features
   feature:install bookmybus-module2
   bundle:list | grep -i bookmybus
   scr:list | grep -i bookmybus
   ```
4. Type `fleet:` and press Tab to list the commands. `fleet:<command> --help` shows a command's usage.

Settings are changed through Config Admin, for example:
```
config:edit com.bookmybus.fleet
config:property-set turnaroundBufferMinutes 45
config:update
```
The PIDs are `com.bookmybus.fleet` (turnaroundBufferMinutes, serviceIntervalDays, alertWindowDays, maxGenerationDays) and `com.bookmybus.persistence` (url, user, password).

> Note: Karaf reads options **before** positional arguments, e.g. `fleet:stop-add --km 205 1 Ipoh`, not `fleet:stop-add 1 Ipoh --km 205`.

## Commands

| Area | Commands |
|---|---|
| Routes & stops | `route-add`, `route-update`, `route-list`, `route-show`, `route-delete`, `stop-add`, `stop-remove` |
| Seat layouts | `layout-list`, `layout-add`, `layout-map`, `layout-delete` |
| Buses | `bus-add`, `bus-update`, `bus-list [--type]`, `bus-delete`, `bus-available`, `bus-documents`, `bus-check` |
| Drivers | `driver-add`, `driver-update`, `driver-list`, `driver-delete`, `driver-available`, `driver-schedule`, `driver-check` |
| Trips | `trip-schedule`, `trip-list`, `trip-show`, `trip-search`, `trip-assign`, `trip-delay`, `trip-cancel`, `trip-depart`, `trip-complete`, `trip-seatmap`, `trips-at-risk` |
| Timetables | `timetable-add`, `timetable-list`, `timetable-generate`, `timetable-deactivate`, `timetable-delete` |
| Maintenance & alerts | `maintenance-start`, `maintenance-complete`, `maintenance-history`, `fleet-alerts` |

Dates take `yyyy-MM-dd`, `today`, `tomorrow` or `+N`. Date-times take `"yyyy-MM-dd HH:mm"`. Days take `MON,WED,FRI`, `MON-FRI`, `DAILY`, `WEEKDAYS` or `WEEKENDS`.

## Demo

On an empty `bookmybus` database, run:
```
source file:/C:/path/to/osgi-app/demo/module2-demo.gosh
```
The script creates a route with a stop, two buses, two drivers and a trip. It then shows:
- a rejected time clash
- a timetable generated with dates skipped because a bus's road tax expired
- maintenance flagging a trip at risk, and that trip being reassigned
- a delay and a cancellation
- fleet alerts and a compliance check

## How Module 2 links to the other modules

- **Module 5 (FeedbackService):** delay and cancel notices go to `FeedbackService.notify(...)` after the transaction commits. If the Module 5 bundle is not installed, the notices are logged as `[SIMULATED NOTIFICATION]`.
- **Module 3 (TripPassengerProvider):** supplies the passengers booked on a trip. When it is missing, the affected passenger list is empty.

Both are optional, dynamic references, so Module 2 runs alone, and other bundles can be installed or removed while Karaf is running.
