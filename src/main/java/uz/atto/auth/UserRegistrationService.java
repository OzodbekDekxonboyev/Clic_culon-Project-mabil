package uz.atto.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.atto.auth.dto.RegisterRequest;
import uz.atto.auth.dto.UserSummary;
import uz.atto.user.User;
import uz.atto.user.UserRepository;
import uz.atto.wallet.Wallet;
import uz.atto.wallet.WalletRepository;

import java.nio.charset.StandardCharsets;

@Service
public class UserRegistrationService {
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final PhoneNormalizer phoneNormalizer;

    public UserRegistrationService(
            UserRepository userRepository,
            WalletRepository walletRepository,
            PasswordEncoder passwordEncoder,
            PhoneNormalizer phoneNormalizer
    ) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.phoneNormalizer = phoneNormalizer;
    }

    @Transactional
    public UserSummary register(RegisterRequest request) {
        if (!request.password().equals(request.passwordConfirmation())) {
            throw new PasswordMismatchException();
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new InvalidPasswordException();
        }

        String normalizedPhone = phoneNormalizer.normalize(request.phone());
        if (userRepository.existsByPhoneNormalized(normalizedPhone)) {
            throw new DuplicatePhoneException();
        }

        User user = new User(
                request.firstName().trim(),
                request.lastName().trim(),
                normalizedPhone,
                passwordEncoder.encode(request.password())
        );

        try {
            User savedUser = userRepository.saveAndFlush(user);
            walletRepository.save(new Wallet(savedUser.getId()));
            return UserSummary.from(savedUser);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicatePhoneException();
        }
    }
}