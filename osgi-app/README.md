# Book-My-Bus on OSGi (Apache Karaf)

This is the OSGi version of Book-My-Bus. Each module is one OSGi bundle running on Apache Karaf 4.4, and the bundles are wired together with Declarative Services (`@Component` / `@Reference`). There is no web front end: every module is used through Karaf shell commands.

- **Stack:** JDK 17, Maven 3.8+, Apache Karaf 4.4 (Felix SCR), plain JDBC, MySQL 8 (database `bookmybus`).
- **Separate from Spring Boot:** the Spring Boot app in `springboot-app/` uses its own database (`masaidb`). The two apps don't share data.

## Bundles

| Bundle | Owner | Status | What it holds |
|---|---|---|---|
| `bookmybus-api` | **shared** | in use | Models, DTOs, exceptions and every service interface. It is the only bundle that exports packages. |
| `bookmybus-persistence` | **shared** | done | `DatabaseServiceImpl`: plain JDBC to MySQL 8 (Connector/J is embedded). It is the only bundle that knows the DB credentials. |
| `bookmybus-user` | Module 1 | to do | `UserServiceImpl` |
| `bookmybus-fleet` | Module 2 | done | `FleetServiceImpl`: routes, fleet and trip scheduling ([details below](#module-2-route-fleet--trip-scheduling)) |
| `bookmybus-booking` | Module 3 | to do | `BookingServiceImpl`, which also implements `TripPassengerProvider` |
| `bookmybus-payment` | Module 4 | to do | `PaymentServiceImpl` |
| `bookmybus-feedback` | Module 5 | done | `FeedbackServiceImpl`: reviews, notifications, complaints, driver scores and dashboard ([details below](#module-5-feedback-notifications--operations-analytics)) |
| `bookmybus-commands` | **shared** | in use | The Karaf shell commands, with one package and one command scope per module |
| `bookmybus-features` | **shared** | in use | `features.xml`: one Karaf feature per module |

## Folder structure when every module is done

```
osgi-app/
├── pom.xml                         parent pom: lists every bundle as a <module>
├── README.md
├── demo/                           one demo script per module (moduleN-demo.gosh)
├── bookmybus-api/                  SHARED
│   └── src/main/java/com/bookmybus/api/
│       ├── model/                  e.g. Route, Bus, Trip, User, Booking, Payment, Feedback
│       ├── dto/
│       ├── exception/
│       └── service/
│           ├── DatabaseService.java
│           ├── UserService.java            Module 1
│           ├── FleetService.java           Module 2
│           ├── TripPassengerProvider.java  defined by Module 2, implemented by Module 3
│           ├── BookingService.java         Module 3
│           ├── PaymentService.java         Module 4
│           └── FeedbackService.java        Module 5
├── bookmybus-persistence/          SHARED
├── bookmybus-user/                 Module 1
├── bookmybus-fleet/                Module 2
├── bookmybus-booking/              Module 3
├── bookmybus-payment/              Module 4
├── bookmybus-feedback/             Module 5
├── bookmybus-commands/             SHARED
│   └── src/main/java/com/bookmybus/commands/
│       ├── user/      user:*
│       ├── fleet/     fleet:*
│       ├── booking/   booking:*
│       ├── payment/   payment:*
│       └── feedback/  feedback:*
└── bookmybus-features/             SHARED: src/main/feature/features.xml
```

## Rules for working together

`bookmybus-api`, the parent `pom.xml`, `bookmybus-commands` and `features.xml` are shared by everyone:

- **Add only your own files**, plus your own `<module>` line in the parent `pom.xml` and your own feature in `features.xml`.
- **Don't change other people's interfaces without telling them.** Every bundle compiles against `bookmybus-api`, so changing someone else's interface or model can break their bundle.
- **Keep the database credentials in `bookmybus-persistence`.** Every other bundle gets connections through `DatabaseService`, never with a URL or password of its own.
- **Use your own table names** and create them when your bundle starts (see `bookmybus-fleet/.../internal/Schema.java`). Don't alter other modules' tables.
- **Never commit the MySQL password.** Pass it in the `DB_PASSWORD` environment variable.

## Adding your module

Copy the pattern of `bookmybus-fleet`:

1. **Interface.** Put `<Name>Service.java` in `bookmybus-api/.../service/`, and your models, DTOs and exceptions in the matching packages.
2. **Bundle.** Create `bookmybus-<name>/` with a `pom.xml` copied from `bookmybus-fleet/pom.xml`; change the artifactId, name and `Private-Package`. Then add `<module>bookmybus-<name></module>` to the parent `pom.xml`.
3. **Implementation.** Write `<Name>ServiceImpl` with:
   ```java
   @Component(service = <Name>Service.class, immediate = true)
   public class <Name>ServiceImpl implements <Name>Service {
       @Reference
       private DatabaseService db;
       ...
   }
   ```
   Use `PreparedStatement`s for every query. Add a `@Reference` to any other module's service you call; make it `cardinality = OPTIONAL` if your module should still work without it.
4. **Commands.** Put your commands in `bookmybus-commands/.../commands/<name>/`. Use `@Command(scope = "<name>", name = "...")` and `@Service`, and get your service with `@Reference`. See `commands/fleet/FleetCommand.java` for the base class pattern.
   > Karaf registers the commands bundle only when *every* required `@Reference` in it can be found. Because all modules share this bundle, install the whole system (`feature:install bookmybus-all`) to use everyone's commands, or each module's commands will wait for the other modules' services.
5. **Feature.** Add a feature to `bookmybus-features/src/main/feature/features.xml` that lists your bundle, then add it to the `bookmybus-all` feature.
6. **Tests and demo.** Add unit tests (see `FleetServiceImplTest`, which uses H2 in MySQL mode) and a `demo/<module>-demo.gosh` script.

## Build

You need JDK 17 and Maven 3.8+.

```powershell
cd osgi-app
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
mvn clean install
```

This builds every bundle, runs the tests and installs the jars into your local Maven repository, which is where Karaf loads them from.

## Run

1. Start MySQL 8. The `bookmybus` database is created on first use, and each bundle creates its tables when it starts.
2. Start Karaf from PowerShell with JDK 17 and the DB password. The DB user defaults to `root`; set `DB_USERNAME` to change it.
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
   $env:DB_PASSWORD = "<your mysql password>"
   C:\Tools\apache-karaf-4.4.14\bin\karaf.bat
   ```
3. In the Karaf console (`karaf@root()>`), add the feature repository and install a module:
   ```
   feature:repo-add mvn:com.bookmybus/bookmybus-features/1.0.0-SNAPSHOT/xml/features
   feature:install bookmybus-module2
   bundle:list | grep -i bookmybus
   scr:list | grep -i bookmybus
   ```
   Karaf remembers installed features, so you only do this once.
4. Type a scope such as `fleet:` and press Tab to list its commands. `<scope>:<command> --help` shows a command's usage.

Useful Karaf commands:

| Command | What it does |
|---|---|
| `bundle:update com.bookmybus.<name>` | Loads a bundle you rebuilt, without restarting Karaf |
| `log:display` | Shows the log; add `\| grep <text>` to filter |
| `source file:/C:/.../osgi-app/demo/<file>.gosh` | Runs a demo script |
| `system:shutdown -f` | Stops Karaf (or press Ctrl+D) |

Common problems:
- **"Too many arguments":** Karaf reads options **before** positional arguments: `fleet:stop-add --km 205 1 Ipoh`, not `fleet:stop-add 1 Ipoh --km 205`.
- **Typing `$env:...` at the `karaf@root()>` prompt:** those are PowerShell lines. Exit Karaf first.
- **Starting again with an empty database:** stop Karaf, run `DROP DATABASE IF EXISTS bookmybus` in MySQL, then start Karaf again.

---

## Module 2: Route, Fleet & Trip Scheduling

**Owner:** Tan Zec Vone (22056600)
**Bundles:** `bookmybus-fleet` (service), `commands/fleet` (CLI), feature `bookmybus-module2`

`FleetServiceImpl` manages routes and stops, seat layouts, buses, drivers, trips, timetables, maintenance and compliance. It is a Declarative Services component:

- `@Reference DatabaseService` is required: the component only starts once the persistence bundle is up.
- `FeedbackService` (Module 5) and `TripPassengerProvider` (Module 3) are optional, dynamic references, so Module 2 runs on its own and those bundles can be added or removed while Karaf is running.

### Business rules

- **Time clashes:** a bus or driver can't be on two trips at once, and needs a 30-minute turnaround between trips.
- **Compliance:** a bus can't be scheduled if it is retired, its road tax or permit has expired, its service is overdue, or it is in maintenance. A driver can't be scheduled unless they are active and their licence is valid. Overnight trips are checked on every day they cover.
- **Seat layouts:** VIP 2+1 has 27 seats; Standard 2+2 has 44 seats. Both are created on first start.
- **Timetables:** a timetable generates trips for up to 92 days at a time. Any date it can't use is skipped with the reason shown. A duplicate timetable (same route, same time, same days, overlapping dates) is rejected.
- **Maintenance:** a bus can have only one maintenance job at a time. Starting one lists the upcoming trips that now need another bus.
- **Delays and cancellations:** a delay is 1 to 720 minutes and needs a reason; a cancellation needs a reason. Booked passengers are notified after the change is saved.
- **Validation:** Malaysian plate numbers (e.g. `WXY1234`) and phone numbers (e.g. `0123456789`).

### Settings

Change these through Config Admin, for example:
```
config:edit com.bookmybus.fleet
config:property-set turnaroundBufferMinutes 45
config:update
```

| PID | Properties |
|---|---|
| `com.bookmybus.fleet` | `turnaroundBufferMinutes` (30), `serviceIntervalDays` (90), `alertWindowDays` (30), `maxGenerationDays` (92) |
| `com.bookmybus.persistence` | `url`, `user`, `password` |

### Commands (`fleet:` scope)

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

### Demo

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

### What Module 2 provides and needs

| Direction | Interface | Other module | What happens without it |
|---|---|---|---|
| Provides | `FleetService` | Module 3 (looks up and searches trips, reads seats) | n/a |
| Needs (required) | `DatabaseService` | shared persistence | Module 2 does not start |
| Needs (optional) | `FeedbackService.notify(userId, type, msg)` | Module 5 | Delay and cancel notices are logged as `[SIMULATED NOTIFICATION]`; see them with `log:display \| grep SIMULATED` |
| Needs (optional) | `TripPassengerProvider.passengersOf(trip)` | Module 3 | No passengers are listed for a delay or cancellation |

**For Module 3:** implement `TripPassengerProvider` in your booking bundle (`@Component(service = TripPassengerProvider.class)`). When a booking changes a trip's free seats, keep the `available_seats` column of the `trip` table in step.

**For Module 5:** implement `FeedbackService`, keeping the `notify(Long userId, NotificationType type, String msg)` method as it is, and add your other methods.

---

## Module 5: Feedback, Notifications & Operations Analytics

**Owner:** Aqmal Iman Bin Asmadi Yusri (22002569)
**Bundles:** `bookmybus-feedback` (service), `commands/feedback` (CLI), feature `bookmybus-module5`

`FeedbackServiceImpl` is a Declarative Services component:

- `DatabaseService` and `FleetService` (Module 2) are required: Module 5 reads trips and drivers through Module 2, never from its tables.
- `TripPassengerProvider`, `TripBoardingProvider` (both Module 3) and `PaymentSummaryProvider` (Module 4) are optional, dynamic references.

> The commands bundle now needs both `FleetService` and `FeedbackService`, so install `bookmybus-all` (or `bookmybus-module5`, which brings Module 2 with it) instead of `bookmybus-module2` alone.

### Business rules

- **Reviews (UC-25):** only for a trip that has departed, only by a passenger who boarded it, and once per trip. Ratings run from 1 to 10. Only the author can edit.
- **Driver score (UC-26):** 0 to 100 over the last 90 days: 70% average driver rating, 30% trips on time (delayed by 15 minutes at most). If only one of the two is known, it is the whole score. Fewer than 3 reviews makes the score provisional.
- **Replies (UC-27):** replying notifies the author.
- **Complaints (UC-28):** `OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED`; a resolved complaint can go back to `IN_PROGRESS`. Resolving needs a note. Each change notifies the passenger.
- **Notifications (UC-29):** stored per user; email/SMS delivery is simulated in the log (`log:display | grep NOTIFICATION`). A background job sends one reminder per passenger and trip, 24 hours before departure.
- **Dashboard (UC-30):** seats filled leaves out cancelled trips; the cancellation rate is cancelled trips divided by all trips. Exports to CSV or PDF.

### Settings (PID `com.bookmybus.feedback`)

`requireBoardingCheck` (true), `reminderHoursBefore` (24), `reminderCheckMinutes` (15), `scoreWindowDays` (90), `ratingWeightPercent` (70), `onTimeThresholdMinutes` (15), `minimumReviews` (3)

Until Module 3 is installed nobody's boarding can be confirmed, so reviews are refused. For a stand-alone demo, set `requireBoardingCheck` to `false` (the demo script does this and switches it back).

### Commands (`feedback:` scope)

| Use case | Commands |
|---|---|
| UC-25 Submit Feedback | `submit`, `edit`, `list` |
| UC-26 View Driver Performance Score | `driver-score` |
| UC-27 Respond to Feedback | `list --unanswered`, `reply` |
| UC-28 Manage Complaint Ticket | `complaint-lodge`, `complaint-list`, `complaint-show`, `complaint-update` |
| UC-29 View Notification Centre | `notifications`, `notification-read`, `reminders-send` |
| UC-30 View Operations Dashboard | `dashboard`, `report-export` |

### Demo

Run `demo/module2-demo.gosh` on an empty database, then `demo/module5-demo.gosh`.

### What Module 5 needs from other modules

| Interface | Other module | What happens without it |
|---|---|---|
| `TripPassengerProvider.passengersOf(trip)` | Module 3 | No reminders are sent |
| `TripBoardingProvider.hasBoarded(userId, tripId)` | Module 3 | Reviews are refused (see `requireBoardingCheck`) |
| `PaymentSummaryProvider.summarise(from, to)` | Module 4 | The dashboard shows revenue as not available |

**For Module 3:** also call `FeedbackService.notify(userId, NotificationType.BOOKING_CONFIRMED, msg)` when a booking is confirmed.
