# Java style

- Use descriptive PascalCase type names, including enums such as
  `ReservationStatus`. Use camelCase for methods and variables, and
  UPPER_SNAKE_CASE for constants and enum values.
- Use constructor injection and private final dependencies. Lombok
  `@RequiredArgsConstructor` is suitable where approved. New code MUST NOT
  use field injection.
- Prefer guard clauses and cohesive methods. Use streams when they improve
  readability and loops for complex branching or side effects. Prefer empty
  collections when the contract permits and use `Optional` for possibly
  absent return values where useful. Name business constants and use
  configuration for environment-specific values.
- Keep utilities stateless and outside Spring registration. Prefer final
  utility classes with private constructors and static methods. Put helpers
  needing injected dependencies in an appropriate service or component.
- Follow configured formatting, import ordering, and static analysis.
  Document service interface methods, domain behavior, and public utilities
  with concise English JavaDoc. Include `@param` for parameters and
  `@return` or `@throws` when useful. Keep comments current.
