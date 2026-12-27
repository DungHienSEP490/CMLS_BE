# Flyway

Read the [repository guide](../../AGENTS.md) for shared requirements.
Consult the [database architecture](../../docs/database-architecture.md) and
[data dictionary](../../docs/database-data-dictionary.md) for domain-specific
constraints, and check the relevant migrations for the schema.

- Put each schema change in a new `V{version}__{description}.sql` under
  `src/main/resources/db/migration`. Applied migrations MUST NOT be edited
  or removed. Keep migrations and JPA mappings consistent.
- Use `ddl-auto=validate` in persistent environments. Hibernate MUST NOT
  modify the schema automatically.
- Consider existing data, compatibility, indexes, and recovery when planning
  a migration. Destructive schema changes and Flyway history repair require
  explicit approval.
