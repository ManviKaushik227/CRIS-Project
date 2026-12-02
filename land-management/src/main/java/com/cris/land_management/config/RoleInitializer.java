
package com.cris.land_management.config;

import com.cris.land_management.entity.Role;
import com.cris.land_management.repository.RoleRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RoleInitializer {

    @Bean
    public CommandLineRunner initializeRoles(
            RoleRepository roleRepository) {

        return args -> {
            createRole(roleRepository, "ADMIN",
                    "System Administrator");

            createRole(roleRepository, "OFFICER",
                    "Land Management Officer");

            createRole(roleRepository, "VIEWER",
                    "Read Only User");
        };
    }

    private void createRole(
            RoleRepository repository,
            String roleName,
            String description) {

        if (!repository.existsByRoleName(roleName)) {

            Role role = new Role();
            role.setRoleName(roleName);
            role.setDescription(description);

            repository.save(role);

            System.out.println(roleName + " role created.");
        }
    }
}
