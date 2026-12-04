# HopeBridge

Java Swing desktop application for non-profit management.

## Build

```bash
./mvnw -DskipTests compile
```

On Windows, use `mvnw.cmd` instead of `./mvnw` when running outside Git Bash.


## Package structure

The project uses one top-level MVC structure. Modules are subfolders inside `model`, `service`, `controller`, and `view`. See `docs/integration-contracts.md` for the shared naming and integration rules.

The current repository is only the shared foundation: shared interfaces, enums, data contracts, utilities, database schema/seed, and integration rules. Module services, controllers, views, and concrete pattern implementations are to be added by us ISA.

## Important documents

- `docs/integration-contracts.md`


Seed accounts use password `Hope@2026`.