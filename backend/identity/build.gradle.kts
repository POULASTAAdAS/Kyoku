plugins {
    kotlin("jvm")
    kotlin("plugin.spring")
    kotlin("plugin.jpa")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

group = "com.poulastaa.kyoku"
version = "1.0.0"
description = "identity"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
}

extra["springCloudVersion"] = "2025.0.0"

dependencies {
    implementation(project(":kyoku-response"))

    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    // Password hashing (BCrypt) without enabling Spring Security's default filter chain
    implementation("org.springframework.security:spring-security-crypto")

    // UUIDv7 generator
    implementation("com.github.f4b6a3:uuid-creator:6.0.0")

    // Asymmetric JWT (ES256) + JWKS
    implementation("com.nimbusds:nimbus-jose-jwt:10.0.2")

    // Google One-Tap / ID Token verification
    implementation("com.google.api-client:google-api-client:2.8.1")

    // Service discovery & config
    implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")
    implementation("org.springframework.cloud:spring-cloud-starter-config")

    // MySQL + JPA
    runtimeOnly("com.mysql:mysql-connector-j")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")

    // Redis (id:* namespace)
    implementation("org.springframework.boot:spring-boot-starter-data-redis")

    // RabbitMQ (notification events)
    implementation("org.springframework.boot:spring-boot-starter-amqp")

    // MinIO (presigned avatar upload URLs)
    implementation("io.minio:minio:8.5.17")

    developmentOnly("org.springframework.boot:spring-boot-devtools")

    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:${property("springCloudVersion")}")
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
