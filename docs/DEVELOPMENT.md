# Guía de desarrollo

## Antes de modificar código

1. Trabajar en una rama de función basada en la rama de desarrollo acordada.
2. Revisar el código y el historial reciente antes de reemplazar archivos.
3. Mantener los cambios pequeños y con un objetivo claro.
4. No modificar `main` directamente.

## Entorno

- JDK 17
- Gradle 8.11.1
- Android SDK compatible con compileSdk 35
- Kotlin y Jetpack Compose configurados por Gradle

## Compilación local

```bash
gradle assembleDebug
```

Para limpiar y compilar:

```bash
gradle clean assembleDebug
```

## Flujo de trabajo recomendado

1. Crear una rama con prefijo `feature/` o `fix/`.
2. Implementar una sola mejora o corrección por conjunto de commits.
3. Compilar con GitHub Actions.
4. Corregir todos los errores de compilación.
5. Probar el APK en Android.
6. Abrir un Pull Request con resumen, pruebas realizadas y limitaciones conocidas.
7. Integrar solo después de revisar el cambio.

## Convenciones de commits

Usar mensajes cortos y descriptivos:

- `feat: add frame duplication`
- `fix: preserve project FPS`
- `docs: update development guide`
- `build: adjust Android version`

## Archivos principales

- `app/src/main/java/com/eslainter/bluva/MainActivity.kt`: implementación actual de la aplicación.
- `app/build.gradle.kts`: configuración Android, versión y dependencias.
- `.github/workflows/build.yml`: compilación automatizada y artefactos.

## Reglas de seguridad del repositorio

- No subir claves, contraseñas, tokens ni archivos locales.
- No borrar ramas antiguas sin confirmar que sus cambios están integrados o respaldados.
- No declarar una versión estable solo porque el código se haya guardado en GitHub.
- Mantener los APK y diagnósticos generados fuera del historial del código fuente.
