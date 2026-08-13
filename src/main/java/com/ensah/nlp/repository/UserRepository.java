package com.ensah.nlp.repository;

import com.ensah.nlp.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    List<User> findByRole(User.Role role);
    List<User> findByRoleAndEnabled(User.Role role, boolean enabled);

    @Query("SELECT u FROM User u WHERE u.role = 'ANNOTATOR' ORDER BY u.username")
    List<User> findAllAnnotators();
}
