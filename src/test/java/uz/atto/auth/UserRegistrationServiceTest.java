package uz.atto.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import uz.atto.auth.dto.RegisterRequest;
import uz.atto.auth.dto.UserSummary;
import uz.atto.user.User;
import uz.atto.user.UserRepository;
import uz.atto.wallet.Wallet;
import uz.atto.wallet.WalletRepository;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRegistrationServiceTest {
    private static final String PASSWORD = "PassengerPass123!";

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserRegistrationService registrationService;

    @BeforeEach
    void setUp() {
        registrationService = new UserRegistrationService(
                userRepository,
                walletRepository,
                passwordEncoder,
                new PhoneNormalizer()
        );
    }

    @Test
    void registrationCreatesPassengerWithZeroBalanceWalletAndHashedPassword() {
        when(userRepository.existsByPhoneNormalized("+998901234567")).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("bcrypt-hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserSummary result = registrationService.register(request("90 123 45 67", PASSWORD, PASSWORD));

        assertThat(result.phoneMasked()).isEqualTo("+998 ** *** **67");
        assertThat(result.role().name()).isEqualTo("PASSENGER");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());
        assertThat(userCaptor.getValue().getPhoneNormalized()).isEqualTo("+998901234567");
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("bcrypt-hash");

        ArgumentCaptor<Wallet> walletCaptor = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository).save(walletCaptor.capture());
        assertThat(walletCaptor.getValue().getUserId()).isEqualTo(userCaptor.getValue().getId());
        assertThat(walletCaptor.getValue().getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(walletCaptor.getValue().getCurrency()).isEqualTo("UZS");
    }

    @Test
    void rejectsExistingPhoneBeforeCreatingWallet() {
        when(userRepository.existsByPhoneNormalized("+998901234567")).thenReturn(true);

        assertThatThrownBy(() -> registrationService.register(request("+998901234567", PASSWORD, PASSWORD)))
                .isInstanceOf(DuplicatePhoneException.class);

        verify(userRepository, never()).saveAndFlush(any());
        verify(walletRepository, never()).save(any());
    }

    @Test
    void rejectsPasswordConfirmationMismatch() {
        assertThatThrownBy(() -> registrationService.register(request("90 123 45 67", PASSWORD, "DifferentPass123!")))
                .isInstanceOf(PasswordMismatchException.class);

        verify(userRepository, never()).existsByPhoneNormalized(any());
        verify(walletRepository, never()).save(any());
    }

    private RegisterRequest request(String phone, String password, String confirmation) {
        return new RegisterRequest("Ali", "Valiyev", phone, password, confirmation);
    }
}