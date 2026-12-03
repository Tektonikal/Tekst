import dev.kikugie.loomx.LoomCompatDependencyExtension
import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    java
    id("dev.kikugie.loom-back-compat")
}

val stonecutter = extensions.getByName("stonecutter") as StonecutterBuildExtension
val mc = stonecutter.current.version
stonecutter.properties.tags(mc)

val modVersion = property("mod.version") as String
val mcCompat = property("mod.mc_compat") as String
// -Ptekst.pack=true: run in run-pack-<version>, a full OneClient modpack
val packRun = findProperty("tekst.pack") == "true"
val javaVersion = if (stonecutter.current.parsed >= "26.1") 25 else 21

group = "tektonikal.tekst"
version = "$modVersion+$mc"
base.archivesName = "tekst"

repositories {
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
    exclusiveContent {
        forRepository { maven("https://repo.polyfrost.org/releases") { name = "Polyfrost" } }
        filter { includeGroup("org.polyfrost.oneconfig") }
    }
    exclusiveContent {
        forRepository { maven("https://repo.sleeping.town") { name = "Sleeping Town" } }
        filter { includeGroup("folk.sisby") }
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
    toolchain { languageVersion = JavaLanguageVersion.of(javaVersion) }
}

val loom = extensions.getByName<LoomGradleExtensionAPI>("loom")

val main = sourceSets.getByName("main")
val dev = sourceSets.create("dev") {
    compileClasspath += main.compileClasspath + main.output
    runtimeClasspath += main.runtimeClasspath + main.output
}
loom.mods.register("tekst") { sourceSet(main) }
loom.mods.register("tekst_dev") { sourceSet(dev) }

dependencies {
    minecraft("com.mojang:minecraft:${property("deps.minecraft")}")
    dependencies.extensions.getByType<LoomCompatDependencyExtension>().applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")
    compileOnly("org.jspecify:jspecify:1.0.0")
    modCompileOnly("maven.modrinth:sodium:${property("deps.sodium")}") { isTransitive = false }
    for (module in listOf(
        "config",
        "config-impl"
    )) compileOnly("org.polyfrost.oneconfig:$module:1.8.0") { isTransitive = false }
    modCompileOnly("maven.modrinth:polydium:${property("deps.polydium")}") { isTransitive = false }
    modCompileOnly("maven.modrinth:sciophobia:${property("deps.sciophobia")}") { isTransitive = false }
    if (stonecutter.current.parsed < "26.1") modCompileOnly("maven.modrinth:yacl:${property("deps.yacl")}") {
        isTransitive = false
    }
    else compileOnly("folk.sisby:kaleido-config:0.3.3+1.3.2") { isTransitive = false }
}

findProperty("dev.mods")?.toString()?.takeIf { !packRun }?.let { mods ->
    val devMods = configurations.create("devMods") { isTransitive = false }
    (mods.split(",") + "sodium:${property("deps.sodium")}" + "polydium:${property("deps.polydium")}").forEach {
        dependencies.add(
            "devMods",
            "maven.modrinth:$it"
        )
    }
    val copyDevMods = tasks.register<Sync>("copyDevMods") {
        from(devMods)
        into(rootProject.file("run-$mc/mods"))
    }
    tasks.matching { it.name == "runClient" }.configureEach { dependsOn(copyDevMods) }
}

val awSkip = if (stonecutter.current.parsed < "26.2") listOf("ImageDataHolder") else listOf()
val awNamespace = if (stonecutter.current.parsed < "26.1") "named" else "official"
fun awLine(line: String): String? =
    if (awSkip.any { it in line }) null else line.replace("accessWidener v2 official", "accessWidener v2 $awNamespace")

val accessWidener = layout.buildDirectory.file("tekst.accesswidener").get().asFile.apply {
    parentFile.mkdirs()
    writeText(
        rootProject.file("src/main/resources/tekst.accesswidener").readLines().mapNotNull(::awLine).joinToString("\n")
    )
}
loom.accessWidenerPath.set(accessWidener)

loom.runs.configureEach {
    runDir(if (packRun) "../../run-pack-$mc" else if (mc == "26.3") "../../run-oneclient" else "../../run-$mc")
    source(dev)
    for (name in listOf("tekst.disable", "tekst.stress", "tekst.bake", "tekst.mesh", "tekst.stringQuads")) {
        findProperty(name)?.let { property(name, it.toString()) }
    }
    findProperty("tekst.world")?.let { programArgs("--quickPlaySingleplayer", it.toString()) }
    findProperty("tekst.jfr")?.let {
        vmArg("-XX:StartFlightRecording=delay=${findProperty("tekst.jfrDelay") ?: "25"}s,duration=40s,settings=profile,filename=$it")
    }
}

tasks.withType<ProcessResources>().configureEach {
    val expansions =
        mapOf("version" to project.version.toString(), "mc_compat" to mcCompat, "java" to javaVersion.toString())
    inputs.properties(expansions)
    inputs.property("awSkip", awSkip)
    inputs.property("awNamespace", awNamespace)
    filesMatching("fabric.mod.json") { expand(expansions) }
    filesMatching("tekst.accesswidener") { filter { line -> awLine(line) } }
    filesMatching("*.mixins.json") { filter { line -> line.replace("JAVA_25", "JAVA_$javaVersion") } }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE")) { rename { "${it}_tekst" } }
}
