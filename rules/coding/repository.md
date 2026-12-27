# Repository

- Keep database access in repositories. Keep application workflows,
  business decisions, and response formatting outside this layer.
- Prefer derived queries or JPQL when sufficient. Use parameterized queries.
  Justify native SQL through schema needs or query performance.
- For dynamic filters, extend `JpaSpecificationExecutor` on the repository
  that executes the [Specification](specification.md). Use
  `findAll(specification, pageable)` for paginated reads.
- Use explicit fetch plans, pagination, projections, or batching as
  appropriate. Avoid N+1 queries and unbounded reads. Assess affected callers
  before changing global fetch or cascade settings.
- Accept the pagination and sorting parameters prepared by the service.
  Apply filters and authorized data scope in the query when applicable.
  Consult the [database architecture](../../docs/database-architecture.md)
  and [data dictionary](../../docs/database-data-dictionary.md) for schema
  and domain constraints.
