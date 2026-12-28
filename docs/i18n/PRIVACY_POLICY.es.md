# Política de Privacidad — WindE6B

**Fecha de Vigencia:** 28 de diciembre de 2026  
**Desarrollador:** Northfield Software LTD (Maani Singh)  
**Dirección:** 89 Queens Head Road, Birmingham, Reino Unido  
**Contacto:** maanindersinghsidhu@gmail.com  

## 1. Operación Offline y Almacenamiento Local
WindE6B realiza todos los cálculos de triángulo de viento E6B, descomposición de viento cruzado en pista, matemáticas de presión/densidad ISA y decodificación ICAO METAR/TAF 100% localmente en su dispositivo. Los perfiles de aeronaves, tramos de navlog y el historial de METAR decodificado se almacenan en una base de datos local Room y en las preferencias DataStore de su dispositivo.

## 2. Sincronización en la Nube y Inicio de Sesión con Google Opcionales
Iniciar sesión con Google es estrictamente opcional. Si elige iniciar sesión para sincronizar perfiles de aeronaves y navlogs entre dispositivos, WindE6B utiliza Google Credential Manager y Firebase Authentication (inquilino Identity Platform `wind-e6b-arzxg`) para almacenar únicamente sus registros de planificación de vuelo sincronizados en su ruta privada de Cloud Firestore de propietario (`/users/{uid}/...`).

## 3. Asistente de IA Pre-Vuelo Opcional
Cuando activa el Asistente Oral y Meteorológico de Pre-Vuelo Pro de IA, su cadena METAR/TAF ingresada y el resumen de ruta se envían a Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para generar su resumen de riesgos meteorológicos y preguntas de preparación oral. No se transmiten identificadores personales ni telemetría de ubicación.

## 4. Permisos y Anuncios
WindE6B solicita cero permisos confidenciales en tiempo de ejecución (sin acceso a ubicación, cámara, micrófono o contactos) y muestra cero anuncios o rastreadores publicitarios de terceros.

## 5. Eliminación de Datos
Puede eliminar tramos y perfiles locales en cualquier momento dentro de la aplicación, cerrar sesión en los Ajustes o solicitar la eliminación de datos sincronizados en la nube contactando a `maanindersinghsidhu@gmail.com`.