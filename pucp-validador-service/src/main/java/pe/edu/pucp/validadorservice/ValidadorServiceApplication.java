package pe.edu.pucp.validadorservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class ValidadorServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ValidadorServiceApplication.class, args);
	}

}
