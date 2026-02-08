// Following test naming convention thorg://notes/avdu49c4kypc68sjb1g6a9x/
group = "com.asgard.test"
version = "1.0.0"

plugins {
  id("buildlogic.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        val jvmMain by getting {
            dependencies {
                implementation(libs.mockk)
            }
        }
    }
}
