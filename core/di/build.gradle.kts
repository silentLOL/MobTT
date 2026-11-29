plugins {
    id("bat.kmp.library")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.koin.core)
        implementation(project(":core:network"))
        implementation(project(":core:platform"))
        implementation(project(":core:preferences"))
        implementation(project(":core:ratings-central"))
        implementation(project(":core:xttv"))
        implementation(project(":domain:app"))
        implementation(project(":domain:club"))
        implementation(project(":domain:rating"))
        implementation(project(":domain:review-prompt"))
        implementation(project(":domain:user"))
    }
}

kotlin {
    sourceSets.commonTest.dependencies {
        implementation(project(":core:fake-directory"))
    }
}
