package com.educapro.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway de EducaPro (puerto 8080).
 * El frontend SOLO conoce este servicio y usa sinonimos (mascaras) en vez de los nombres reales
 * de los microservicios. Las rutas y su reescritura estan en application.yml.
 */
@SpringBootApplication
public class ApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}

}
