# Bluva

**Bluva** es un proyecto de aplicación Android para animación 2D cuadro por cuadro.

> Proyecto en desarrollo. La versión 0.0.6 está en construcción y todavía necesita compilación y pruebas antes de considerarse estable.

## Estado actual

- Plataforma: Android
- Lenguaje: Kotlin
- Interfaz: Jetpack Compose
- Sistema de compilación: Gradle
- Versión en desarrollo: 0.0.6

## Estructura del repositorio

```
Bluva/
├── .github/
│   └── workflows/       # Automatización y compilaciones
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/eslainter/bluva/
│           └── MainActivity.kt
├── docs/                # Documentación del proyecto
├── .gitignore
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── README.md
```

## Ramas

| Rama | Uso |
|---|---|
| `main` | Rama principal; no usar para trabajo experimental |
| `redesign/launcher-0.0.4` | Base de la interfaz rediseñada |
| `feature/bluva-0.0.6-animation-engine` | Desarrollo del motor de animación 0.0.6 |

El trabajo nuevo debe hacerse en una rama de función. Cuando esté revisado y compilado, se integra mediante un Pull Request.

## Compilar

Desde la raíz del proyecto, con JDK 17 y Android SDK configurado:

```bash
gradle assembleDebug
```

El APK de depuración se genera en:

```
app/build/outputs/apk/debug/app-debug.apk
```

También se puede ejecutar la compilación desde **GitHub → Actions → Bluva - Build and Diagnostics**.

## Documentación

- [Guía de desarrollo](docs/DEVELOPMENT.md)
- [Hoja de ruta](docs/ROADMAP.md)
- [Registro de cambios](docs/CHANGELOG.md)

## Estado de calidad

Los cambios de desarrollo no se consideran listos para instalar hasta que GitHub Actions termine correctamente y se prueben en un dispositivo Android.
