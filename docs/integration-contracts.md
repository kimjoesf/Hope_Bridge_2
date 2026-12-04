# HopeBridge Integration Contracts

These contracts define the shared foundation for HopeBridge. You must follow the agreed names, packages, interfaces, method signatures, and database rules in this document. Do not change a shared contract without discussing it with the rest of us first.

The repository currently contains the shared foundation only. It includes the common interfaces, enums, data classes, utilities, database schema, and seed data needed by all modules. Each of you is responsible for implementing your own module services, controllers, views, and design-pattern classes.

## 1. Shared enums and core classes

| File | Used by | Purpose |
|---|---|---|
| `model/core/Role.java` | Core, communication, admin, user factory | ADMIN, DONOR, VOLUNTEER, BENEFICIARY |
| `model/core/SystemModule.java` | User hierarchy, main shell, module settings | The five user-facing business modules that can be enabled/disabled |
| `model/core/CommunicationChannel.java` | Users, communication strategies | EMAIL, SMS, SOCIAL |
| `model/core/LookupType.java` | Lookup service and all modules using lookup values | Identifies the five lookup tables and their physical table names |
| `model/core/LookupItem.java` | Lookup catalog consumers | One lookup row with id, name, description, active flag |
| `model/core/User.java` | Session, communication, admin, user factory | Abstract base user with common account/contact fields |
| `model/core/DonorUser.java` | Factory and main shell | Donor role behavior and visible modules |
| `model/core/VolunteerUser.java` | Factory and main shell | Volunteer role behavior and visible modules |
| `model/core/BeneficiaryUser.java` | Factory and main shell | Beneficiary role behavior and visible modules |
| `model/core/AdminUser.java` | Factory and main shell | Admin role behavior and visible modules |
| `factory/UserFactory.java` | Core/authentication | Creates the correct concrete user object from `Role` |
| `app/Session.java` | Controllers and admin proxy | Holds the currently logged-in user |

## 2. Shared cross-module interfaces

| Interface | Implemented by | Consumed by | Purpose |
|---|---|---|---|
| `NotificationSender` | `CommunicationService` | Donation, event, beneficiary, admin | Send simulated notifications without depending on the communication implementation |
| `UserGateway` | Core user/auth service | Communication, admin | Query users and activate/deactivate accounts without direct SQL against `users` |
| `LookupCatalog` | `LookupService` | Donation, event, volunteer, beneficiary | Read active lookup options and resolve lookup IDs |
| `ModuleSettings` | `ModuleSettingsService` | Main shell, admin | Read/change whether core modules are enabled |
| `EventCatalog` | `EventService` | Volunteer assignment, admin | Read published/recent events and event counts |
| `VolunteerEventQueries` | `VolunteerService` | Event observers, admin | Get active/assigned volunteer IDs and volunteer count |
| `DonationQueries` | `DonationService` | Admin dashboard | Donation count, completed total, recent donations |
| `PaymentAdministration` | `PaymentService` | Admin payment page | Payment list/count/status update |
| `BeneficiaryQueries` | `BeneficiaryService` | Admin dashboard | Beneficiary and aid-distribution counts |

## 3. Shared domain entities and enums

These are shared because a cross-module interface returns or accepts them. They are still owned by their module for business behavior.

| File | Owning module | Shared because |
|---|---|---|
| `model/donation/Donation.java` | Donation module | `DonationQueries` returns donation entities to admin |
| `model/donation/DonationMethod.java` | Donation module | Persisted donation method contract |
| `model/donation/DonationStatus.java` | Donation module | Persisted donation status contract |
| `model/donation/Payment.java` | Donation/payment module | `PaymentAdministration` returns payment entities |
| `model/donation/PaymentProvider.java` | Donation/payment module | Supported payment providers |
| `model/donation/PaymentStatus.java` | Donation/payment module | Admin payment-status updates |
| `model/event/Event.java` | Event module | `EventCatalog` returns events to volunteer/admin modules |
| `model/event/EventLifecycleStatus.java` | Event module | Persisted lifecycle values: DRAFT, PUBLISHED, CANCELLED, COMPLETED |
| `model/event/state/EventState.java` | Event module | Required by `Event` so state behavior can be added without changing the shared entity |

## 4. Shared infrastructure and utilities

| File | Purpose |
|---|---|
| `database/Database.java` | Singleton SQLite connection; initializes schema and seed data |
| `service/core/PasswordUtil.java` | PBKDF2 password hashing and verification compatible with seed users |
| `shared/ValidationUtil.java` | Common simple input validation |
| `shared/DateTimeUtil.java` | Converts Java `LocalDate`/`LocalDateTime` to the exact database text format |
| `resources/db/schema.sql` | Shared database contract |
| `resources/db/seed.sql` | Shared lookup values, module settings, demo users, and one demo event |

## 5. Database conventions

1. Database date/time values are stored as ISO text using `DateTimeUtil`.
2. Booleans are stored as SQLite integers: `0` false, `1` true.
3. Enum values are stored as uppercase enum names.
4. Services must use `BigDecimal` for money and quantities.
5. Every module writes only to its own tables:
   - Core: `users`, lookup tables, `module_settings`
   - Donation/payment: `donations`, `payments`
   - Event: `events`, `event_registrations`
   - Volunteer: `volunteer_profiles`, `volunteer_profile_skills`, `volunteer_profile_availability`, `volunteer_assignments`, `volunteer_hours`
   - Beneficiary: `beneficiary_profiles`, `aid_distributions`
   - Communication: `notifications`
6. Cross-module reads must use the interfaces above, not direct SQL.
7. Services must not close the shared connection returned by `Database.getConnection()`. Close only `Statement`, `PreparedStatement`, and `ResultSet` objects. Only `Application` may call `Database.shutdown()`.

## 6. Agreed naming conventions

All modules must follow these naming conventions exactly.

### 6.1 Package names

| Convention | files/examples |
|---|---|
| Root package is always `com.hopebridge` | Every Java file |
| Shared cross-module contracts and utilities use `com.hopebridge.shared` | `shared/NotificationSender.java`, `shared/UserGateway.java`, `shared/ValidationUtil.java` |
| Database infrastructure uses `com.hopebridge.database` | `database/Database.java` |
| User creation uses `com.hopebridge.factory` | `factory/UserFactory.java` |
| Application/session integration uses `com.hopebridge.app` | `app/Session.java`, `app/Application.java`, `app/MainFrame.java` |
| Domain model classes use `com.hopebridge.model.<module>` | `model/core/User.java`, `model/donation/Donation.java`, `model/event/Event.java` |
| Module services use `com.hopebridge.service.<module>` | `service/donation/DonationService.java`, `service/event/EventService.java` |
| Controllers use `com.hopebridge.controller.<module>` | `controller/event/EventController.java` |
| Swing views use `com.hopebridge.view.<module>` | `view/donation/DonationModulePanel.java` |

Module package names are lowercase singular nouns:

```text
core, donation, event, volunteer, beneficiary, communication, admin
```

Do not use plural package names such as `events` or mixed names such as `donationModule`.

### 6.2 Java type names

| Type | Convention | Agreed examples |
|---|---|---|
| Classes/enums/interfaces | PascalCase | `Donation`, `Payment`, `Event`, `Role`, `SystemModule` |
| Interfaces | No Hungarian `I` prefix; use a capability or role name | `NotificationSender`, `UserGateway`, `LookupCatalog`, `EventCatalog` |
| Service implementations | End with `Service` | `AuthService`, `DonationService`, `EventService` |
| Controllers | End with `Controller` | `AuthController`, `DonationController` |
| Root module panels | End with `ModulePanel` | `DonationModulePanel`, `EventModulePanel`, `AdminModulePanel` |
| NetBeans form files | Same base name as their panel | `DonationModulePanel.form` beside `DonationModulePanel.java` |
| Entities | Singular noun | `Donation`, `Payment`, `Event`, `LookupItem` |
| Enums | PascalCase type name; uppercase constant names | `DonationStatus.PENDING`, `Role.VOLUNTEER` |
| Utility classes | End with `Util` only for small stateless helpers | `ValidationUtil`, `DateTimeUtil`, `PasswordUtil` |

### 6.3 Method names

| Prefix/pattern | Meaning | Agreed examples |
|---|---|---|
| `list...` | Return a `List` | `listPublishedEvents`, `listRecentDonations`, `listPayments` |
| `find...` | Return one possible result, normally `Optional` | `findById`, `findActiveByRole` |
| `count...` | Return an `int` count | `countUsers`, `countEvents`, `countBeneficiaries` |
| `get...` | Simple accessor or lookup that is expected to exist | `getId`, `getConnection`, `getActiveItems` |
| `is...` / `has...` / `can...` | Boolean query | `isEnabled`, `isLoggedIn`, `hasModule`, `canRegister` |
| `set...` | Mutator/update method | `setEnabled`, `setUserActive` |
| `create...` | Create a new object/record | `createUser` |
| `sendTo...` | Communication operation | `sendToUser`, `sendToUsers`, `sendToRole` |

Do not rename the public methods already declared in the shared interfaces.

### 6.4 Database names

| Convention | files/examples |
|---|---|
| Tables use lowercase plural `snake_case` where practical | `users`, `events`, `donations`, `payments`, `notifications` |
| Lookup tables use lowercase plural `snake_case` | `donation_categories`, `event_categories`, `beneficiary_needs` |
| Join/profile tables use descriptive lowercase `snake_case` | `volunteer_profile_skills`, `volunteer_profile_availability` |
| Columns use lowercase `snake_case` | `full_name`, `created_at`, `preferred_channel`, `transaction_reference` |
| Java fields use camelCase equivalents | `fullName`, `createdAt`, `preferredChannel`, `transactionReference` |
| Enum values are stored as uppercase names | `ADMIN`, `EMAIL`, `PUBLISHED`, `COMPLETED` |
| Boolean database values are integer `0`/`1` | `active`, `enabled`, `attended`, `is_read` |
| Date/time database values are ISO text through `DateTimeUtil` | `2026-01-31T14:30:00` |

Lookup table names are defined in `LookupType`. Use this enum instead of writing table-name strings directly in module code.

### 6.5 Files, branches, and placeholders

- SQL files use lowercase `snake_case`: `schema.sql`, `seed.sql`.
- Documentation files use lowercase kebab-case: `integration-contracts.md`, `client-requirements.md`.
- Feature branches use `feature/<module-or-feature>`, for example `feature/donations-payments`.
- Do not commit empty placeholder files, empty packages, empty classes, or placeholder panels.
- Add a module package only when it contains its first real implementation file.
- Use the target structure to decide where new files belong; do not create files before they are needed.

## 7. Shared foundation included in this repository

This repository currently includes the shared foundation only:

1. Cross-module interface contracts in `shared`.
2. Shared enums and core user classes in `model/core`.
3. Shared data classes in `model/donation` and `model/event` where those types are required by cross-module interfaces.
4. Shared application infrastructure in `app`, `database`, `factory`, and `service/core`.
5. Shared utilities in `shared`.
6. The database schema and seed data in `resources/db`.
7. This integration-contract document.

The following module-specific work is not part of the shared foundation:

- Module services other than shared core utilities.
- Controllers.
- Swing panels and `.form` files.
- Concrete event states and observers.
- Decorator, Command, Iterator, Template Method, Adapter, Facade, Proxy, and Strategy implementation classes.
- Module-specific volunteer, beneficiary, communication, registration, and report entities.

Some shared classes already include simple working implementations because they are needed by all modules. You may improve their internal implementation when necessary, but shared public names and method signatures must not be changed without our approval.

Seed accounts use password `Hope@2026`:

- `admin@hopebridge.org`
- `donor@hopebridge.org`
- `volunteer@hopebridge.org`
- `beneficiary@hopebridge.org`
