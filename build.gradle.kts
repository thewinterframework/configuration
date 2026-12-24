plugins {
    id("winter.java-conventions")
    id("winter.publish-conventions")
}

repositories {
    mavenLocal()
}

dependencies {
    // Core
    compileOnlyApi(libs.winter.core)
    annotationProcessor(libs.winter.core)

    annotationProcessor(libs.auto.service)

    // Configurate
    compileOnlyApi(libs.configurate.yaml)

    // Tests
    testImplementation(libs.slf4j.api)
    testImplementation(libs.configurate.yaml)
    testImplementation(libs.winter.core)
    testImplementation(libs.winter.test)
    testAnnotationProcessor(libs.winter.core)
    testAnnotationProcessor(sourceSets.main.get().output)
    testAnnotationProcessor(libs.configurate.yaml)
    testImplementation(libs.minimessage)
    testRuntimeOnly(libs.kyori.legacy)
    testRuntimeOnly(libs.kyori.text)
}

tasks.test {
    systemProperty(
        "configuration.test.classpath",
        sourceSets.test
            .get()
            .runtimeClasspath.asPath,
    )
    environment("WINTER_CONFIG_TEST_VALUE", "test-secret")
    environment("WINTER_CONFIG_TEST_PORT", "25570")
    environment("WINTER_CONFIG_TEST_ENABLED", "true")
}
