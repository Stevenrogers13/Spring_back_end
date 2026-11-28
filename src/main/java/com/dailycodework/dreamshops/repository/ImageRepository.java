package com.dailycodework.dreamshops.repository;

import com.dailycodework.dreamshops.model.Image;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ImageRepository extends JpaRepository<Image, Long> {

    /** Metadata only: never loads the image bytes when listing products. */
    interface ImageSummary {
        Long getId();

        String getFileName();

        Long getProductId();
    }

    @Query("select i.id as id, i.fileName as fileName, i.product.id as productId "
            + "from Image i where i.product.id in :productIds order by i.id")
    List<ImageSummary> findSummariesByProductIds(@Param("productIds") Collection<Long> productIds);

    long countByProductId(Long productId);
}
