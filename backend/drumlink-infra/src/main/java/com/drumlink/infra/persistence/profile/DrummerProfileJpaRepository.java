package com.drumlink.infra.persistence.profile;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.drumlink.domain.profile.DrummerProfile;
import com.drumlink.domain.profile.Genre;

public interface DrummerProfileJpaRepository extends JpaRepository<DrummerProfile, Long> {

    Optional<DrummerProfile> findByUserId(Long userId);

    @Query("select profile from DrummerProfile profile where profile.isPublic = true")
    List<DrummerProfile> findPublicProfiles();

    @Query("""
            select distinct profile
            from DrummerProfile profile
            left join profile.genres genre
            where profile.isPublic = true
              and (:region is null or profile.region = :region)
              and (:genre is null or genre = :genre)
              and (:minCareerYears is null or profile.careerYears >= :minCareerYears)
            order by profile.id desc
            """)
    List<DrummerProfile> searchPublicProfiles(
            @Param("region") String region,
            @Param("genre") Genre genre,
            @Param("minCareerYears") Integer minCareerYears
    );
}
