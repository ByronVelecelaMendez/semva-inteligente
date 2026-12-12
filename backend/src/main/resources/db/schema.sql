-- SEMVA Inteligente - Esquema de la base de datos (PostgreSQL)
-- Tablas del Manual de Analisis y Diseno: NODO, VARIABLE, LECTURA, UMBRAL, ALERTA.
-- El script se puede ejecutar varias veces sin duplicar datos.

CREATE TABLE IF NOT EXISTS nodo (
    id_nodo    SERIAL PRIMARY KEY,
    nombre     VARCHAR(50)  NOT NULL UNIQUE,
    ubicacion  VARCHAR(100),
    estado     VARCHAR(10)  NOT NULL DEFAULT 'ACTIVO'
               CHECK (estado IN ('ACTIVO', 'INACTIVO'))
);

CREATE TABLE IF NOT EXISTS variable (
    id_variable SERIAL PRIMARY KEY,
    nombre      VARCHAR(50)  NOT NULL UNIQUE,
    unidad      VARCHAR(10)  NOT NULL,
    rango_min   NUMERIC(10,2) NOT NULL,
    rango_max   NUMERIC(10,2) NOT NULL,
    CHECK (rango_min < rango_max)
);

CREATE TABLE IF NOT EXISTS lectura (
    id_lectura  BIGSERIAL PRIMARY KEY,
    id_nodo     INTEGER       NOT NULL REFERENCES nodo(id_nodo),
    id_variable INTEGER       NOT NULL REFERENCES variable(id_variable),
    valor       NUMERIC(10,2) NOT NULL,
    fecha_hora  TIMESTAMP     NOT NULL,
    -- RNF-02: no pueden existir dos lecturas del mismo nodo, variable y momento
    CONSTRAINT uq_lectura UNIQUE (id_nodo, id_variable, fecha_hora)
);
CREATE INDEX IF NOT EXISTS idx_lectura_fecha ON lectura (fecha_hora);

CREATE TABLE IF NOT EXISTS umbral (
    id_umbral   SERIAL PRIMARY KEY,
    id_variable INTEGER       NOT NULL UNIQUE REFERENCES variable(id_variable),
    minimo      NUMERIC(10,2) NOT NULL,
    maximo      NUMERIC(10,2) NOT NULL,
    CHECK (minimo < maximo)
);

CREATE TABLE IF NOT EXISTS alerta (
    id_alerta   BIGSERIAL PRIMARY KEY,
    id_lectura  BIGINT      NOT NULL UNIQUE REFERENCES lectura(id_lectura) ON DELETE CASCADE,
    tipo        VARCHAR(5)  NOT NULL CHECK (tipo IN ('BAJA', 'ALTA')),
    mensaje     VARCHAR(200) NOT NULL,
    fecha_hora  TIMESTAMP   NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_alerta_fecha ON alerta (fecha_hora);

-- Datos iniciales: tres variables y cinco nodos (documento de proyecto)
INSERT INTO variable (nombre, unidad, rango_min, rango_max) VALUES
    ('Temperatura', '°C',  -10,    60),
    ('Humedad',     '%',     0,   100),
    ('Luminosidad', 'lux',   0, 100000)
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO nodo (nombre, ubicacion) VALUES
    ('Nodo 1', 'Por definir'),
    ('Nodo 2', 'Por definir'),
    ('Nodo 3', 'Por definir'),
    ('Nodo 4', 'Por definir'),
    ('Nodo 5', 'Por definir')
ON CONFLICT (nombre) DO NOTHING;
