package uz.atto.auth;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import uz.atto.user.User;
import uz.atto.user.UserRole;
import uz.atto.user.UserStatus;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class AttoUserPrincipal implements UserDetails {
    private final UUID id;
    private final String firstName;
    private final String lastName;
    private final String phoneNormalized;
    private final String passwordHash;
    private final UserRole role;
    private final UserStatus status;

    public AttoUserPrincipal(User user) {
        this.id = user.getId();
        this.firstName = user.getFirstName();
        this.lastName = user.getLastName();
        this.phoneNormalized = user.getPhoneNormalized();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.status = user.getStatus();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return phoneNormalized;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }

    public UUID getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getPhoneNormalized() {
        return phoneNormalized;
    }

    public UserRole getRole() {
        return role;
    }
}