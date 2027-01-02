# DTO

## Request DTOs

- Write new request DTOs as Java records. Put transport constraints such as
  `@NotBlank`, `@Size`, and `@Positive` on record components. Use
  `@Valid` for nested DTOs when validation needs to cascade.
- Keep request DTOs focused on the client contract. The domain owns business
  invariants and the service coordinates rules that depend on stored data.
- Read record components through accessors such as `request.quantity()`.

## Response DTOs

- Write new response DTOs as Java records with Lombok `@Builder`. Construct
  these DTOs through their builders. Preserve existing DTOs and their
  serialization unless a change is in scope.
- Include only the fields required by the contract. Serialize dates and
  times as ISO 8601. Keep DTOs immutable and free of business logic.
- JPA entities MUST NOT serve as request or response DTOs.
