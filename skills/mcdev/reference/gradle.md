# Gradle para Minecraft Java (Groovy DSL)

Siempre `build.gradle` (Groovy), nunca `.kts` salvo petición explícita. Build directo:
`gradle build` (sin wrapper si falta, según entorno). Artefacto en `build/libs/`.

## Estructura de proyecto

```
miplugin/
├── build.gradle
├── settings.gradle
├── gradle.properties
└── src/
    ├── main/java/com/example/plugin/...     ← código
    ├── main/resources/                       ← plugin.yml/paper-plugin.yml, config.yml
    └── test/java/...                          ← tests (cuando aplique)
```

`settings.gradle` mínimo:
```groovy
rootProject.name = 'miplugin'
```

`gradle.properties` (centraliza versiones):
```properties
group=com.example
version=1.0.0
mcVersion=1.21.4
javaVersion=21
org.gradle.jvmargs=-Xmx1g
org.gradle.caching=true
```

## Repositorios

```groovy
repositories {
    mavenCentral()
    maven { url = 'https://repo.papermc.io/repository/maven-public/' }              // Paper / Folia / Velocity
    maven { url = 'https://hub.spigotmc.org/nexus/content/repositories/snapshots/' } // Spigot
    maven { url = 'https://oss.sonatype.org/content/repositories/snapshots' }        // Bungee
    maven { url = 'https://repo.extendedclip.com/content/repositories/placeholderapi/' } // PlaceholderAPI
    // FAWE: https://intellectualsites.github.io/maven-releases/
}
```
Añade solo los repos que uses. No incluyas repos muertos por inercia.

## Dependencias (API en `compileOnly`)

La API del server la provee el server en runtime → `compileOnly`, **no** la metas en el jar.

```groovy
dependencies {
    compileOnly 'io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT'   // o spigot-api / folia-api
    // libs que SÍ van dentro del jar → implementation (+ shadow + relocate):
    implementation 'com.zaxxer:HikariCP:5.1.0'
    // soft-depend de otro plugin → compileOnly y declarar en plugin.yml:
    compileOnly 'me.clip:placeholderapi:2.11.6'
    testImplementation 'org.junit.jupiter:junit-jupiter:5.10.2'
}
```

## Toolchain (versión de Java)

```groovy
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21) // según mcVersion → ver platforms.md
    }
}
```
Toolchain es preferible a `sourceCompatibility` porque fuerza el JDK correcto aunque el sistema
tenga otro. Mantén Java alineado con la versión de MC objetivo.

## Shading + relocation (cuando empaquetas libs)

Plugin maintenido: **`com.gradleup.shadow`** (8.3.x+; sucesor de johnrengelman). Imprescindible
**relocar** toda lib embebida para evitar choques con otros plugins que traigan la misma dependencia.

```groovy
plugins {
    id 'java'
    id 'com.gradleup.shadow' version '8.3.5'
}

shadowJar {
    archiveClassifier = ''                 // reemplaza el jar normal
    relocate 'com.zaxxer.hikari', 'com.example.plugin.libs.hikari'
    minimize()                             // opcional: poda clases no usadas
}

build.dependsOn shadowJar
```
- **Siempre relocar.** Un HikariCP/Adventure/Gson sin relocar puede romper otro plugin o el server.
- `minimize()` reduce tamaño pero puede podar clases cargadas por reflection; si una lib usa
  reflection (drivers JDBC, etc.), exclúyela del minimize o no lo uses.
- No shades la API del server (es `compileOnly`).

## run-paper — server de pruebas desde Gradle (opcional, muy útil)

```groovy
plugins {
    id 'xyz.jpenilla.run-paper' version '2.3.1'
}
tasks.runServer {
    minecraftVersion('1.21.4')
}
```
`gradle runServer` levanta un Paper limpio con tu plugin cargado. Para iterar sin copiar el jar a
mano. (Existe `run-velocity`/`run-waterfall` análogos para proxies.)

## NMS / internals — solo si es estrictamente necesario

Para tocar `net.minecraft` usa **`io.papermc.paperweight.userdev`** (mojmap, Paper 1.20.5+):
```groovy
plugins {
    id 'io.papermc.paperweight.userdev' version '1.7.4'
}
dependencies {
    paperweight.paperDevBundle('1.21.4-R0.1-SNAPSHOT')
}
tasks.assemble { dependsOn(reobfJar) } // si el server usa spigot mappings; en mojmap no hace falta
```
Avisa siempre: NMS ata el plugin a una versión exacta y multiplica el mantenimiento. Evítalo si la
API pública resuelve el caso (CLAUDE.md: evitar multi-version NMS pesado salvo petición).

## Comandos de build

```bash
gradle build           # compila, testea, empaqueta
gradle shadowJar       # jar con libs relocadas
gradle runServer       # server de pruebas (run-paper)
gradle test            # solo tests
gradle clean build     # build limpia
```
Jar final en `build/libs/`. Si hay shadow con `archiveClassifier=''`, ese es el jar a desplegar.
