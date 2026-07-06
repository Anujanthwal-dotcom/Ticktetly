package com.ticketly.ticketly.user.internal;

import com.ticketly.ticketly.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByProviderAndProviderId(User.AuthProvider provider, String providerId);

    Optional<User> findByEmail(String email);
}
