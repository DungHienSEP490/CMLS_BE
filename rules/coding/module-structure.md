# Module structure

- Organize by business capability, then by layer. Keep module-specific
  code in its owning module and reserve shared packages for components
  used across modules.
- The dependency direction is controller → service interface → service
  implementation. The service implementation coordinates domain entities,
  repositories, and mappers. Cross-module calls use the owning service
  interface where possible.
- Prevent circular dependencies by refactoring responsibilities.
  `@Lazy` and circular-reference settings MUST NOT be used to bypass a
  dependency cycle.
