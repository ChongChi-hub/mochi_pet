package com.petcare.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petcare.auth.domain.PasswordResetToken;
import com.petcare.auth.domain.RefreshToken;
import com.petcare.auth.domain.RegistrationOtp;
import com.petcare.auth.repository.PasswordResetTokenRepository;
import com.petcare.auth.repository.RefreshTokenRepository;
import com.petcare.auth.repository.RegistrationOtpRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.Address;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.AddressRepository;
import com.petcare.user.repository.UserRepository;
import com.petcare.user.seed.AdminSeeder;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

class AuthSchemaMigrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private RegistrationOtpRepository registrationOtpRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AdminSeeder adminSeeder;

    @Test
    void flywayAppliesV1AndV2MigrationsAndCreatesTablesAndIndexes() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('users', 'addresses', 'refresh_tokens', 'password_reset_tokens')
                """,
                String.class
        );
        assertThat(tables).containsExactlyInAnyOrder(
                "users", "addresses", "refresh_tokens", "password_reset_tokens"
        );

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'uq_users_email_lower',
                      'idx_users_role_status',
                      'idx_refresh_tokens_user_id',
                      'idx_password_reset_user_id',
                      'uq_addresses_default_per_user'
                  )
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "uq_users_email_lower",
                "idx_users_role_status",
                "idx_refresh_tokens_user_id",
                "idx_password_reset_user_id",
                "uq_addresses_default_per_user"
        );
    }

    @Test
    void flywayAppliesV13RegistrationOtpsTableAndIndex() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("13");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name = 'registration_otps'
                """,
                String.class
        );
        assertThat(tables).containsExactly("registration_otps");

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public' AND indexname = 'idx_registration_otps_email_created'
                """,
                String.class
        );
        assertThat(indexes).containsExactly("idx_registration_otps_email_created");
    }

    @Test
    @Transactional
    void usersLowerEmailUniqueIndexRejectsCaseVariantDuplicates() {
        User first = new User();
        first.setEmail("CaseTest@PetCare.local");
        first.setPasswordHash(passwordEncoder.encode("Secret123!"));
        first.setFullName("Case Test One");
        first.setRole(UserRole.CUSTOMER);
        first.setStatus(UserStatus.ACTIVE);
        userRepository.saveAndFlush(first);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO users (email, password_hash, full_name, role, status)
                VALUES (?, ?, ?, ?, ?)
                """,
                "casetest@petcare.local",
                "$2a$12$dummyhashvalue000000000000000000000000000000000000000",
                "Case Test Two",
                "CUSTOMER",
                "ACTIVE"
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void adminSeederCreatesSingleActiveAdminWithBcryptHashAndIsIdempotent() throws Exception {
        User admin = userRepository.findByEmailIgnoreCase("ADMIN@petcare.local").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(admin.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(admin.getPasswordHash()).matches("^\\$2[ab]\\$.*");
        assertThat(passwordEncoder.matches("Admin@123456", admin.getPasswordHash())).isTrue();

        long countBefore = userRepository.count();
        adminSeeder.run(new DefaultApplicationArguments());
        long countAfter = userRepository.count();

        assertThat(countAfter).isEqualTo(countBefore);
        assertThat(userRepository.existsByEmailIgnoreCase("admin@petcare.local")).isTrue();
    }

    @Test
    @Transactional
    void repositoriesSupportRequiredQueriesAndBulkUpdates() {
        User customer = new User();
        customer.setEmail("repo.customer@petcare.local");
        customer.setPasswordHash(passwordEncoder.encode("Password123!"));
        customer.setFullName("Repo Customer");
        customer.setPhone("0901234567");
        customer.setRole(UserRole.CUSTOMER);
        customer.setStatus(UserStatus.ACTIVE);
        customer = userRepository.saveAndFlush(customer);

        Page<User> filtered = userRepository.findByFilters(
                UserRole.CUSTOMER, UserStatus.ACTIVE, PageRequest.of(0, 10)
        );
        assertThat(filtered.getContent()).extracting(User::getEmail)
                .contains("repo.customer@petcare.local");

        Page<User> all = userRepository.findByFilters(null, null, PageRequest.of(0, 10));
        assertThat(all.getTotalElements()).isGreaterThanOrEqualTo(2);

        Address addr1 = new Address();
        addr1.setUser(customer);
        addr1.setReceiverName("Repo Customer");
        addr1.setPhone("0901234567");
        addr1.setProvince("Ho Chi Minh");
        addr1.setDistrict("District 1");
        addr1.setWard("Ben Nghe");
        addr1.setStreet("123 Le Loi");
        addr1.setDefault(true);
        addr1 = addressRepository.saveAndFlush(addr1);

        Address addr2 = new Address();
        addr2.setUser(customer);
        addr2.setReceiverName("Repo Customer 2");
        addr2.setPhone("0907654321");
        addr2.setProvince("Ho Chi Minh");
        addr2.setDistrict("District 3");
        addr2.setWard("Vo Thi Sau");
        addr2.setStreet("456 Pasteur");
        addr2.setDefault(false);
        addr2 = addressRepository.saveAndFlush(addr2);

        List<Address> addresses = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(customer.getId());
        assertThat(addresses).extracting(Address::getId).containsExactly(addr1.getId(), addr2.getId());
        assertThat(addressRepository.findByIdAndUserId(addr2.getId(), customer.getId())).isPresent();

        addressRepository.clearDefaultByUserId(customer.getId());
        Address reloadedAddr1 = addressRepository.findById(addr1.getId()).orElseThrow();
        assertThat(reloadedAddr1.isDefault()).isFalse();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(customer);
        refreshToken.setTokenHash("a".repeat(64));
        refreshToken.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        refreshTokenRepository.saveAndFlush(refreshToken);

        assertThat(refreshTokenRepository.findByTokenHash("a".repeat(64))).isPresent();
        refreshTokenRepository.revokeAllByUserId(customer.getId());
        assertThat(refreshTokenRepository.findByTokenHash("a".repeat(64)).orElseThrow().isRevoked())
                .isTrue();

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(customer);
        resetToken.setTokenHash("b".repeat(64));
        resetToken.setExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        passwordResetTokenRepository.saveAndFlush(resetToken);

        assertThat(passwordResetTokenRepository.findByTokenHash("b".repeat(64))).isPresent();
        passwordResetTokenRepository.invalidateActiveByUserId(customer.getId());
        assertThat(passwordResetTokenRepository.findByTokenHash("b".repeat(64)).orElseThrow().getUsedAt())
                .isNotNull();

        RegistrationOtp olderOtp = new RegistrationOtp();
        olderOtp.setEmail("otp.repo@petcare.local");
        olderOtp.setPasswordHash("hash1");
        olderOtp.setFullName("OTP Repo");
        olderOtp.setOtpHash("c".repeat(64));
        olderOtp.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        olderOtp.setLastSentAt(Instant.now().minus(2, ChronoUnit.MINUTES));
        olderOtp = registrationOtpRepository.saveAndFlush(olderOtp);

        RegistrationOtp newerOtp = new RegistrationOtp();
        newerOtp.setEmail("OTP.REPO@petcare.local");
        newerOtp.setPasswordHash("hash2");
        newerOtp.setFullName("OTP Repo");
        newerOtp.setOtpHash("d".repeat(64));
        newerOtp.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        newerOtp.setLastSentAt(Instant.now());
        newerOtp = registrationOtpRepository.saveAndFlush(newerOtp);

        RegistrationOtp locked = registrationOtpRepository
                .findLatestActiveByEmailForUpdate("otp.repo@petcare.local")
                .orElseThrow();
        assertThat(locked.getId()).isEqualTo(newerOtp.getId());

        int consumedCount = registrationOtpRepository.consumeAllActiveByEmail("otp.repo@petcare.local", Instant.now());
        assertThat(consumedCount).isEqualTo(2);
        assertThat(registrationOtpRepository.findLatestActiveByEmailForUpdate("otp.repo@petcare.local")).isEmpty();
        assertThat(registrationOtpRepository.findById(olderOtp.getId()).orElseThrow().getConsumedAt()).isNotNull();
    }
}
