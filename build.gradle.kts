plugins {
    java
    application
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "com.wellnest"
version = "1.0.0"

repositories {
    mavenCentral()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    // Akka Typed
    implementation("com.typesafe.akka:akka-actor-typed_2.13:2.8.5")
    implementation("com.typesafe.akka:akka-cluster-typed_2.13:2.8.5")
    implementation("com.typesafe.akka:akka-serialization-jackson_2.13:2.8.5")
    
    // Logging
    implementation("ch.qos.logback:logback-classic:1.4.11")
    implementation("com.typesafe.akka:akka-slf4j_2.13:2.8.5")
    
    // HTTP Client for OpenAI API
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.15.2")
    
    // Test dependencies
    testImplementation("com.typesafe.akka:akka-actor-testkit-typed_2.13:2.8.5")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")
    testImplementation("org.assertj:assertj-core:3.24.2")
}

application {
    mainClass.set("com.wellnest.cli.TerminalApp")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
}

// Task to run wellness node
tasks.register<JavaExec>("runWellnessNode") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.wellnest.cluster.WellnessNodeMain")
    args = listOf("2551")
}

// Task to run productivity node
tasks.register<JavaExec>("runProductivityNode") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.wellnest.cluster.ProductivityNodeMain")
    args = listOf("2552")
}

// Task to run terminal app
tasks.register<JavaExec>("runTerminalApp") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.wellnest.cli.TerminalApp")
    standardInput = System.`in`
}

// Task to run messaging patterns demo
tasks.register<JavaExec>("runMessagingDemo") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.wellnest.examples.MessagingPatternsDemo")
}
