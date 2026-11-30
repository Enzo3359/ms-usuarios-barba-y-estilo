CREATE TABLE usuarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    correo VARCHAR(255) NOT NULL,
    contrasena_hash VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL,
    CONSTRAINT uk_usuarios_correo UNIQUE (correo)
);

CREATE TABLE barberos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    telefono VARCHAR(50),
    especialidad VARCHAR(255),
    descripcion TEXT,
    imagen_url VARCHAR(500),
    notificaciones BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_barberos_usuario UNIQUE (usuario_id),
    CONSTRAINT fk_barberos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

CREATE TABLE propietarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    telefono VARCHAR(50),
    notificaciones BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_propietarios_usuario UNIQUE (usuario_id),
    CONSTRAINT fk_propietarios_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);
