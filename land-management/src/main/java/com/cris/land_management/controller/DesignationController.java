package com.cris.land_management.controller;

import com.cris.land_management.entity.Designation;
import com.cris.land_management.repository.DesignationRepository;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/designations")
public class DesignationController {

    private final DesignationRepository designationRepository;

    public DesignationController(
            DesignationRepository designationRepository) {
        this.designationRepository = designationRepository;
    }

    @GetMapping
    public List<Designation> getAllDesignations() {
        return designationRepository.findAll();
    }
}