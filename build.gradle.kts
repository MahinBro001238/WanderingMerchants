plugins {
    java
}
group = "com.mahin"
version = "1.2.2"
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}
repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.citizensnpcs.co/repo")
    maven("https://repo.alessiodp.com/releases/")
    maven("https://jitpack.io")
}
dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.9-R0.1-SNAPSHOT")
    compileOnly("net.citizensnpcs:citizens-main:2.0.42-SNAPSHOT")
    compileOnly("com.github.Gypopo:EconomyShopGUI-API:1.11.0")
}
