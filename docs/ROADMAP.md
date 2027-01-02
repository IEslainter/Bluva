# Hoja de ruta

Este documento separa las metas de desarrollo de las funciones que ya han sido verificadas.

## Versión 0.0.6 — Motor de animación

### En curso
- [x] Guardar FPS en cada proyecto.
- [x] Guardar herramienta, color, tamaño del pincel y estado de onion skin por proyecto.
- [x] Mejorar el avance de reproducción usando el reloj de fotogramas de Compose.
- [ ] Reconstruir y validar el historial de deshacer/rehacer.
- [ ] Revisar creación, duplicación, selección y eliminación de fotogramas.
- [ ] Validar el guardado y recuperación de todos los datos.
- [ ] Integrar las fuentes Fredoka y Nunito.
- [ ] Compilar y probar en un dispositivo Android.

### Criterio para considerar lista la versión
- La compilación de GitHub Actions termina correctamente.
- Los proyectos conservan sus ajustes de forma independiente.
- Los dibujos y fotogramas sobreviven al cierre y reapertura.
- La reproducción respeta el FPS configurado.
- Las operaciones de la línea de tiempo y el historial funcionan de forma consistente.

## Después de 0.0.6

Las nuevas funciones se añadirán cuando el motor básico esté estable y probado. No se marcarán tareas como terminadas sin una prueba real.
