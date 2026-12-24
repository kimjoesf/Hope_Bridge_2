 HopeBridge

Java Swing desktop application for non-profit management (donations, events, volunteers, beneficiaries, and internal notifications), backed by SQLite.

## Requirements

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Build & Run

Compile the project:

```bash
# macOS / Linux / Git Bash
./mvnw -DskipTests compile

# Windows PowerShell / CMD
.\mvnw.cmd -DskipTests compile
```

Run the application from the repository root (the SQLite database is created automatically at `data/hopebridge.db`):

```bash
# Windows
java -cp "target\classes;%USERPROFILE%\.m2\repository\org\xerial\sqlite-jdbc\3.46.1.3\sqlite-jdbc-3.46.1.3.jar" com.hopebridge.app.Application
```

Or run `com.hopebridge.app.Application` directly from IntelliJ IDEA.

## Project Structure

The project follows an MVC layout (`model`, `service`, `controller`, `view`) split by module:

- **Core / Auth / Profile / Notifications**: `UserFactory` (Factory), `CommunicationStrategy` (Strategy + Factory), `Database` (Singleton)
- **Donations & Payments**: `Contribution` / `ContributionDecorator` (Decorator), `PaymentGateway` / `PayPalAdapter` / `StripeAdapter` (Adapter), `DonationFacade` (Facade)
- **Events**: `EventState` (State), `EventSubject` / `EventObserver` (Observer)
- **Volunteers**: `MatchingVolunteerIterator` (Iterator), `AssignVolunteerCommand` / `CommandManager` (Command)
- **Beneficiaries & Reports**: `ImpactReportGenerator` (Template Method)

## Seed Accounts

All seeded demo accounts use the password `Hope@2026`:

- `admin@hopebridge.org` (Admin)
- `donor@hopebridge.org` (Donor)
- `volunteer@hopebridge.org` (Volunteer)
- `beneficiary@hopebridge.org` (Beneficiary)

## Docs

- `docs/HopeBridge_Full_ClassDiagram.drawio`
- `docs/integration-contracts.md`
- `docs/module-wiring-contract.md`
