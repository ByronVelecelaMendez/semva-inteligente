-- Crea el usuario y las bases de datos de SEMVA en PostgreSQL.
-- Ejecutar UNA vez, con el usuario administrador (postgres):
--   psql -U postgres -f scripts/crear_base.sql
-- Antes de ejecutarlo, cambia CAMBIA_ESTA_CLAVE por la contrasena que quieras usar
-- y escribe la misma en backend/db.properties.

CREATE USER semva WITH PASSWORD 'CAMBIA_ESTA_CLAVE';
CREATE DATABASE semva OWNER semva;
CREATE DATABASE semva_test OWNER semva;   -- base aparte para las pruebas automaticas
