package asgard.core.shared.annotation

@Target(
  allowedTargets = [AnnotationTarget.CLASS, AnnotationTarget.PROPERTY, AnnotationTarget.FUNCTION, AnnotationTarget.FILE, AnnotationTarget.CONSTRUCTOR],
)
@Retention(value = AnnotationRetention.BINARY)
actual annotation class OmniExport actual constructor()
