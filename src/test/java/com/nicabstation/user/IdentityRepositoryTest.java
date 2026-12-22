package com.nicabstation.user;

import com.nicabstation.user.entity.RoleEntity;
import com.nicabstation.user.enums.RoleName;
import com.nicabstation.user.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class IdentityRepositoryTest {

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void shouldFindDefaultRoles(){

        assertThat(roleRepository.findAll())
                .extracting(RoleEntity::getName)
                .contains(
                        RoleName.BUYER,
                        RoleName.SELLER,
                        RoleName.ADMIN
                        );
    }
}
