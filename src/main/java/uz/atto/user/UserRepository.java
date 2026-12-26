package uz.atto.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByPhoneNormalized(String phoneNormalized);

    boolean existsByPhoneNormalized(String phoneNormalized);
}