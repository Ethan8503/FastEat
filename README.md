@"
# FastEat - Pedidos Anticipados para Cafetería

## 1. Título y Datos del Proyecto
- **Aplicación:** FastEat
- **PRD seleccionado:** 4. FastEat: Pedidos Anticipados para Cafetería (Firestore, Storage, Geofencing, FCM)
- **Estudiante:** [Luis Etan Perez Garcia 241410184]
- **Asignatura:** Tópicos Avanzados de Programación (SCD-1027)
- **Institución:** TecNM Campus Querétaro
- **Periodo escolar:** Agosto - Diciembre 2026

## 2. Visión General y Roles
- **Problema que resuelve:** Agiliza los pedidos anticipados en la cafetería del ITQ, evitando filas y avisando al estudiante cuando su orden está lista para recoger.
- **Roles de usuario:**
    - **Cliente / Estudiante:** Consulta el menú, realiza pedidos anticipados y recibe avisos del estado de su pedido.
    - **Administrador / Cafetería:** Agrega o edita productos del menú y gestiona las órdenes recibidas.

## 3. Matriz de Requisitos Técnicos
- **Persistencia NoSQL y Storage:** Cloud Firestore (productos y pedidos en tiempo real) y Firebase Storage (imágenes del menú).
- **Ubicación / Geofencing:** Detección de proximidad alrededor de la cafetería del ITQ.
- **Notificaciones (FCM):** Notificaciones push mediante Firebase Cloud Messaging (`EatMessagingService`) y alertas locales de pedido listo.
- **Arquitectura:** Aplicación Android en Kotlin con Jetpack Compose y backend serverless en Firebase Functions.

## 4. Demostración Visual
[Agrega aquí capturas de pantalla del emulador AVD o dispositivo físico guardadas en una carpeta como screenshots/]

## 5. Instrucciones de Compilación y Ejecución
- **Prerrequisitos:** Android Studio, JDK 17, Android 8.0+ (API 26+).
- **Clonar y abrir:** Clona `https://github.com/Ethan8503/FastEat.git`, abre la carpeta del proyecto en Android Studio y sincroniza Gradle.
- **Firebase:** Asegúrate de contar con `app/google-services.json` en el módulo de aplicación.

## 6. Ejecución de Pruebas
- **Pruebas unitarias (JUnit 4):** ``./gradlew test``
- **Pruebas de interfaz (Espresso):** ``./gradlew connectedDebugAndroidTest``

## 7. Cuentas de Prueba (Demo Accounts)
- **Cuenta Estudiante:** [luisetan72gmail.com/ 123456]
- **Cuenta Administrador:** [l24140184@gmailcom / 123456]
  "@ | Out-File -FilePath README.md -Encoding utf8