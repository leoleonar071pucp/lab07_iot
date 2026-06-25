# Arquitectura del Sistema

## 1. Patrón Arquitectónico Global
El patrón arquitectónico global que se está aplicando en la solución de este laboratorio es el **Patrón de Microservicios con Descubrimiento de Servicios (Service Discovery)** y **Orquestación**.

**¿Por qué?**
Porque el sistema está dividido en componentes independientes y débilmente acoplados: un microservicio dedicado a la validación (`pucp-validador-service`) y un microservicio orquestador (`orquestador-service`). Ambos se registran y descubren mutuamente a través de un servidor central de descubrimiento (`eureka-server`), lo que permite escalabilidad, resiliencia y desacoplamiento de direcciones IP fijas entre los servicios de backend. Además, el orquestador actúa como un punto central que coordina y agrega los resultados de las validaciones individuales antes de responder al cliente móvil.

## 2. Restricción "Stateless" del Validador
El microservicio validador (`pucp-validador-service`) cumple con la restricción **"Stateless"** (sin estado) del estándar RESTful porque no guarda ni mantiene ningún contexto de sesión o estado del cliente entre diferentes peticiones HTTP. 

Cada solicitud que recibe en sus endpoints (`/validar/alumno/{codigo}` y `/validar/candado/{pin}`) contiene toda la información necesaria (el código o el pin) para ser procesada y comprendida de forma independiente. El servidor simplemente evalúa los parámetros de entrada y devuelve una respuesta en tiempo real, sin depender de variables guardadas previamente en memoria ni de un contexto de sesión.
