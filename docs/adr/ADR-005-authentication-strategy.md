# ADR-005: Authentication Strategy

## Status

Proposed — awaiting security team input.

## Context

The API needs authentication and authorisation. The security filter chain currently
permits all requests with a documented placeholder pending this decision.

## Options

1. **JWT (self-issued)** — stateless, fast validation, requires key management.
2. **OAuth2/OIDC (external IDP)** — Keycloak, Auth0, or AWS Cognito.
3. **mTLS** — certificate-based, suitable for service-to-service.
4. **Hybrid** — IDP for user auth, mTLS for internal services.

## Decision

Deferred. The `SecurityFilterChain` is configured for stateless sessions with
`permitAll()` and comprehensive OWASP security headers. `AuthenticationContext`
and `SecurityContextHolder` are scaffolded for whichever strategy is chosen.

## Consequences

Decision will affect:
- Token format and validation logic
- Session management (already stateless)
- Rate limiting granularity (per-user vs per-IP)
- CORS credentials handling (already enabled)
- Infrastructure requirements (IDP hosting, key rotation)
