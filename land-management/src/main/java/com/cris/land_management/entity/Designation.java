
package com.cris.land_management.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "designations")
@Getter
@Setter
@NoArgsConstructor
public class Designation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "designation_name",
            nullable = false,
            unique = true,
            length = 50
    )
    private String designationName;

    @Column(length = 150)
    private String description;
}
