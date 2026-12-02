package com.cris.land_management.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One surveyed boundary of a land asset.
 *
 * A land asset can have many boundaries over time (version 1, 2, 3 ...). Exactly one of them
 * is marked current, which is the one shown on the map. Older versions stay as history.
 *
 * The polygon itself lives in a PostGIS column called "geom". That column is NOT mapped here
 * on purpose: GisSchemaInitializer adds it at startup, and BoundaryGeoRepository reads and writes
 * it with native PostGIS SQL. This class exists so Hibernate creates the table and the
 * foreign key to land assets, and so other code can query boundaries with JPQL.
 */
@Entity
@Table(
        name = "land_boundaries",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_land_boundaries_asset_version",
                columnNames = {"land_asset_id", "version_no"}))
public class LandBoundary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "land_asset_id", nullable = false)
    private LandAsset landAsset;

    @Column(name = "version_no", nullable = false)
    private Integer versionNo;

    @Column(name = "is_current", nullable = false)
    private Boolean currentFlag;

    @Column(name = "survey_date")
    private LocalDate surveyDate;

    @Column(length = 50)
    private String source;

    @Column(length = 1000)
    private String remarks;

    @Column(name = "geometry_type", length = 30)
    private String geometryType;

    @Column(name = "area_sqm")
    private Double areaSqm;

    @Column(name = "perimeter_m")
    private Double perimeterM;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public LandAsset getLandAsset() {
        return landAsset;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public Boolean getCurrentFlag() {
        return currentFlag;
    }

    public LocalDate getSurveyDate() {
        return surveyDate;
    }

    public String getSource() {
        return source;
    }

    public String getRemarks() {
        return remarks;
    }

    public String getGeometryType() {
        return geometryType;
    }

    public Double getAreaSqm() {
        return areaSqm;
    }

    public Double getPerimeterM() {
        return perimeterM;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
