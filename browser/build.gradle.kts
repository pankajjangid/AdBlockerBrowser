import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

group = "com.adfree"
version = "0.1.0"

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

android {
    namespace = "com.adfree.browser"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/LICENSE*",
        )
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = project.group.toString()
            artifactId = "browser"
            version = project.version.toString()

            afterEvaluate { from(components["release"]) }

            pom {
                name.set("AdFreeBrowser")
                description.set(
                    "Reusable Android library wrapping GeckoView with runtime-installed " +
                        "uBlock Origin plus an EasyList fallback."
                )
                url.set("https://github.com/pankajjangid/AdBlockerBrowser")
                licenses {
                    license {
                        name.set("Mozilla Public License 2.0")
                        url.set("https://www.mozilla.org/en-US/MPL/2.0/")
                    }
                }
                developers {
                    developer {
                        id.set("pankajjangid")
                        name.set("Pankaj Kumar Jangid")
                        email.set("pankaj0619@gmail.com")
                    }
                }
                scm {
                    url.set("https://github.com/pankajjangid/AdBlockerBrowser")
                    connection.set("scm:git:https://github.com/pankajjangid/AdBlockerBrowser.git")
                    developerConnection.set("scm:git:ssh://git@github.com/pankajjangid/AdBlockerBrowser.git")
                }
            }
        }
    }
    repositories {
        mavenLocal()
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)

    implementation(libs.mozac.concept.engine)
    implementation(libs.mozac.browser.engine.gecko)
    implementation(libs.mozac.feature.session)
    implementation(libs.mozac.feature.webcompat)
    // GeckoView (geckoview-omni variant) pulled transitively by browser-engine-gecko

    implementation(libs.okhttp)
    implementation(libs.coroutines.android)

    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.mockk.android)
}
