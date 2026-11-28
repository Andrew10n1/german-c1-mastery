package javax.lang.model.element;

/**
 * Build-time shim only: com.google.errorprone.annotations.IncompatibleModifiers
 * references this JDK type in an annotation signature. Android has no
 * javax.lang.model, the tested app's test APK must still resolve it for R8.
 */
public enum Modifier {
    PUBLIC, PROTECTED, PRIVATE, ABSTRACT, STATIC, FINAL, TRANSIENT,
    VOLATILE, SYNCHRONIZED, NATIVE, STRICTFP
}
