# Controller

The controller is the HTTP boundary. It receives and validates request input,
calls the owning service interface, and returns the service result in the
project's HTTP response format.

## Request handling

- Use `@Valid @RequestBody` for a validated request body. Put field
  constraints such as `@NotBlank` and `@Positive` on the request DTO.
- Bind path and query parameters with `@PathVariable` and `@RequestParam`,
  or bind query parameters to a validated request DTO. Validate their
  transport format and basic bounds at the HTTP boundary.
- On authenticated endpoints, use `@AuthenticationPrincipal` to receive
  the authenticated principal. Pass its user ID to the service when the
  contract needs the acting user. Treat IDs from a path, query, or body
  as client input when they identify target resources.
- Delegate use cases to a service interface. The controller MUST NOT query
  repositories, apply business rules, map entities, or build `PageRequest`,
  `Pageable`, or `Sort`. Pass filters and pagination input to the service,
  which returns the mapped result.

```java
@PostMapping
ResponseEntity<ApiResponse<OrderResponse>> createOrder(
        @AuthenticationPrincipal AuthenticatedUser principal,
        @Valid @RequestBody CreateOrderRequest request
) {
    OrderResponse response = orderService.createOrder(principal.getUserId(), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
}
```

## HTTP response

- Use `ApiResponse<T>` for normal JSON responses. The controller may wrap a
  service result and select the status or headers. Use `ResponseEntity` when
  controlling them. A `204` response has no body. Downloads and streams
  may use the appropriate response types.
- Prefer plural, kebab-case resource paths. Use GET for reads, POST for
  creation or commands, PUT for replacement, PATCH for partial updates,
  and DELETE according to the deletion policy.
- New paginated APIs use zero-based pages, default page `0`, default size
  `20`, maximum size `100`, `sort=field,direction`, and camelCase filters.
  Return `ApiResponse<PageResponse<T>>`. See [Service](service.md) for
  pagination construction and allowed sort fields.
- Reuse the global exception handler, existing error codes, and response
  schema. Select HTTP statuses that reflect the outcome. Public errors
  MUST omit internal details. Update OpenAPI when an approved change
  affects the API contract.

See [DTO](dto.md) for request validation and [Security](security.md) for
authorization and ownership.
