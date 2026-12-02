
package com.cris.land_management.dto;

import java.util.Set;

public class UserResponse {

    private Long id;
    private String username;
    private String fullName;
    private String email;
    private Boolean status;
    private Set<String> roles;
    private String designationName;

    public UserResponse() {
    }

    public UserResponse(
            Long id,
            String username,
            String fullName,
            String email,
            Boolean status,
            Set<String> roles,
            String designationName) {

        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.status = status;
        this.roles = roles;
        this.designationName = designationName;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Boolean getStatus() {
        return status;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public String getDesignationName() {
        return designationName;
    }
}
