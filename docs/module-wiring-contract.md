# HopeBridge Module Wiring Contract

This document adds to `integration-contracts.md`. It fixes the class names, constructors, and startup rules each module must follow so that Member 1 can wire every module into `Application` and `MainFrame` without editing anyone else's code.

Everything in `integration-contracts.md` still applies. If you need a constructor to change, tell Member 1 before changing it.

## 1. General rules

1. **Services get the database themselves.** In the constructor, call `Database.getInstance().getConnection()` (the way `DonationService` already does). Constructor parameters are only for other modules' services, passed as the shared interfaces.
2. **Services are created once at startup**, in the order in section 4.
3. **Root panels have a no-argument constructor** (NetBeans needs it) and take no services. A panel only exposes getters, setters and `add...Listener(...)` methods. It contains no SQL and no business logic.
4. **Panels and controllers are created again after every login.** `MainFrame` builds new ones each time a user logs in, so a controller **may read `session.getCurrentUser()` in its constructor**, and it should load its initial data there (dropdowns, tables). Role-based button hiding happens in the controller constructor too.
5. **Controller constructors take the root panel first**, then services, and `Session` last.
6. **Never pass concrete services from another module.** Depend on the shared interface instead (`LookupCatalog`, `UserGateway`, `NotificationSender`, `EventCatalog`, and so on).
7. Main code may not call `Database.shutdown()`; only `Application` does that.

## 2. Contract per module

### Member 1: Core, authentication, shell, lookups

| Class | Package | Constructor | Implements |
|---|---|---|---|
| `AuthService` | `service.core` | `AuthService(UserFactory userFactory)` | `UserGateway` |
| `LookupService` | `service.core` | `LookupService()` | `LookupCatalog` |
| `ModuleSettingsService` | `service.core` | `ModuleSettingsService()` | `ModuleSettings` |
| `LoginPanel`, `RegisterPanel`, `ProfilePanel`, `LookupModulePanel` | `view.core` | no-arg | |
| `AuthController` | `controller.core` | `AuthController(LoginPanel, RegisterPanel, AuthService, Session, Consumer<User> onLoginSuccess, Runnable onShowRegister, Runnable onShowLogin)` | |
| `ProfileController` | `controller.core` | `ProfileController(ProfilePanel, AuthService, Session)` | |
| `LookupController` | `controller.core` | `LookupController(LookupModulePanel, LookupService)` | |
| `Application`, `MainFrame` | `app` | Member 1 only | |

### Member 2: Donations and payments (already in `main`, nothing to change)

| Class | Constructor | Implements |
|---|---|---|
| `DonationService` | `DonationService()` | `DonationQueries` |
| `PaymentService` | `PaymentService()` | `PaymentAdministration` |
| `DonationFacade` | `DonationFacade(DonationService, PaymentService, NotificationSender)` | |
| `DonationModulePanel` | no-arg | |
| `DonationController` | `DonationController(DonationModulePanel, DonationFacade, DonationService, LookupCatalog, Session)` | |

`MainFrame` will call `donationController.refreshHistory()` right after creating it.

### Member 3: Events

| Class | Package | Constructor | Implements |
|---|---|---|---|
| `EventService` | `service.event` | `EventService()` | `EventCatalog` |
| `EventObserver` (interface) | `model.event.observer` | | |
| `AttendeeNotifier` | `model.event.observer` | `AttendeeNotifier(NotificationSender)` | `EventObserver` |
| `VolunteerCallout` | `model.event.observer` | `VolunteerCallout(NotificationSender, VolunteerEventQueries)` | `EventObserver` |
| `EventModulePanel` | `view.event` | no-arg | |
| `EventController` | `controller.event` | `EventController(EventModulePanel, EventService, LookupCatalog, Session)` | |

`EventService` must have `public void addObserver(EventObserver observer)`. What gets passed to the observers (for example the event, the type of change, and the registered user IDs from `getRegisteredUserIds(eventId)`) is Member 3's decision, because `event_registrations` belongs to the event module.

### Member 4: Volunteers

| Class | Package | Constructor | Implements |
|---|---|---|---|
| `VolunteerService` | `service.volunteer` | `VolunteerService(LookupCatalog)` | `VolunteerEventQueries` |
| `VolunteerModulePanel` | `view.volunteer` | no-arg | |
| `VolunteerController` | `controller.volunteer` | `VolunteerController(VolunteerModulePanel, VolunteerService, EventCatalog, NotificationSender, Session)` | |

`EventCatalog` goes to the **controller**, not the service. `VolunteerService` is created before `EventService`, because the event observers need it.

### Member 5: Beneficiaries and impact reports

| Class | Package | Constructor | Implements |
|---|---|---|---|
| `BeneficiaryService` | `service.beneficiary` | `BeneficiaryService(UserGateway, LookupCatalog, NotificationSender)` | `BeneficiaryQueries` |
| `BeneficiaryModulePanel` | `view.beneficiary` | no-arg | |
| `BeneficiaryController` | `controller.beneficiary` | `BeneficiaryController(BeneficiaryModulePanel, BeneficiaryService, Session)` | |

Beneficiaries are `users` rows with role `BENEFICIARY`. Read their names and contact details through `UserGateway`. Write to `beneficiary_profiles` and `aid_distributions` only.

### Member 6: Communication and administration

| Class | Package | Constructor | Implements |
|---|---|---|---|
| `CommunicationService` | `service.communication` | `CommunicationService(UserGateway)` | `NotificationSender` |
| `CommunicationModulePanel` | `view.communication` | no-arg | |
| `CommunicationController` | `controller.communication` | `CommunicationController(CommunicationModulePanel, CommunicationService, Session)` | |
| `AdminOperations` (interface) | `service.admin` | | |
| `AdminService` | `service.admin` | `AdminService(UserGateway, ModuleSettings, DonationQueries, PaymentAdministration, EventCatalog, VolunteerEventQueries, BeneficiaryQueries, NotificationSender)` | `AdminOperations` |
| `AdminAccessProxy` | `service.admin` | `AdminAccessProxy(AdminOperations realService, Session)` | `AdminOperations` |
| `AdminModulePanel` | `view.admin` | no-arg | |
| `AdminController` | `controller.admin` | `AdminController(AdminModulePanel, AdminOperations adminProxy, Runnable onModulesChanged)` | |

- `AdminController` receives the **proxy**, never `AdminService` directly.
- After the admin enables or disables a module, `AdminController` calls `onModulesChanged.run()`. `MainFrame` then rebuilds the tabs straight away, so no re-login is needed.
- `CommunicationService` uses `UserGateway` to find each recipient's preferred channel (the Strategy pattern) and role.
- Until `CommunicationService` is merged, `Application` uses a temporary `NotificationSender` that prints to the console. It gets deleted on merge.

## 3. Tabs shown by `MainFrame`

`MainFrame` builds the tabs from `user.getVisibleModules()`, drops modules where `moduleSettings.isEnabled(module)` is false, and adds the core tabs.

| Role | Tabs |
|---|---|
| Donor | Donations, Events, Inbox, Profile |
| Volunteer | Events, Volunteer, Inbox, Profile |
| Beneficiary | My Assistance, Events, Inbox, Profile |
| Admin | Donations, Events, Volunteers, Beneficiaries, Communication, Lookup Tables, Admin, Profile |

- `COMMUNICATION` is labelled "Inbox" for non-admins and "Communication" for the admin. The admin version also shows the broadcast screen.
- `BENEFICIARIES` is labelled "My Assistance" for a beneficiary, who sees only their own record.
- Lookup Tables, Admin and Profile are not `SystemModule` values and can't be disabled.
- Inside your panel, hide or disable buttons by role in your controller (`session.getCurrentUser()`), not in `MainFrame`.

## 4. Startup order in `Application`

```text
1.  Database.getInstance()
2.  Session
3.  UserFactory → AuthService → LookupService → ModuleSettingsService
4.  CommunicationService(authService)                  // stand-in until merged
5.  VolunteerService(lookupService)
6.  EventService()
      addObserver(new AttendeeNotifier(notificationSender))
      addObserver(new VolunteerCallout(notificationSender, volunteerService))
7.  BeneficiaryService(authService, lookupService, notificationSender)
8.  DonationService() → PaymentService() → DonationFacade(...)
9.  AdminService(...) → AdminAccessProxy(adminService, session)
10. MainFrame(all of the above) → shows LoginPanel
11. On login: MainFrame creates each enabled module's panel + controller and adds the tabs
12. On logout: session.logout(), tabs removed, LoginPanel shown
```

## 5. Merge order

1. `feature/core-auth` merges first, so everyone can test inside the real app with a working login.
2. `feature/communication-admin` (communication part) merges next, replacing the stand-in `NotificationSender`.
3. The other modules can merge in any order. Each merge only adds lines to `Application` and `MainFrame`, which Member 1 does.

Until your module is merged, test your panel by running it in a small `JFrame` with its controller and a hard-coded `session.login(...)` using a seeded user (password `Hope@2026`).

## 6. Assumptions Member 1 has made, per member

Member 1's code is written against the assumptions below. Your wiring is already in `Application.java` as commented-out lines; on merge, Member 1 uncomments them. **If any assumption is wrong for you, tell Member 1 before you build on it.** Anything not listed here is your decision.

### All members

- **Screens are hand-coded Swing, without `.form` files** (to be confirmed by the team). Member 2's `DonationModulePanel` and Member 1's panels are plain Java with a no-arg constructor. Member 2's committed `.form` is an IntelliJ file, not a NetBeans one, and isn't used to generate the code. If the team wants NetBeans `.form` files after all, decide it now, before more panels are written.
- **Error style:** services throw `IllegalArgumentException` for bad input (with a message the user can read) and `IllegalStateException` for database failures (wrapping the `SQLException`). Controllers catch them and show a `JOptionPane`. `MainFrame` builds each tab separately, so if your builder throws, the user still logs in, gets a warning naming your tab, and the other tabs still work.
- **No state that outlives a login.** Your panel and controller are thrown away on logout. Don't keep static fields or caches in them.
- **Lookup values can be deactivated.** The admin can deactivate any lookup value, and "delete" deactivates a value when your tables still reference it. Fill dropdowns with `LookupCatalog.getActiveItems(type)`. To show the name of a value an old record points to, use `LookupCatalog.findById(type, id)`, which also returns inactive values.
- **Users are never deleted, only deactivated** (`UserGateway.setUserActive`). `findActiveBy...` and `findAllActiveUsers` skip inactive users; `findById` and `listAllUsers` include them. Emails are stored trimmed and lowercased.
- **You only see your tab if** your module is in the role's `getVisibleModules()`, it's enabled in `module_settings`, and Member 1 has registered your builder.

### Member 2: Donations and payments

- Wired as in section 2. On every login, `MainFrame` creates a new `DonationModulePanel` and `DonationController`, then calls `refreshHistory()`.
- `NotificationSender` is the console stand-in until Member 6 merges. Each notification prints a `[NOTIFY -> user N] ...` line.
- `DonationController` uses `session.getCurrentUserId()`, so the admin's Donations tab shows the admin's own donations. If the admin should see all donations, that's a change for Member 2's controller.
- Issues found while testing (see the summary from Member 1).

### Member 3: Events

- The tab is registered for `SystemModule.EVENTS`, so every role sees it. Your controller hides create, edit, publish and cancel for non-admins.
- `EventService()` gets the connection itself and has `addObserver(EventObserver)`. `Application` adds `AttendeeNotifier(notificationSender)` and `VolunteerCallout(notificationSender, volunteerService)`.
- `EventService` implements `EventCatalog`. Member 4's controller and Member 6's `AdminService` receive it as an `EventCatalog`.
- `Event.getState()` must be set by your service when it loads an `Event` (the `EventState` concrete classes are yours). Other modules only read events through `EventCatalog` and won't call `publish()` or `cancel()`.

### Member 4: Volunteers

- The tab is labelled "Volunteer" for a volunteer and "Volunteers" for the admin. Your controller shows each role its own view.
- `VolunteerService(LookupCatalog)` uses `LookupType.SKILL` and `LookupType.AVAILABILITY_SLOT` for the profile choices.
- `listActiveVolunteerUserIds()` returns users with role `VOLUNTEER` who are active. Volunteers with no `volunteer_profiles` row are your decision; Member 1 doesn't create profile rows on registration.
- **Registration doesn't create a `volunteer_profiles` row.** Your module creates it the first time the volunteer opens the tab (or saves their profile).

### Member 5: Beneficiaries and impact reports

- The tab is labelled "My Assistance" for a beneficiary (own record only) and "Beneficiaries" for the admin.
- `BeneficiaryService(UserGateway, LookupCatalog, NotificationSender)`. Names and contact details come from `UserGateway` (`findActiveByRole(Role.BENEFICIARY)`, `findById`). Needs come from `LookupType.BENEFICIARY_NEED`.
- **Registration doesn't create a `beneficiary_profiles` row**, and `need_id` is required there. Your module creates the profile, for example when the admin assesses a new beneficiary, and handles a beneficiary who doesn't have one yet.

### Member 6: Communication and administration

- `CommunicationService(UserGateway)` replaces `ConsoleNotificationSender` at startup. `sendToUser` should skip (or silently ignore) inactive users, since `UserGateway.findActiveByIds` already leaves them out.
- The Communication tab is labelled "Inbox" for non-admins and "Communication" for the admin.
- The Admin tab is registered with `frame.registerAdminTab(...)`, and only the admin sees it. `AdminController` gets `frame::refreshTabs` as `onModulesChanged`. `refreshTabs()` rebuilds the tabs for the current user and keeps the selected tab if it still exists.
- Module management calls `ModuleSettings.setEnabled(module, enabled)`. Lookup Tables, Admin and Profile can't be disabled.
- User management (activate or deactivate) goes through `UserGateway.setUserActive`. A deactivated user can't log in (they get "This account is deactivated"). If the admin deactivates themselves, they stay logged in until they log out, so `AdminService` should refuse to deactivate the current user.
- `AdminService` receives `AuthService` as a `UserGateway` and `ModuleSettingsService` as a `ModuleSettings`.
