package org.yassine.requestservice;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.yassine.requestservice.entities.CustomerRequest;
import org.yassine.requestservice.enums.InstallationType;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.enums.RequestType;
import org.yassine.requestservice.repositories.CustomerRequestRepository;

import java.util.List;

@EnableJpaAuditing
@EnableMethodSecurity
@SpringBootApplication
public class RequestServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RequestServiceApplication.class, args);
    }

    @Bean
    public CommandLineRunner start(CustomerRequestRepository crr) {
        return args -> {
            if (crr.count() > 0) {
                return;
            }

            List<CustomerRequest> requests = List.of(
                    CustomerRequest.builder()
                            .clientId(101L)
                            .requestType(RequestType.INSTALLATION)
                            .installationType(InstallationType.SOLAR_GRID_INJECTION)
                            .city("Casablanca")
                            .siteAddress("Bd d'Anfa, Résidence Atlas, Étage 4")
                            .description("Installation photovoltaïque 10 kWc pour entrepôt logistique.")
                            .status(RequestStatus.SUBMITTED)
                            .build(),

                    CustomerRequest.builder()
                            .clientId(204L)
                            .assignedProjectManagerId(12L)
                            .requestType(RequestType.MAINTENANCE)
                            .city("Rabat")
                            .siteAddress("Quartier Agdal, Rue Oued Ziz, N° 18")
                            .description("Baisse de rendement observée depuis 3 jours, diagnostic requis.")
                            .status(RequestStatus.SUBMITTED)
                            .build(),

                    CustomerRequest.builder()
                            .clientId(309L)
                            .assignedProjectManagerId(7L)
                            .requestType(RequestType.INSTALLATION)
                            .installationType(InstallationType.SOLAR_PUMPING)
                            .city("Marrakech")
                            .description("Audit énergétique annuel du système de climatisation.")
                            .status(RequestStatus.ASSIGNED_TO_PROJECT_MANAGER)
                            .build()
            );

            crr.saveAll(requests);
        };
    }
}
