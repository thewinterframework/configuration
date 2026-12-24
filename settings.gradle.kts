pluginManagement {
    includeBuild("build-logic")
}

// A single module on purpose: splitting it would change the published `configuration` artifact that plugins depend on.
rootProject.name = "configuration"
