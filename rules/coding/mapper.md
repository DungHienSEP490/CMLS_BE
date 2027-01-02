# Mapper

- Write manual mappings in the owning module's `mapper` package. Services
  invoke mappers for DTO conversion.
- Construct new response records with their Lombok builders. Use an entity
  builder for creation when it preserves domain invariants.
- Map only contract fields. Keep repository calls, authorization decisions,
  business rules, and transaction logic out of mappers.
- Apply updates to existing entities through domain methods in the service
  flow. Mapping MUST NOT replace an existing entity with request data.
