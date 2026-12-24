plugins {
    id("java")
    id("maven-publish")
    id("io.deepmedia.tools.deployer") version "0.16.0"
    `java-library`
}

val winterVersion: String by project

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://oss.sonatype.org/content/repositories/snapshots/")
    maven("https://repo.kryptonmc.org/releases")
    maven("https://repo.spongepowered.org/maven/")
}

java {
    withJavadocJar()
    withSourcesJar()
}

deployer {
    signing {
        key.set(secret("winterSigningKey"))
        password.set(secret("winterSigningPassphrase"))
    }

    content {
        component {
            fromJava()
        }
    }

    projectInfo {
        description.set("The framework to make plugin creation easier than ever.")
        url.set("https://github.com/thewinterframework/configuration")
        license(MIT)

        groupId.set(group.toString())
        scm.fromGithub("thewinterframework", "configuration")
        developer("Diego Cardenas", "diego.cardenas.v06@gmail.com")
        artifactId.set(project.name)
    }

    centralPortalSpec {
        signing.key.set(secret("winterSigningKey"))
        signing.password.set(secret("winterSigningPassphrase"))
        auth.user.set(secret("winterRepositoryUsername"))
        auth.password.set(secret("winterRepositoryPassword"))
    }
}

dependencies {
    // Core
    compileOnlyApi("com.thewinterframework:core:$winterVersion")
    annotationProcessor("com.thewinterframework:core:$winterVersion")

    annotationProcessor("com.google.auto.service:auto-service:1.1.1")

    // Configurate
    compileOnlyApi("org.spongepowered:configurate-yaml:4.2.0")

    // Tests
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testImplementation("org.slf4j:slf4j-api:2.0.16")
    testImplementation("org.spongepowered:configurate-yaml:4.2.0")
    testImplementation("com.thewinterframework:core:$winterVersion")
    testImplementation("net.kyori:adventure-text-minimessage:4.18.0")
    testRuntimeOnly("net.kyori:adventure-text-serializer-legacy:4.18.0")
    testRuntimeOnly("net.kyori:adventure-text-serializer-plain:4.18.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    systemProperty("configuration.test.classpath", sourceSets.test.get().runtimeClasspath.asPath)
    environment("WINTER_CONFIG_TEST_VALUE", "test-secret")
    environment("WINTER_CONFIG_TEST_PORT", "25570")
    environment("WINTER_CONFIG_TEST_ENABLED", "true")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}
