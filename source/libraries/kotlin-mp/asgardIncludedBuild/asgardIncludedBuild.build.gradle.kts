plugins {
  alias(libs.plugins.kotlinMultiplatform)
}

repositories {
	gradlePluginPortal()
	mavenCentral()
}

kotlin {
	jvm()
}
