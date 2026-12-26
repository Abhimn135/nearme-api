package com.nearme.api.repository;

import com.nearme.api.entity.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProfileRepository extends JpaRepository<Profile, UUID> {

    @Query("SELECT p FROM Profile p JOIN FETCH p.user u WHERE LOWER(u.email) = LOWER(:email)")
    Optional<Profile> findByUserEmail(@Param("email") String email);

    @Query("SELECT p FROM Profile p JOIN FETCH p.user WHERE p.id = :id")
    Optional<Profile> findByIdWithUser(@Param("id") UUID id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE profiles
            SET latitude = :latitude,
                longitude = :longitude,
                location = ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography,
                is_online = TRUE,
                last_seen_at = NOW(),
                updated_at = NOW()
            WHERE id = :profileId
            """, nativeQuery = true)
    int updateLocation(
            @Param("profileId") UUID profileId,
            @Param("latitude") double latitude,
            @Param("longitude") double longitude
    );

    @Query(value = """
            SELECT
                p.id AS id,
                p.display_name AS displayName,
                p.bio AS bio,
                p.avatar_url AS avatarUrl,
                p.latitude AS latitude,
                p.longitude AS longitude,
                p.is_online AS online,
                p.last_seen_at AS lastSeenAt,
                ST_Distance(
                    p.location,
                    ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography
                ) AS distanceMeters
            FROM profiles p
            WHERE p.id <> :excludeProfileId
              AND p.location IS NOT NULL
              AND ST_DWithin(
                  p.location,
                  ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography,
                  :radiusMeters
              )
            ORDER BY distanceMeters ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<NearbyProfileProjection> findNearbyProfiles(
            @Param("excludeProfileId") UUID excludeProfileId,
            @Param("latitude") double latitude,
            @Param("longitude") double longitude,
            @Param("radiusMeters") double radiusMeters,
            @Param("limit") int limit
    );
}
