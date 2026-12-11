# FixITQ - Sistema de Reporte de Incidencias en Campus

## 1. Título y Datos del Proyecto
* **Aplicación:** FixITQ (Reporte de Incidencias ITQ)
* **PRD Seleccionado:** Opción 2 - Sistema de Reporte de Incidencias en Campus
* **Estudiante:** [Jose Alejandro Garcia Gomez] - No. Control: 24141354
* **Asignatura:** Tópicos Avanzados de Programación (SCD-1027)
* **Institución:** TecNM Campus Querétaro
* **Periodo:** Agosto - Diciembre 2026

## 2. Visión General y Roles
FixITQ permite a la comunidad tecnológica reportar fallas de infraestructura, mantenimiento o servicios dentro del campus en tiempo real mediante evidencia fotográfica y geolocalización.
* **Rol Estudiante / Docente:** Creación de reportes con foto y ubicación GPS, consulta de historial y recepción de notificaciones sobre el estatus.
* **Rol Administrador / Mantenimiento:** Visualización general de incidencias, actualización de estados (Pendiente, En proceso, Resuelto) y gestión de reportes.

## 3. Matriz de Requisitos Técnicos
* **Arquitectura:** MVVM (Model-View-ViewModel) en Java con LiveData / ViewModel.
* **Autenticación:** Firebase Authentication (Correo y contraseña / control de roles).
* **Persistencia NoSQL y Storage:** Cloud Firestore para almacenamiento de reportes y Firebase Storage para fotografías.
* **Ubicación / GPS:** Google Play Services Location para geolocalización exacta en el campus.
* **Notificaciones:** Firebase Cloud Messaging (FCM).

## 4. Demostración Visual
*(Coloca aquí tus capturas de pantalla subiéndolas a una carpeta `docs/` o arrastrándolas directamente al editor de GitHub)*
* Pantalla de Login / Registro
* Formulario de Nuevo Reporte (Cámara + GPS)
* Listado y Detalle de Incidencias

## 5. Instrucciones de Compilación y Ejecución
1. **Prerrequisitos:** Android Studio (Ladybug o superior), JDK 17, SDK mínimo Android 8.0 (API 26).
2. Clonar el repositorio:
   ```bash
   git clone [https://github.com/l24141354-byte/Reporte-Incidencias-ITQ.git](https://github.com/l24141354-byte/Reporte-Incidencias-ITQ.git)
