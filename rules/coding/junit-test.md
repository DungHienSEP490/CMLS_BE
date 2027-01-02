# JUnit tests

Read the [repository guide](../../AGENTS.md) for shared requirements.

## Choose a boundary

| Layer | Test focus |
| --- | --- |
| Controller | Use a web slice or MockMvc for request binding, validation, authentication, and HTTP responses. Stub the service. |
| Service | Use unit tests for use-case decisions and side effects. Use a Spring context for behavior that depends on proxies, such as method security. |
| Entity and mapper | Use unit tests for domain transitions and contract-relevant mapping. |
| Repository | Use an isolated database integration test when query semantics, constraints, or locking matter. |

## Write the test

- Use JUnit and Mockito as configured in the Maven build. Keep unit tests
  isolated from Spring when possible. Use Spring test slices or integration
  tests when the behavior depends on framework wiring or a real boundary.
  Use the configured test profiles and infrastructure. Use local fixtures
  and isolated test dependencies.
- New JUnit tests MUST use short `// Arrange`, `// Act`, and `// Assert`
  comments before the corresponding blocks, in that order. Add a brief
  description when it clarifies intent. For exception tests, the Act block
  may define the operation that the assertion will execute.
- Test changed behavior and relevant failure paths. Cover meaningful limits,
  state transitions, permissions, and regressions as applicable. Use
  descriptive test names and parameterized tests where cases share the same
  behavior. Assert observable results and meaningful side effects.
- Automated tests MUST NOT use production credentials, production databases,
  or live external services. Do not disable tests, weaken assertions, or mock
  the behavior under test to make a build pass.
- Follow coverage thresholds or test classification only when required by
  the project. Add tests for behavior with meaningful risk. Review the build
  and CI configuration for suite selection and verification requirements.
