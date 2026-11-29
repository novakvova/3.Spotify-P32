package org.example.services.oauth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.data.constants.RolesConstants;
import org.example.dtos.AuthResponse;
import org.example.dtos.CompleteGoogleRegistrationRequest;
import org.example.dtos.GoogleRegistrationPreview;
import org.example.entities.UserEntity;
import org.example.exceptions.AuthException;
import org.example.mappers.UserMapper;
import org.example.repositories.IRoleRepository;
import org.example.repositories.IUserRepository;
import org.example.services.JwtUtil;
import org.example.services.UsernameGenerator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

/**
 * Бізнес-логіка входу через Google.
 *
 * <p>Сценарії:</p>
 * <ol>
 *     <li>Google-акаунт уже прив'язаний — повертаємо існуючого користувача.</li>
 *     <li>Email уже є в БД — прив'язуємо Google до цього акаунта. Пароль
 *         скидається на випадковий, щоб ніхто, хто раніше знав пароль, не міг
 *         скористатися акаунтом (захист від "squatting" чужого email).</li>
 *     <li>Користувача немає — фронтенд показує "Розкажіть про себе", після чого
 *         створюється повноцінний акаунт.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuthAccountService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final IUserRepository userRepository;
    private final IRoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UsernameGenerator usernameGenerator;
    private final OAuthHandoffService handoffService;

    /**
     * Викликається після успішної автентифікації в Google.
     */
    @Transactional
    public GoogleLoginResolution resolve(GoogleProfile profile) {
        Optional<UserEntity> linked = userRepository.findByGoogleId(profile.subject());
        if (linked.isPresent()) {
            return GoogleLoginResolution.existing(linked.get());
        }

        Optional<UserEntity> byEmail = userRepository.findByEmailIgnoreCase(profile.email());
        if (byEmail.isPresent()) {
            return GoogleLoginResolution.existing(linkExisting(byEmail.get(), profile));
        }

        return GoogleLoginResolution.registration(profile);
    }

    /**
     * Завершує реєстрацію нового Google-користувача після сторінки
     * "Розкажіть про себе".
     *
     * <p>Навмисно <b>без</b> зовнішньої транзакції: одноразовий код
     * "спалюється" окремою транзакцією, а створення користувача — окремою.
     * Інакше після {@link DataIntegrityViolationException} (паралельний сабміт)
     * PostgreSQL-транзакція була б уже перервана, і перевірити, чи акаунт
     * створив конкурентний запит, було б неможливо.</p>
     */
    public AuthResponse completeRegistration(CompleteGoogleRegistrationRequest request) {
        GoogleProfile profile = handoffService.consumeRegistrationCode(request.code());

        if (!profile.emailVerified()) {
            throw AuthException.oauthEmailNotVerified();
        }

        // Повторний сабміт / паралельний запит: акаунт уже створено.
        Optional<UserEntity> linked = userRepository.findByGoogleId(profile.subject());
        if (linked.isPresent()) {
            return authResponse(linked.get());
        }

        Optional<UserEntity> byEmail = userRepository.findByEmailIgnoreCase(profile.email());
        if (byEmail.isPresent()) {
            return authResponse(linkExisting(byEmail.get(), profile));
        }

        UserEntity user = new UserEntity();
        user.setEmail(profile.email());
        user.setUsername(usernameGenerator.generateUnique(profile.email()));
        // Реальний пароль користувачу не потрібен: вхід через Google.
        user.setPassword(passwordEncoder.encode(randomPassword()));
        user.setFullName(GoogleProfile.truncate(request.fullName().trim(), 120));
        user.setBirthDate(request.birthDate());
        user.setGender(request.gender());
        user.setImage(GoogleProfile.truncate(profile.picture(), 200));
        user.setGoogleId(profile.subject());

        user.getRoles().add(roleRepository.findByName(RolesConstants.UserRole)
                .orElseThrow(() -> new IllegalStateException(
                        "Роль '" + RolesConstants.UserRole + "' відсутня в таблиці roles")));

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Два паралельні сабміти: другий має побачити вже створений акаунт.
            Optional<UserEntity> concurrent = userRepository.findByGoogleId(profile.subject());
            if (concurrent.isPresent()) {
                return authResponse(concurrent.get());
            }
            Optional<UserEntity> emailNow = userRepository.findByEmailIgnoreCase(profile.email());
            if (emailNow.isPresent()) {
                return authResponse(linkExisting(emailNow.get(), profile));
            }
            throw AuthException.emailTaken();
        }

        log.info("Created Google user id={}", user.getId());
        return authResponse(user);
    }

    /**
     * Обмінює одноразовий код (після Google callback) на JWT.
     */
    @Transactional
    public AuthResponse exchangeLoginCode(String code) {
        Long userId = handoffService.consumeLoginCode(code);
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(AuthException::oauthCodeInvalid);
        return authResponse(user);
    }

    /**
     * Дані для попереднього заповнення сторінки "Розкажіть про себе".
     */
    @Transactional(readOnly = true)
    public GoogleRegistrationPreview previewRegistration(String code) {
        GoogleProfile profile = handoffService.peekRegistrationCode(code);
        return new GoogleRegistrationPreview(profile.email(), profile.fullName(), profile.picture());
    }

    private UserEntity linkExisting(UserEntity user, GoogleProfile profile) {
        if (user.getGoogleId() == null) {
            user.setGoogleId(profile.subject());
            // Старий пароль міг знати той, хто зареєстрував цей email без
            // підтвердження. Google підтвердив власника email — скидаємо пароль.
            user.setPassword(passwordEncoder.encode(randomPassword()));
            if (isBlankOrDefaultImage(user.getImage()) && profile.picture() != null) {
                user.setImage(GoogleProfile.truncate(profile.picture(), 200));
            }
            log.info("Linked Google identity to existing user id={}", user.getId());
            return userRepository.save(user);
        }

        if (profile.subject().equals(user.getGoogleId())) {
            return user;
        }

        throw AuthException.oauthAccountAlreadyLinked();
    }

    private AuthResponse authResponse(UserEntity user) {
        return AuthResponse.bearer(jwtUtil.generateToken(user.getEmail()), UserMapper.toDto(user));
    }

    private static boolean isBlankOrDefaultImage(String image) {
        return image == null || image.isBlank() || "default.jpg".equals(image);
    }

    private static String randomPassword() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return ENCODER.encodeToString(bytes);
    }
}
