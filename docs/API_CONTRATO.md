# Contrato de API – Pulso (Salud y Bienestar)

Este documento describe los endpoints requeridos por la aplicación móvil **Pulso** para conectarse al backend.

## Configuración Base
- **URL Base (`ApiConfig.BASE_URL`)**: Debe configurarse en `com.example.pulsoappmovil.data.remote.ApiConfig`. Si está vacía (`""`), la app opera 100% de manera local. Si tiene una URL válida (ej. `https://api.pulso.app/`), `USE_BACKEND` se activa a `true`.
- **Autenticación**: Todas las peticiones protegidas deben incluir la cabecera `Authorization: Bearer <token_de_sesion>`.

---

## Endpoints

### 1. Autenticación y Sesión

#### Registrar Usuario / Cuidador
- **Método**: `POST`
- **Ruta**: `/api/auth/register`
- **Cuerpo (JSON)**:
  ```json
  {
    "name": "María Pérez",
    "email": "cuidado@pulso.app",
    "pass": "Password123*"
  }
  ```
- **Respuesta Exitosa (200 OK / 201 Created)**:
  ```json
  {
    "token": "eyJhbGciOiJIUzI1Ni...",
    "message": "Usuario registrado exitosamente"
  }
  ```
- **Pantalla que lo usa**: [LoginScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/LoginScreen.kt)

#### Iniciar Sesión
- **Método**: `POST`
- **Ruta**: `/api/auth/login`
- **Cuerpo (JSON)**:
  ```json
  {
    "email": "cuidado@pulso.app",
    "pass": "Password123*"
  }
  ```
- **Respuesta Exitosa (200 OK)**:
  ```json
  {
    "token": "eyJhbGciOiJIUzI1Ni...",
    "message": "Inicio de sesión exitoso"
  }
  ```
- **Pantalla que lo usa**: [LoginScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/LoginScreen.kt)

#### Cerrar Sesión
- **Método**: `POST`
- **Ruta**: `/api/auth/logout`
- **Cabecera**: `Authorization: Bearer <token>`
- **Respuesta Exitosa (200 OK)**: `204 No Content` o vacío.
- **Pantalla que lo usa**: [AlertConfigScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/AlertConfigScreen.kt)

---

### 2. Perfil del Paciente

#### Consultar Perfil
- **Método**: `GET`
- **Ruta**: `/api/patient/profile`
- **Respuesta Exitosa (200 OK)**:
  ```json
  {
    "name": "Elena Martínez",
    "age": 72,
    "bloodType": "O+",
    "conditions": "Diabetes tipo 2"
  }
  ```
- **Pantalla que lo usa**: [HomeScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/HomeScreen.kt), [EmergencyScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/EmergencyScreen.kt)

#### Actualizar Perfil
- **Método**: `PUT`
- **Ruta**: `/api/patient/profile`
- **Cuerpo (JSON)**: Igual al objeto `PatientProfileDto`.
- **Respuesta Exitosa (200 OK)**: `200 OK`

---

### 3. Contactos de Emergencia

#### Listar Contactos
- **Método**: `GET`
- **Ruta**: `/api/contacts`
- **Respuesta Exitosa (200 OK)**:
  ```json
  [
    {
      "id": "1",
      "name": "Servicios de Emergencia",
      "role": "Emergencias",
      "phone": "911",
      "isPrimary": false
    },
    {
      "id": "2",
      "name": "María González",
      "role": "Familiar (Hija)",
      "phone": "+52 55 1234 5678",
      "isPrimary": true
    }
  ]
  ```
- **Pantalla que lo usa**: [AlertConfigScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/AlertConfigScreen.kt), [EmergencyScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/EmergencyScreen.kt)

#### Crear Contacto
- **Método**: `POST`
- **Ruta**: `/api/contacts`
- **Cuerpo (JSON)**: Objeto `ContactDto` (sin id o con id generado).
- **Respuesta Exitosa (201 Created)**: Objeto `ContactDto` creado con su `id`.

#### Borrar Contacto
- **Método**: `DELETE`
- **Ruta**: `/api/contacts/{id}`
- **Respuesta Exitosa (200 OK)**: `200 OK`

#### Marcar como Principal
- **Método**: `PUT`
- **Ruta**: `/api/contacts/{id}/primary`
- **Respuesta Exitosa (200 OK)**: `200 OK`

---

### 4. Medicamentos y Tomas

#### Listar Medicamentos
- **Método**: `GET`
- **Ruta**: `/api/medications`
- **Respuesta Exitosa (200 OK)**:
  ```json
  [
    {
      "id": "101",
      "name": "Losartán",
      "dose": "50 mg",
      "time": "08:00 AM",
      "note": "Con alimentos",
      "period": "MAÑANA",
      "dayLabel": "Lun",
      "isTaken": false
    }
  ]
  ```
- **Pantalla que lo usa**: [MedicationsScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/MedicationsScreen.kt)

#### Crear Medicamento
- **Método**: `POST`
- **Ruta**: `/api/medications`
- **Cuerpo (JSON)**: Objeto `MedicationDto`.
- **Respuesta Exitosa (201 Created)**: Objeto `MedicationDto` creado.

#### Borrar Medicamento
- **Método**: `DELETE`
- **Ruta**: `/api/medications/{id}`
- **Respuesta Exitosa (200 OK)**: `200 OK`

#### Marcar Toma
- **Método**: `POST`
- **Ruta**: `/api/medications/{id}/take?taken=true`
- **Respuesta Exitosa (200 OK)**: `200 OK`

---

### 5. Lecturas de Salud (Health Connect / Smartwatch)

#### Enviar Lectura de Salud
- **Método**: `POST`
- **Ruta**: `/api/health/readings`
- **Cuerpo (JSON)**:
  ```json
  {
    "timestamp": 1732000000000,
    "heartRate": 72,
    "spo2": 97.5,
    "steps": 4500,
    "sleepMinutes": 450
  }
  ```
- **Pantalla que lo usa**: [HomeScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/HomeScreen.kt), [HealthHistoryScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/HealthHistoryScreen.kt)

#### Consultar Lecturas por Rango
- **Método**: `GET`
- **Ruta**: `/api/health/readings?range=DAY` (`DAY`, `WEEK`, `MONTH`)
- **Respuesta Exitosa (200 OK)**: Lista de `HealthReadingDto`.

---

### 6. Alertas y Acciones de Emergencia

#### Enviar Alerta
- **Método**: `POST`
- **Ruta**: `/api/alerts`
- **Cuerpo (JSON)**:
  ```json
  {
    "id": "alt_1",
    "title": "Frecuencia cardíaca elevada",
    "message": "Se registraron 118 BPM",
    "severity": "CRITICAL",
    "timestamp": 1732000000000
  }
  ```
- **Pantalla que lo usa**: [EmergencyScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/EmergencyScreen.kt)

#### Listar Alertas
- **Método**: `GET`
- **Ruta**: `/api/alerts`
- **Respuesta Exitosa (200 OK)**: Lista de `AlertDto`.

#### Registrar Acción de Emergencia (SOS / WhatsApp / 911)
- **Método**: `POST`
- **Ruta**: `/api/emergency/actions`
- **Cuerpo (JSON)**:
  ```json
  {
    "actionType": "WHATSAPP_GPS",
    "contactPhone": "+525512345678",
    "latitude": 20.6597,
    "longitude": -103.3496,
    "timestamp": 1732000000000
  }
  ```
- **Pantalla que lo usa**: [EmergencyScreen.kt](file:///C:/Users/Ivan%20Machuca/Documents/Pulsoappmovil/app/src/main/java/com/example/pulsoappmovil/ui/screens/EmergencyScreen.kt)

---

## Códigos de Error Comunes
- `400 Bad Request`: Parámetros inválidos.
- `401 Unauthorized`: Token de sesión ausente o expirado.
- `404 Not Found`: Recurso no encontrado.
- `500 Internal Server Error`: Error del servidor. (La app captura el fallo, opera localmente y muestra un aviso amable sin cerrarse).
