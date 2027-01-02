# Registro de cambios

## 0.1.2 — En desarrollo

- Se corrigió la exportación de proyectos antiguos que todavía guardan dibujos en el formato de fotograma original.
- La exportación PNG ahora incluye imágenes importadas en las capas, respeta visibilidad y opacidad, y limpia recursos temporales al terminar.
- Se añadió la exportación de una hoja de sprites PNG transparente con todos los fotogramas; la escala se ajusta para mantener el tamaño máximo de imagen en 4096 px.
- Al insertar o eliminar fotogramas se conservan alineadas las marcas de sincronización labial.
- El fotograma inicial de reproducción se reajusta cuando cambia la posición de los fotogramas.
- Se mantiene la compatibilidad con proyectos existentes y el formato .bluva.

> Esta versión está en desarrollo. Requiere compilación y pruebas funcionales en Android antes de considerarse lista.

# Registro de cambios

## 0.0.10 — En desarrollo

- Se añadió un modo escritorio configurable desde Preferencias.
- Se añadieron temas claro, oscuro y sistema.
- Se añadieron seis colores de acento para personalizar la interfaz.
- Los ajustes de apariencia y modo escritorio se guardan entre sesiones.
- Se reorganizó el editor para permitir ocultar y mostrar timeline, pincel y capas.
- En modo escritorio, los paneles se pueden mover y redimensionar.
- El lienzo queda despejado por defecto: timeline visible; pincel y capas ocultos.
- Se actualizó versionCode a 7 y versionName a 0.0.10.

> Esta versión todavía requiere compilación y pruebas funcionales en dispositivo.

## 0.0.9 — En desarrollo

- La relación de aspecto se elige al crear el proyecto.
- Los ajustes de cuadrícula, onion skin y cámara permanecen dentro del editor.
- Preferencias queda temporalmente desactivado y muestra un aviso sobre una próxima actualización.
- La línea de tiempo móvil se reorganiza en filas compactas por capa y celdas por fotograma.
- Se actualizó versionCode a 6 y versionName a 0.0.9.

> Esta versión requiere compilación y pruebas funcionales antes de considerarse lista.

## 0.0.8 — En desarrollo

- Se reconstruyó el espacio de trabajo de animación y el sistema de capas/fotogramas.
- Se corrigió el manejo de trazos para conservar dibujos entre acciones y fotogramas.

> Estos cambios requieren pruebas en dispositivo.
