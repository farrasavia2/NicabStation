package com.nicabstation.user.repository;

import com.nicabstation.user.entity.RoleEntity;
import com.nicabstation.user.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    Optional<RoleEntity> findByName(RoleName name);
}
