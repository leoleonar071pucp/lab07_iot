# 🚲 BiciPUCP - Guía de Despliegue y Uso

## Estructura del Proyecto

```
IOT-LAB07/
├── eureka-server/          ← Microservicio 1: Servidor de Descubrimiento
├── pucp-validador-service/ ← Microservicio 2: Validador de Código/PIN
├── orquestador-service/    ← Microservicio 3: Orquestador (Puerto 8080)
└── BiciPUCP-Android/       ← Aplicación Android
```

## PASO 1: Prerrequisitos

- Java 17 instalado
- Maven instalado (o usar el wrapper incluido)
- Android Studio instalado
- Una cuenta de Firebase (gratis)

---

## PASO 2: Configurar Firebase

1. Ve a [console.firebase.google.com](https://console.firebase.google.com)
2. Crea un nuevo proyecto → "BiciPUCP"
3. Agrega una app Android con el paquete: `pe.edu.pucp.bicipucp`
4. Descarga el archivo `google-services.json`
5. Coloca ese archivo en: `BiciPUCP-Android/app/google-services.json`
6. En la consola de Firebase habilita:
   - **Authentication** → Método: Correo/Contraseña → Habilitar
   - **Firestore Database** → Crear base de datos → Modo de prueba
   - **Storage** → Empezar → Modo de prueba

---

## PASO 3: Levantar los Microservicios (en orden)

> ⚠️ Deben levantarse **en el orden indicado**. Espera que cada uno inicie antes de arrancar el siguiente.

### Terminal 1 – Eureka Server
```bash
cd eureka-server
mvn spring-boot:run
```
Verificar en el navegador: http://localhost:8761

### Terminal 2 – Validador Service
```bash
cd pucp-validador-service
mvn spring-boot:run
```
Verificar que aparece en Eureka como: `PUCP-VALIDADOR-SERVICE`

### Terminal 3 – Orquestador Service
```bash
cd orquestador-service
mvn spring-boot:run
```
Verificar que aparece en Eureka como: `ORQUESTADOR-SERVICE`

### Probar con Postman (opcional)
```
POST http://localhost:8080/bici/solicitar-desbloqueo
Content-Type: application/json

{
  "codigo": "20201234",
  "pin": "1234"
}
```
**Respuesta esperada (200 OK):**
```json
{
  "iot_auth_token": "ABCDEF12345678",
  "timestamp_aprobacion": 1719264000000,
  "codigo": "20201234",
  "mensaje": "Desbloqueo aprobado..."
}
```

---

## PASO 4: Configurar la IP en la App Android

1. En la computadora del profesor, abre CMD y escribe:
   ```
   ipconfig
   ```
2. Busca la **Dirección IPv4** (ej: `192.168.1.15`)
3. Abre el archivo: `BiciPUCP-Android/app/src/main/java/pe/edu/pucp/bicipucp/network/AppConfig.java`
4. Cambia esta línea:
   ```java
   public static final String BASE_URL = "http://192.168.1.100:8080";
   ```
   Por tu IP real:
   ```java
   public static final String BASE_URL = "http://192.168.1.15:8080";
   ```

---

## PASO 5: Compilar e Instalar el APK

1. Abre `BiciPUCP-Android/` en Android Studio
2. Haz clic en **Sync Project with Gradle Files**
3. Conecta tu celular o usa el emulador
4. Haz clic en ▶️ **Run**

---

## Reglas de Validación

| Campo | Regla |
|-------|-------|
| Código PUCP | Exactamente 8 dígitos, debe empezar con "20" |
| PIN Candado | Exactamente 4 dígitos, sin números consecutivos repetidos |

**Ejemplos válidos:**
- Código: `20201234` ✅
- PIN: `1234` ✅, `1324` ✅

**Ejemplos inválidos:**
- Código: `19201234` ❌ (no empieza en "20")
- PIN: `1124` ❌ (11 es repetido consecutivo)

---

## Flujo de la Aplicación

```
[Registro] → POST /bici/solicitar-desbloqueo
              └── 200 OK → Firebase Auth + Firestore → MainActivity
              └── 400 Error → Mostrar mensaje de error

[MainActivity] → Leer Firestore → Calcular tiempo restante
                └── >0s → CountDownTimer (120s)
                └── 0s  → Mostrar "Expirado" + botón Reactivar

[Mi Carné IoT] → Leer Firestore → Mostrar datos
                └── Seleccionar foto → Firebase Storage → Actualizar Firestore
```
