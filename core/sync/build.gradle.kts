import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                api(projects.core.model)
                api(projects.core.database)
                api(projects.core.network)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.koin.core)
            }
        }

        val jvmSharedMain by creating {
            dependsOn(commonMain)
        }

        val androidMain by getting {
            dependsOn(jvmSharedMain)
            dependencies {
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.work.runtime)
                implementation(libs.koin.android)
            }
        }

        val desktopMain by getting {
            dependsOn(jvmSharedMain)
        }

        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

android {
    namespace = "com.mtgmanager.core.sync"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

tasks.register<JavaExec>("seedCatalog") {
    group = "mtgmanager"
    description = "Pre-downloads Scryfall Bulk + MTGJSON prices + FX rates into catalog.db before launching the app"
    val desktopCompilation = kotlin.jvm("desktop").compilations.getByName("main")
    classpath = files(
        desktopCompilation.output.allOutputs,
        desktopCompilation.runtimeDependencyFiles,
    )
    mainClass.set("com.mtgmanager.core.sync.SeedCatalogCliKt")
}
