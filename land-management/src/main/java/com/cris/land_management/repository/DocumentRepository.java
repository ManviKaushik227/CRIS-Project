//package com.cris.land_management.repository;
//
//import com.cris.land_management.entity.Document;
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.Query;
//import org.springframework.data.repository.query.Param;
//
//import java.util.List;
//
//public interface DocumentRepository extends JpaRepository<Document, Long> {
//
//    boolean existsByWayleave_Id(Long wayleaveId);
//
//    @Query("""
//        SELECT d FROM Document d
//        WHERE (:documentType IS NULL OR LOWER(d.documentType) = LOWER(:documentType))
//        AND (:landAssetId IS NULL OR d.landAsset.id = :landAssetId)
//        AND (:landAcquisitionId IS NULL OR d.landAcquisition.id = :landAcquisitionId)
//        AND (:encroachmentId IS NULL OR d.encroachment.id = :encroachmentId)
//        AND (:wayleaveId IS NULL OR d.wayleave.id = :wayleaveId)
//        ORDER BY d.uploadedAt DESC
//    """)
//    List<Document> searchDocuments(
//            @Param("documentType") String documentType,
//            @Param("landAssetId") Long landAssetId,
//            @Param("landAcquisitionId") Long landAcquisitionId,
//            @Param("encroachmentId") Long encroachmentId,
//            @Param("wayleaveId") Long wayleaveId
//    );
//}



package com.cris.land_management.repository;

import com.cris.land_management.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DocumentRepository extends
        JpaRepository<Document, Long>,
        JpaSpecificationExecutor<Document> {

    boolean existsByWayleave_Id(Long wayleaveId);
}
