plugins {
	kotlin("jvm") version "2.3.21"
    kotlin("plugin.spring") version "2.3.21"
    id("org.springframework.boot") version "4.1.1"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.jooq.jooq-codegen-gradle") version "3.20.11"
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
	testImplementation("io.kotest.extensions:kotest-assertions-arrow:2.0.0")

	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict", "-Xannotation-default-target=param-property")
	}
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
}
