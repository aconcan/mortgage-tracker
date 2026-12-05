buildscript {
    dependencies {
        classpath("org.flywaydb:flyway-database-postgresql:12.4.0")
    }
}

plugins {
    kotlin("jvm") version "2.3.21"
    kotlin("plugin.spring") version "2.3.21"
    id("org.springframework.boot") version "4.1.1"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.flywaydb.flyway") version "12.4.0"
    id("org.jooq.jooq-codegen-gradle") version "3.21.7"
    id("com.diffplug.spotless") version "8.1.0"
}

group = "aconcan"
version = "0.0.1-SNAPSHOT"
description = "mortgage-tracker"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

val dbUrl = System.getenv("DB_URL") ?: "jdbc:postgresql://localhost:5432/app"
val dbUser = System.getenv("DB_USER") ?: "app"
val dbPassword = System.getenv("DB_PASSWORD") ?: "app"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("tools.jackson.module:jackson-module-kotlin")

    runtimeOnly("org.postgresql:postgresql")

    jooqCodegen("org.postgresql:postgresql")
    implementation("org.jooq:jooq")
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("io.arrow-kt:arrow-core:2.2.1")

    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("io.kotest:kotest-runner-junit5:6.0.7")
    testImplementation("io.kotest:kotest-extensions-spring:6.0.7")
    testImplementation("io.kotest:kotest-assertions-arrow:6.0.7")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xannotation-default-target=param-property")
    }
}

flyway {
    url = dbUrl
    user = dbUser
    password = dbPassword
    locations = arrayOf("filesystem:src/main/resources/db/migration")
    cleanDisabled = true
}

jooq {
    configuration {
        jdbc {
            driver = "org.postgresql.Driver"
            url = dbUrl
            user = dbUser
            password = dbPassword
        }
        generator {
            database {
                name = "org.jooq.meta.postgres.PostgresDatabase"
                inputSchema = "public"
                excludes = "flyway_schema_history"
            }
            target {
                packageName = "mortgageTracker.jooq"
            }
        }
    }
}

// Schema changes flow: migrations -> live DB -> generated jOOQ classes -> compiled Kotlin
tasks.named("jooqCodegen") {
    dependsOn("flywayMigrate")
    inputs.dir("src/main/resources/db/migration")
}

tasks.named("compileKotlin") {
    dependsOn("jooqCodegen")
}

// Host-only: needs Docker, so it won't work inside the sandboxed Ralph container
tasks.register<Exec>("dbReset") {
    group = "database"
    description = "Stop local Postgres, delete its data volume, and start it fresh"
    commandLine("sh", "-c", "docker compose down -v && docker compose up -d --wait")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

spotless {
    kotlin {
        target("src/**/*.kt")
        targetExclude("src/**/jooq/**/*.kt")
        ktlint()
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint()
    }
}
