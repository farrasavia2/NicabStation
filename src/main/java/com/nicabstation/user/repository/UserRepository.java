package com.nicabstation.user.repository;

import com.nicabstation.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;


public interface UserRepository extends JpaRepository<UserEntity, Long> {

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )

    @Query(value = """
    INSERT INTO user_roles (user_id, role_id)
    VALUES (:userId, :roleId)
    ON CONFLICT (user_id, role_id) DO NOTHING
    """, nativeQuery = true)
    int grantRole(
            @Param("userId") Long userId,
            @Param("roleId") Long roleId
    );

    Optional<UserEntity> findByUsername(String username);
    Optional<UserEntity> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
