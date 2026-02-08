plugins {
  id("${BUILD_LOGIC_PLUGIN_NAME}")
}

// all default build configurations for kotlin-mp subprojects are inhereted from the subprojects block
// of the root build.gradle.kts file (see $THORG_ROOT/source/libraries/kotlin-mp/build.gradle.kts)
// Make additions here to *append* to the default build configuration.