# Phase 2: preserve the DataStore type exposed by ui-components

Date: 2 December 2026

## Finding

The dependency cleanup changed `:ui-components` from exposing DataStore transitively through `:data-app` to using `:data-app` as an implementation dependency, and also removed the direct DataStore API declaration.

That removal was not safe for the current public surface. `FocusStageSoundManager` is a public object and exposes:

```kotlin
val dataStore: DataStore<Preferences>
```

The DataStore type is therefore part of the compiled public API. Keeping DataStore only behind an implementation dependency would leave downstream consumers without a guaranteed compile-classpath dependency for that public property. Current app consumers happen to have their own DataStore dependency, but that does not make the library boundary correct.

## Correction

Restored `api(libs.androidx.datastore.preferences)` in `:ui-components`.

Kept `:data-app` as an implementation dependency because its own types are not exposed by the inspected public UI component signatures. The separate `:ui-media` DataStore use remains private implementation detail and does not justify a public DataStore edge there.

Also removed one duplicate `kotlinx.coroutines.flow.map` import from `FocusStageSoundManager.kt`. No runtime behavior or public signature changed.

## Validation and limits

- Verified `FocusStageSoundManager` is a public object and `dataStore: DataStore<Preferences>` is a public property.
- Verified the public property is backed by the DataStore library and the dependency is now declared with Gradle `api`.
- Verified the duplicate `map` import occurred exactly twice before cleanup and remains once afterward.
- No Gradle dependency resolution or Kotlin compilation was run in this GitHub-API-only execution environment. CI must verify the corrected graph.

This correction supersedes the earlier removal of the direct DataStore API declaration from `:ui-components`; it does not change the public property or application behavior.
