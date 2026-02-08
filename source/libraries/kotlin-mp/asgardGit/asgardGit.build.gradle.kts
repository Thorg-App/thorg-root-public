group = "com.asgard"
version = "1.1.0"

plugins {
  id("buildlogic.kotlin-multiplatform")
}

kotlin {

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":asgardCore"))
            }
        }
        val jvmMain by getting {
            dependencies {
                // https://mvnrepository.com/artifact/org.bouncycastle/bcprov-jdk15on
                implementation(libs.bouncycastle.bcprov)
                implementation(libs.bouncycastle.bcpkix)


                // We want the classes from JGIT to visible as transitive dependencies to
                // consumers of this library. Hence, we use api instead of implementation.
                api(libs.jgit)
                // Note: jgit.pgm brings in com.jcraft:jsch, which we exclude via configurations.all below
                // in favor of the newer mwiede:jsch fork
                api(libs.jgit.pgm)
                api(libs.mwiede.jsch)
            }

            // There are duplicate classes that come up. On MAC the package builds
            // and tests run. However, on Android the build fails due to duplicate
            // class checker. Hence, the voodoo of exclusion is below. By voodoo
            // I mean I don't exactly know which package is better to exclude.
            // With the following exclusions was able to get the basic functionality
            // running on Android.
            configurations.all {
                exclude(group = "org.apache.sshd", module = "sshd-osgi")
                exclude(group = "commons-logging", module = "commons-logging")
                // Exclude old jsch in favor of newer mwiede fork (see api(libs.mwiede.jsch) above)
                exclude(group = "com.jcraft", module = "jsch")
            }
        }
        val jvmTest by getting {
            dependencies {
                implementation(project(":asgardTestTools"))
            }
        }
    }
}
