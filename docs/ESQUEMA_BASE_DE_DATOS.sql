-- =====================================================================
-- Esquema de Base de Datos SQL (PostgreSQL / MySQL) – Pulso (Salud y Bienestar)
-- =====================================================================

CREATE DATABASE pulso_db;
\c pulso_db;

-- 1. Tabla de Usuarios / Cuidadores
CREATE TABLE usuarios (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    email VARCHAR(150) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Tabla de Pacientes (Adultos Mayores)
CREATE TABLE pacientes (
    id SERIAL PRIMARY KEY,
    usuario_id INT REFERENCES usuarios(id) ON DELETE CASCADE,
    nombre VARCHAR(150) NOT NULL,
    edad INT NOT NULL,
    tipo_sangre VARCHAR(10) NOT NULL,
    condiciones TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. Tabla de Contactos de Emergencia
CREATE TABLE contactos (
    id SERIAL PRIMARY KEY,
    paciente_id INT REFERENCES pacientes(id) ON DELETE CASCADE,
    nombre VARCHAR(150) NOT NULL,
    rol VARCHAR(100) NOT NULL,
    telefono VARCHAR(30) NOT NULL,
    es_principal BOOLEAN DEFAULT FALSE,
    es_default BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. Tabla de Medicamentos
CREATE TABLE medicamentos (
    id SERIAL PRIMARY KEY,
    paciente_id INT REFERENCES pacientes(id) ON DELETE CASCADE,
    nombre VARCHAR(150) NOT NULL,
    dosis VARCHAR(50) NOT NULL,
    hora VARCHAR(20) NOT NULL,
    nota TEXT,
    periodo VARCHAR(20) NOT NULL, -- 'MAÑANA', 'TARDE', 'NOCHE'
    dia_etiqueta VARCHAR(10) NOT NULL, -- 'Lun', 'Mar', etc.
    is_taken BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. Tabla de Lecturas de Salud (Smartwatch / Health Connect)
CREATE TABLE lecturas_salud (
    id SERIAL PRIMARY KEY,
    paciente_id INT REFERENCES pacientes(id) ON DELETE CASCADE,
    timestamp BIGINT NOT NULL,
    heart_rate INT,
    spo2 NUMERIC(5,2),
    steps BIGINT,
    sleep_minutes BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. Tabla de Alertas Automáticas
CREATE TABLE alertas (
    id SERIAL PRIMARY KEY,
    paciente_id INT REFERENCES pacientes(id) ON DELETE CASCADE,
    titulo VARCHAR(200) NOT NULL,
    mensaje TEXT NOT NULL,
    severidad VARCHAR(20) NOT NULL, -- 'CRITICAL', 'WARNING', 'INFO'
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 7. Tabla de Acciones de Emergencia (SOS / WhatsApp / 911)
CREATE TABLE acciones_emergencia (
    id SERIAL PRIMARY KEY,
    paciente_id INT REFERENCES pacientes(id) ON DELETE CASCADE,
    accion_tipo VARCHAR(50) NOT NULL,
    contacto_telefono VARCHAR(30) NOT NULL,
    latitud NUMERIC(10, 8),
    longitud NUMERIC(11, 8),
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Índices recomendados para optimización de consultas
CREATE INDEX idx_lecturas_paciente_timestamp ON lecturas_salud(paciente_id, timestamp);
CREATE INDEX idx_alertas_paciente ON alertas(paciente_id, timestamp);
CREATE INDEX idx_medicamentos_paciente ON medicamentos(paciente_id, dia_etiqueta);
CREATE INDEX idx_contactos_paciente ON contactos(paciente_id);

-- =====================================================================
-- Guía Corta "Cómo Conectar":
-- 1. Desplegar esta base de datos en PostgreSQL / MySQL.
-- 2. Configurar la URL de tu API REST en ApiConfig.kt:
--    `ApiConfig.BASE_URL = "https://api.tu-servidor.com/"`
-- 3. La app automáticamente activará `USE_BACKEND = true` y enviará
--    las peticiones HTTP con autenticación Bearer Token.
-- =====================================================================
