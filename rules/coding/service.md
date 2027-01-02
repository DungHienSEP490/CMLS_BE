# Service

## Use cases

- Define each application service through an interface and an implementation
  in `service/impl`. Keep names centered on the business capability. Document
  interface methods and avoid duplicating their JavaDoc in implementations.
- Services coordinate use cases, domain operations, repositories, and
  mappers. Use the owning module's service interface for cross-module
  operations. Apply changes through domain methods and invoke mappers to
  return DTOs or page responses.
- Check database-backed and cross-aggregate rules in the service. Enforce
  business rules even when the use case is called outside HTTP. Apply
  permission checks at the use-case boundary and verify ownership where
  required. See [Security](security.md).
- Build `PageRequest`, `Pageable`, and `Sort` from request inputs here.
  Apply pagination defaults and enforce limits for direct service callers
  as applicable. Allowlist sortable fields and validate the direction before
  calling the repository. Return `PageResponse<T>` for paginated use cases.
- For dynamic filters, prepare the inputs and combine [Specifications](specification.md)
  with the required data scope before handing the query to the repository.
- Reuse existing business exceptions and error codes. Handle errors locally
  for recovery, compensation, or meaningful translation. Preserve the
  original cause when translating a failure.

## Transactions

- Declare `@Transactional` on individual service implementation methods.
  Use `@Transactional(readOnly = true)` for database reads and
  `@Transactional` for writes. Read-only methods MUST NOT write, including
  through another method they call.
- Keep the full atomic use case within its transaction. Avoid slow external
  calls and unrelated work inside it.
- Use default propagation unless the use case justifies a change. Account
  for Spring proxy boundaries and self-invocation. Configure rollback
  explicitly for checked exceptions when the operation requires it.
