plugins {
    application
}

group = "com.thorg.build"
version = "1.0.0"

application {
    // [Main Method Ref](thorg://notes/mlvwuaf61x8jjawc8kfo6s2)
    // See diagram: [Sync Enum from Kotlin](thorg://notes/ggtbi59j7jlggyndkm6j6ol)
    mainClass.set("com.thorg.buildtime.Main")
}

kotlin {
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":asgardCore"))
                implementation(project(":thorgCore"))
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(project(":asgardMock"))
            }
        }
    }
}

tasks.named("build") {
    // Note ref: thorgBuildTime-run-task-ref](thorg://notes/8w53580sxj9afvbeel5npkh)
    finalizedBy("run")
}

