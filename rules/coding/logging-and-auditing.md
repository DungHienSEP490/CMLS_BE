# Logging and auditing

Read the [repository guide](../../AGENTS.md) for shared requirements.

- Use the approved logging facade with parameterized messages. Use DEBUG
  for diagnostics, INFO for routine events, WARN for abnormal recoverable
  conditions, and ERROR for failures requiring attention.
- Credentials, passwords, tokens, payment secrets, and sensitive personal
  data MUST NOT appear in logs. Log contextual identifiers only when
  permitted. Use the project's correlation and masking conventions when
  available and avoid logging the same failure at multiple layers.
- Follow approved audit and retention requirements for the use case. Confirm
  unresolved requirements when a change introduces new sensitive events,
  stored audit data, or retention behavior.
