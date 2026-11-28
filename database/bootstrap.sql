-- Execute no psql conectado como administrador a um banco existente.
-- A instrução \password solicita a senha sem gravá-la neste arquivo.
CREATE ROLE endpoint_manager LOGIN;
\password endpoint_manager
CREATE DATABASE endpoint_manager OWNER endpoint_manager;
