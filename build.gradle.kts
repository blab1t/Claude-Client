import net.fabricmc.loom.task.RemapJarTask

plugins {
    java
    id("gg.essential.loom") version "0.10.0.+"
    id("dev.architectury.architectury-pack200") version "0.1.3"
}

// The premium/ folder is a separate private repo. Without it this is just the public client.
// Pass -Ppublic to ignore it, e.g. to run the public client from a premium checkout.
val hasPremium = file("premium/src").exists() && !project.hasProperty("public")

java.toolchain.languageVersion.set(JavaLanguageVersion.of(8))

loom {
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
    }
    runConfigs.remove(runConfigs.getByName("server"))
}

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")
    testImplementation("junit:junit:4.13.2")
}

// Forge 1.8.9 only finds mcmod.info when it sits next to the classes.
sourceSets.main {
    output.setResourcesDir(java.classesDirectory)
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.processResources {
    inputs.property("version", version)
    filesMatching("mcmod.info") { expand("version" to version) }
}

// Both editions need this, NoHurtCam does nothing without it.
val corePlugin = mapOf(
    "FMLCorePlugin" to "dev.claudeclient.core.ClaudeClientCorePlugin",
    "FMLCorePluginContainsFMLMod" to "true"
)

tasks.jar {
    manifest.attributes(corePlugin)
    archiveClassifier.set("public-dev")
    destinationDirectory.set(layout.buildDirectory.dir("devlibs"))
}
tasks.named<RemapJarTask>("remapJar") {
    archiveClassifier.set("public")
    input.set(tasks.jar.flatMap { it.archiveFile })
}

if (hasPremium) {
    val main = sourceSets.main.get()
    val premium = sourceSets.create("premium") {
        java.setSrcDirs(listOf("premium/src/main/java"))
        resources.setSrcDirs(listOf("premium/src/main/resources"))
        compileClasspath += main.output + main.compileClasspath
    }
    // Only affects runClient; the public jar is built from the main source set alone.
    dependencies { runtimeOnly(premium.output) }

    val premiumDevJar = tasks.register<Jar>("premiumDevJar") {
        manifest.attributes(corePlugin)
        archiveClassifier.set("premium-dev")
        destinationDirectory.set(layout.buildDirectory.dir("devlibs"))
        from(main.output, premium.output)
    }
    val remapPremiumJar = tasks.register<RemapJarTask>("remapPremiumJar") {
        archiveClassifier.set("premium")
        dependsOn(premiumDevJar)
        input.set(premiumDevJar.flatMap { it.archiveFile })
    }
    tasks.assemble { dependsOn(remapPremiumJar) }
}

// Minecraft 1.8.9 only starts on Java 8, even when Gradle itself runs on something newer.
tasks.withType<JavaExec>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}
