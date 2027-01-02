# CMLS backend contributor guide

This file applies across the backend repository. Read any more specific
`AGENTS.md` along the paths you will change, then open the relevant guides below.
**MUST** and **MUST NOT** are requirements. **SHOULD** and **SHOULD NOT** set
defaults. **MAY** marks optional practices.

## Where to look

| Task | Read |
| --- | --- |
| HTTP endpoints, request binding, or responses | [Controller](rules/coding/controller.md) |
| Use cases, pagination, or transactions | [Service](rules/coding/service.md) |
| Request validation or response records | [DTO](rules/coding/dto.md) |
| Entity and DTO conversion | [Mapper](rules/coding/mapper.md) |
| Domain behavior and JPA entities | [Entity](rules/coding/entity.md) |
| Data access and queries | [Repository](rules/coding/repository.md) |
| Dynamic filters and JPA Specifications | [Specification](rules/coding/specification.md) |
| Unit, slice, or integration tests | [JUnit tests](rules/coding/junit-test.md) |
| Package layout and dependency direction | [Module structure](rules/coding/module-structure.md) |
| Java naming, injection, or JavaDoc | [Java style](rules/coding/java-style.md) |
| Authentication, authorization, or sensitive data | [Security](rules/coding/security.md) |
| Logs or audit events | [Logging and auditing](rules/coding/logging-and-auditing.md) |
| Database schema changes | [Flyway](rules/coding/flyway.md) |
| Business rules and workflows | [Backend business rules](docs/backend-business-rules-spec.md) |

## Project boundaries

- The backend is a modular Spring Boot application with a single-module Maven
  build. Check [pom.xml](pom.xml) for the approved Java and Spring Boot versions,
  dependencies, and build plugins. Check project configuration before relying
  on version-specific behavior.
- MUST get approval before adding Maven modules or adding or upgrading
  dependencies, frameworks, annotation processors, or build plugins.
- MUST keep business features in their owning modules. Controllers delegate
  to service interfaces, services coordinate use cases, entities own
  state-based rules, and repositories handle data access.
- MUST preserve existing public contracts unless a breaking change is approved.
  Use the standard API envelope for normal JSON responses. Use Java records for
  new request and response DTOs, with Lombok builders for responses. Existing
  types and packages can stay in place.
- MUST enforce access server-side, protect secrets, and use versioned Flyway
  migrations for schema changes. Applied migrations are immutable.

## Working in the repository

- Check Git status first and preserve existing work. Read comparable code and
  tests, trace the affected entry points, and reuse existing components.
- Keep changes focused. Follow established formatting, analysis, and Git
  conventions. Get approval for changes to formatter or analysis settings and
  for Git operations outside the requested scope.
- Ask when an unresolved decision materially affects business behavior,
  security, the schema, or a public contract. For a multi-file or high-impact
  change, outline the implementation and verification steps.
- Review the diff and run focused tests for affected behavior, then the
  broader checks required by the change and configured CI. Prefer
  `./mvnw compile`, `./mvnw test`, or `./mvnw verify` as applicable. Use
  `sh ./mvnw` if the wrapper lacks execute permission, `mvnw.cmd` on Windows,
  or the approved system Maven if the wrapper is absent.
- Report what changed, the checks actually run, and any unresolved
  limitations. Changing these instructions requires project-owner approval.
