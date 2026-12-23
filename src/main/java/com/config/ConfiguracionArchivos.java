package com.example.demo.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ConfiguracionArchivos implements WebMvcConfigurer {

    @Value("${app.upload-dir:uploads}")
    private String carpeta;

    // Permite abrir las imágenes guardadas desde el navegador:
    // http://localhost:8080/uploads/nombre-de-la-imagen.jpg
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        Path ruta = Paths.get(carpeta).toAbsolutePath().normalize();

        try {
            Files.createDirectories(ruta);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se pudo crear la carpeta de imágenes: " + ruta, e);
        }

        String ubicacion = ruta.toUri().toString();

        if (!ubicacion.endsWith("/")) {
            ubicacion += "/";
        }

        registry
                .addResourceHandler("/uploads/**")
                .addResourceLocations(ubicacion);
    }
}