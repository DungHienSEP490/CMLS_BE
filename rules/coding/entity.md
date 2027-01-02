# Entity

Consult the [database architecture](../../docs/database-architecture.md),
[data dictionary](../../docs/database-data-dictionary.md), and migrations
for domain-specific schema constraints.

- Enforce invariants and state transitions that can be decided from entity
  state. Expose meaningful domain methods for changes. Entity behavior MUST
  stay independent of controllers, services, repositories, and transport DTOs.
- Use plural table names and snake_case database identifiers. Name constraints
  and indexes consistently in the schema. Keep entity mappings simple
  and consistent with the schema.
- Follow the established identifier and audit conventions for related tables.
  Prefer `Long` with `GenerationType.IDENTITY` for new surrogate keys where
  compatible. Prefer JPA auditing when consistent with the model.
- Define equality deliberately and avoid mutable fields or relationships in
  equality. Respect ORM requirements for persistence fields.
- Use database constraints for required fields, uniqueness, and referential
  integrity where applicable. Account for concurrent writes when enforcing
  invariants. Apply the business-approved deletion policy.
- Use `Instant` and PostgreSQL `TIMESTAMPTZ` for absolute timestamps and treat
  them as UTC instants. Use `BigDecimal` with the domain precision, scale, and
  rounding for money. Prefer `EnumType.STRING` for enums mapped to text where
  the schema permits.
