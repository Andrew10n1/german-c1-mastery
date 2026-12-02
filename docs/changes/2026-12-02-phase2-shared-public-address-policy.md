# Phase 2: consolidate public-network address classification

Date: 2 December 2026

## Finding

The podcast RSS client in `:data-app` and the public learning-source fetcher in `:domain-engine` independently implemented the same `InetAddress` predicate. Both rejected any-local, loopback, link-local, site-local, multicast, and IPv6 unique-local addresses, but separate copies could drift.

## Change

- Added `PublicNetworkAddressPolicy` beside the public-source fetcher in `:domain-engine`.
- Routed both the OkHttp DNS guard and podcast RSS hostname/literal checks through the shared predicate.
- Kept the existing address-classification semantics unchanged. This is consolidation, not a broader IP-range policy change.
- Added app-level JVM coverage for IPv4/IPv6 public and non-public address classes. The app already has direct dependencies on `:domain-engine` and `:data-app`; no Gradle edge changed.

## Validation

- Source assertions verify the duplicate predicates are removed, both network paths call the shared policy, and the test matrix covers the previous exclusions.
- The Kotlin test has not been executed locally. CI is the compilation and execution gate.
- No network request is performed by the new test; all addresses are numeric literals.
