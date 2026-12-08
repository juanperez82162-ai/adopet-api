-- =====================================================================
-- ADOPET - Base de datos del taller CES3 (PostgreSQL / Aurora PostgreSQL)
-- Version reducida del PPI ADOPET: 6 tablas principales.
-- Mismo estilo de Universitas: created_at, updated_at y deleted_at
-- (borrado logico: no se borra, se marca deleted_at).
-- =====================================================================

DROP TABLE IF EXISTS solicitudes_adopcion, mascotas, razas, especies, usuarios, perfiles CASCADE;

-- Actualiza updated_at solo cada vez que se modifica una fila
CREATE OR REPLACE FUNCTION fn_actualizar_updated_at() RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ---------------------------------------------------------------------
-- 1. perfiles: tipos de usuario del sistema
-- ---------------------------------------------------------------------
CREATE TABLE perfiles (
    id          SERIAL PRIMARY KEY,
    nombre      VARCHAR(50) NOT NULL UNIQUE,
    rol         VARCHAR(20) NOT NULL CHECK (rol IN ('STAFF', 'ADOPTANTE')),
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at  TIMESTAMP NULL
);

-- ---------------------------------------------------------------------
-- 2. usuarios: personal del albergue y adoptantes
-- ---------------------------------------------------------------------
CREATE TABLE usuarios (
    id                SERIAL PRIMARY KEY,
    documento         VARCHAR(20)  NOT NULL UNIQUE,
    perfil_id         INT          NOT NULL REFERENCES perfiles(id),
    nombres           VARCHAR(100) NOT NULL,
    apellidos         VARCHAR(100) NOT NULL,
    correo            VARCHAR(150) NOT NULL UNIQUE,
    contrasena        VARCHAR(100) NOT NULL,
    telefono          VARCHAR(20),
    direccion         VARCHAR(200),
    fecha_nacimiento  DATE         NOT NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at        TIMESTAMP    NULL,
    -- Regla: solo mayores de edad pueden registrarse
    CONSTRAINT ck_usuarios_mayor_edad CHECK (fecha_nacimiento <= CURRENT_DATE - INTERVAL '18 years')
);

-- ---------------------------------------------------------------------
-- 3. especies: perro, gato...
-- ---------------------------------------------------------------------
CREATE TABLE especies (
    id          SERIAL PRIMARY KEY,
    nombre      VARCHAR(30) NOT NULL UNIQUE,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at  TIMESTAMP NULL
);

-- ---------------------------------------------------------------------
-- 4. razas: cada raza pertenece a una especie
-- ---------------------------------------------------------------------
CREATE TABLE razas (
    id          SERIAL PRIMARY KEY,
    especie_id  INT         NOT NULL REFERENCES especies(id),
    nombre      VARCHAR(50) NOT NULL,
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at  TIMESTAMP   NULL,
    -- Regla: no se repite la misma raza dentro de una especie
    CONSTRAINT uq_razas_especie_nombre UNIQUE (especie_id, nombre)
);

-- ---------------------------------------------------------------------
-- 5. mascotas: animales del albergue
-- ---------------------------------------------------------------------
CREATE TABLE mascotas (
    id                            SERIAL PRIMARY KEY,
    nombre                        VARCHAR(50)  NOT NULL,
    raza_id                       INT          NOT NULL REFERENCES razas(id),
    sexo                          VARCHAR(10)  NOT NULL CHECK (sexo IN ('MACHO', 'HEMBRA')),
    tamanio                       VARCHAR(10)  NOT NULL CHECK (tamanio IN ('PEQUENO', 'MEDIANO', 'GRANDE')),
    edad_meses                    INT          NOT NULL CHECK (edad_meses BETWEEN 0 AND 360),
    compatible_ninos              BOOLEAN      NOT NULL DEFAULT FALSE,
    compatible_otras_mascotas     BOOLEAN      NOT NULL DEFAULT FALSE,
    tiene_necesidades_especiales  BOOLEAN      NOT NULL DEFAULT FALSE,
    descripcion_necesidades       VARCHAR(500),
    estado                        VARCHAR(20)  NOT NULL DEFAULT 'DISPONIBLE'
                                  CHECK (estado IN ('DISPONIBLE', 'EN_TRATAMIENTO', 'EN_PROCESO', 'ADOPTADA')),
    fecha_ingreso                 DATE         NOT NULL DEFAULT CURRENT_DATE,
    fecha_salida                  DATE,
    created_at                    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at                    TIMESTAMP    NULL,
    -- Regla: si tiene necesidades especiales, hay que describirlas
    CONSTRAINT ck_mascotas_necesidades CHECK (tiene_necesidades_especiales = FALSE OR descripcion_necesidades IS NOT NULL),
    -- Regla: no puede salir antes de haber ingresado
    CONSTRAINT ck_mascotas_fechas CHECK (fecha_salida IS NULL OR fecha_salida >= fecha_ingreso)
);

-- ---------------------------------------------------------------------
-- 6. solicitudes_adopcion: un usuario pide adoptar una mascota
-- ---------------------------------------------------------------------
CREATE TABLE solicitudes_adopcion (
    id                      SERIAL PRIMARY KEY,
    usuario_id              INT          NOT NULL REFERENCES usuarios(id),
    mascota_id              INT          NOT NULL REFERENCES mascotas(id),
    tiene_espacio_exterior  BOOLEAN      NOT NULL,
    experiencia_previa      BOOLEAN      NOT NULL,
    tiene_ninos_hogar       BOOLEAN      NOT NULL,
    tiene_otras_mascotas    BOOLEAN      NOT NULL,
    estado                  VARCHAR(20)  NOT NULL DEFAULT 'SOLICITUD'
                            CHECK (estado IN ('SOLICITUD', 'EN_REVISION', 'APROBADA', 'RECHAZADA', 'CANCELADA')),
    fecha_solicitud         DATE         NOT NULL DEFAULT CURRENT_DATE,
    fecha_resolucion        DATE,
    observaciones           VARCHAR(500),
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at              TIMESTAMP    NULL,
    CONSTRAINT ck_solicitudes_fechas CHECK (fecha_resolucion IS NULL OR fecha_resolucion >= fecha_solicitud)
);

-- Trigger de updated_at en todas las tablas
CREATE TRIGGER tr_perfiles_updated   BEFORE UPDATE ON perfiles             FOR EACH ROW EXECUTE FUNCTION fn_actualizar_updated_at();
CREATE TRIGGER tr_usuarios_updated   BEFORE UPDATE ON usuarios             FOR EACH ROW EXECUTE FUNCTION fn_actualizar_updated_at();
CREATE TRIGGER tr_especies_updated   BEFORE UPDATE ON especies             FOR EACH ROW EXECUTE FUNCTION fn_actualizar_updated_at();
CREATE TRIGGER tr_razas_updated      BEFORE UPDATE ON razas                FOR EACH ROW EXECUTE FUNCTION fn_actualizar_updated_at();
CREATE TRIGGER tr_mascotas_updated   BEFORE UPDATE ON mascotas             FOR EACH ROW EXECUTE FUNCTION fn_actualizar_updated_at();
CREATE TRIGGER tr_solicitudes_updated BEFORE UPDATE ON solicitudes_adopcion FOR EACH ROW EXECUTE FUNCTION fn_actualizar_updated_at();

-- =====================================================================
-- Datos de ejemplo
-- =====================================================================
INSERT INTO perfiles (nombre, rol) VALUES
    ('Admin', 'STAFF'),
    ('Practicante', 'STAFF'),
    ('Adoptante', 'ADOPTANTE'),
    ('Vetado', 'ADOPTANTE');

-- Contrasena de ejemplo para todos: poli2026 (guardada como hash MD5)
INSERT INTO usuarios (documento, perfil_id, nombres, apellidos, correo, contrasena, telefono, direccion, fecha_nacimiento) VALUES
    ('1001', 1, 'Laura',   'Gomez Rios',     'laura.gomez@belloanimal.org',   md5('poli2026'), '3001112233', 'Bello, Antioquia',     '1990-04-12'),
    ('1002', 2, 'Andres',  'Restrepo Mejia', 'andres.restrepo@belloanimal.org', md5('poli2026'), '3002223344', 'Bello, Antioquia',   '2001-09-30'),
    ('2001', 3, 'Camila',  'Ortiz Vargas',   'camila.ortiz@gmail.com',        md5('poli2026'), '3103334455', 'Medellin, Antioquia',  '1995-01-20'),
    ('2002', 3, 'Mateo',   'Arango Lopez',   'mateo.arango@gmail.com',        md5('poli2026'), '3114445566', 'Envigado, Antioquia',  '1988-07-05'),
    ('2003', 3, 'Valeria', 'Cardona Ruiz',   'valeria.cardona@gmail.com',     md5('poli2026'), '3125556677', 'Itagui, Antioquia',    '1999-11-18'),
    ('2004', 4, 'Jorge',   'Henao Diaz',     'jorge.henao@gmail.com',         md5('poli2026'), '3136667788', 'Copacabana, Antioquia','1985-03-02');

INSERT INTO especies (nombre) VALUES ('Perro'), ('Gato');

INSERT INTO razas (especie_id, nombre) VALUES
    (1, 'Mestizo'), (1, 'Criollo'), (1, 'Labrador'), (1, 'Golden Retriever'),
    (1, 'Pastor Aleman'), (1, 'Pitbull'), (1, 'Beagle'), (1, 'Poodle'),
    (1, 'Bulldog'), (1, 'Schnauzer'), (1, 'Chihuahua'), (1, 'Shih Tzu'),
    (2, 'Mestizo'), (2, 'Criollo'), (2, 'Siames'), (2, 'Persa'),
    (2, 'Angora'), (2, 'Bengali');

INSERT INTO mascotas (nombre, raza_id, sexo, tamanio, edad_meses, compatible_ninos, compatible_otras_mascotas,
                      tiene_necesidades_especiales, descripcion_necesidades, estado, fecha_ingreso, fecha_salida) VALUES
    ('Firulais', 1,  'MACHO',  'MEDIANO', 36, TRUE,  TRUE,  FALSE, NULL,                                'DISPONIBLE',     '2026-06-10', NULL),
    ('Luna',     11, 'HEMBRA', 'PEQUENO', 18, TRUE,  FALSE, FALSE, NULL,                                'DISPONIBLE',     '2026-08-02', NULL),
    ('Rocky',    6,  'MACHO',  'GRANDE',  48, FALSE, FALSE, FALSE, NULL,                                'DISPONIBLE',     '2026-05-21', NULL),
    ('Michi',    13, 'HEMBRA', 'PEQUENO', 10, TRUE,  TRUE,  FALSE, NULL,                                'DISPONIBLE',     '2026-09-15', NULL),
    ('Tom',      15, 'MACHO',  'PEQUENO', 60, TRUE,  TRUE,  TRUE,  'Diabetico, requiere insulina diaria', 'EN_TRATAMIENTO', '2026-07-01', NULL),
    ('Max',      3,  'MACHO',  'GRANDE',  24, TRUE,  TRUE,  FALSE, NULL,                                'EN_PROCESO',     '2026-04-11', NULL),
    ('Nala',     2,  'HEMBRA', 'MEDIANO', 30, TRUE,  TRUE,  FALSE, NULL,                                'ADOPTADA',       '2026-03-03', '2026-10-20'),
    ('Simba',    14, 'MACHO',  'PEQUENO', 8,  TRUE,  FALSE, FALSE, NULL,                                'DISPONIBLE',     '2026-11-05', NULL);

INSERT INTO solicitudes_adopcion (usuario_id, mascota_id, tiene_espacio_exterior, experiencia_previa, tiene_ninos_hogar,
                                  tiene_otras_mascotas, estado, fecha_solicitud, fecha_resolucion, observaciones) VALUES
    (3, 6, TRUE,  TRUE,  FALSE, FALSE, 'EN_REVISION', '2026-11-20', NULL,         'Visita al hogar programada'),
    (4, 7, TRUE,  TRUE,  TRUE,  TRUE,  'APROBADA',    '2026-10-01', '2026-10-20', 'Entregada con exito'),
    (5, 2, FALSE, FALSE, FALSE, FALSE, 'SOLICITUD',   '2026-12-01', NULL,         NULL),
    (6, 3, TRUE,  FALSE, TRUE,  FALSE, 'RECHAZADA',   '2026-11-10', '2026-11-12', 'Usuario con perfil vetado');