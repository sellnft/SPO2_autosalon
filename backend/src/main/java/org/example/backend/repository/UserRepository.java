package org.example.backend.repository;

import org.example.backend.model.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);

    Optional<UserEntity> findByLogin(String userLogin);

    boolean existsByLogin(String login);
}
