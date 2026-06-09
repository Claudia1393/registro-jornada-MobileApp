# Contexto del Proyecto: Control de Acceso Local (Android)

## 🎯 Objetivo
Desarrollar una aplicación nativa de Android para el control de fichaje y asistencia laboral de uso 100% local (sin servidores ni nube), optimizada para un solo dispositivo.

## 🛠️ Stack Tecnológico Estricto
- **Lenguaje:** Kotlin (versiones modernas, funciones de alcance, Coroutines y Flow).
- **UI:** Jetpack Compose con **Material 3** (Diseño moderno, componentes nativos).
- **Base de Datos:** Room (Capa de abstracción sobre SQLite local).
- **Arquitectura:** MVVM (Model-View-ViewModel) limpia, estructurada por capas y pantallas.

## 📁 Arquitectura de Carpetas Obligatoria
El agente debe respetar y mantener el código dentro de esta estructura:
- `data/local/`: Contiene `AppDatabase.kt`, `JornadaDao.kt` y `JornadaEntity.kt`.
- `data/repository/`: Contiene `JornadaRepository.kt`.
- `ui/screens/home/`: Pantalla principal con cronómetro/botones (`HomeScreen.kt`, `HomeViewModel.kt`).
- `ui/screens/calendar/`: Vista mensual (`CalendarScreen.kt`, `CalendarViewModel.kt`).
- `ui/screens/history/`: Historial y edición (`HistoryScreen.kt`, `HistoryViewModel.kt`).
- `ui/components/`: Componentes visuales reutilizables (Botones, Tarjetas).
- `ui/navigation/`: Control de pestañas inferiores (`AppNavigation.kt`).
- `util/`: Utilidades como formateadores de tiempo y exportador CSV (`DateTimeUtils.kt`, `CsvExporter.kt`).

## ⚠️ Reglas de Comportamiento para el Agente (OpenCode Rules)
1. **No XML:** Está terminantemente prohibido generar archivos de diseño en XML o usar componentes antiguos de `View`. Todo debe ser composable.
2. **Operaciones Asíncronas:** Toda consulta a la base de datos a través del DAO debe ser reactiva usando `Flow` para lecturas o funciones `suspend` con Coroutines para escrituras/actualizaciones.
3. **Manejo del Tiempo:** El tiempo trabajado y las pausas deben gestionarse mediante Timestamps (`Long` en milisegundos) para evitar desajustes si el sistema operativo pausa el hilo de la app.
4. **Independencia de Código:** No mezcles lógica de negocio (cálculos de horas) dentro de los archivos de interfaz (`*Screen.kt`). Todo cálculo debe vivir en el `ViewModel` o en `util/`.
5. **Formato de Archivos:** Antes de modificar un archivo existente, lee su contenido para asegurar la continuidad de los paquetes (`package com.tuusuario...`) e importaciones.
