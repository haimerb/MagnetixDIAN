-- Renombrar columna destinatarios_json a destinatarios en alerta_analytics
ALTER TABLE alerta_analytics RENAME COLUMN destinatarios_json TO destinatarios;
