# Phase 2: shared HTTPS URI parsing

**Date:** 2 December 2026

## Change

- Extracted the identical HTTPS authority checks from `:domain-engine`'s `ContentTrustGate` and `VideoSourcePolicy` into the internal `parseSecureHttpsUri` helper.
- Both callers still own their distinct host allowlists, hostname normalization, path checks, and acceptance decisions.
- The shared parser retains the existing rules: trim input, parse with `java.net.URI`, require an absolute HTTPS URI (case-insensitive), reject user-info, allow only the default port or an explicit 443, and require a nonblank host.
- Extended `VideoSourcePolicyTest` to cover cleartext, credentials, non-default ports, malformed authorities, uppercase HTTPS/host, and explicit port 443.
- Existing `ContentTrustGateTest` already covers HTTP/FTP, suffix-host spoofing, credentials, malformed authorities, uppercase hosts, DNS root dots, and port 443.

## Compatibility

No public API or host allowlist changed. The new helper is Kotlin `internal` within `:domain-engine`. No Gradle dependency or learner-facing behavior changed. The distinct security policies were not merged.

## Validation

- Source-level checks verified both callers use the helper and the duplicated URI guard is removed.
- The expanded JUnit test has not been run locally. Kotlin compilation and Android tests remain CI-dependent.
