# D07: Existing CORS Configuration Sufficient

## Decision

No additional security measures needed beyond existing CORS configuration.

## DNS Rebinding Mitigation

Already handled by Micronaut's CORS configuration in `application.yml`:
- Only `vscode-webview://.*` and `http://127.0.0.1:8000` are allowed origins
- Browser's `Origin` header is a "forbidden header" — JavaScript cannot forge it
- Attacker's `evil.com` script would send `Origin: http://evil.com`, which CORS rejects

## Event Flooding

Trust internal components initially (no rate limiting). Can add later if issues arise.

## Authentication

Not needed — localhost-only server (127.0.0.1 binding).

## HTTP/2

Not enabled, not needed for localhost single-client setup.
