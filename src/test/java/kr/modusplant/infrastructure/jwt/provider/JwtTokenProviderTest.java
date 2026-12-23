package kr.modusplant.infrastructure.jwt.provider;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import kr.modusplant.infrastructure.jwt.enums.JwtTokenType;
import kr.modusplant.infrastructure.jwt.exception.InvalidTokenException;
import kr.modusplant.infrastructure.jwt.exception.TokenKeyCreationException;
import kr.modusplant.infrastructure.jwt.exception.TokenKeyStorageException;
import kr.modusplant.infrastructure.jwt.exception.enums.AuthTokenErrorCode;
import kr.modusplant.infrastructure.jwt.model.UploadTokenClaims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.domains.member.common.constant.MemberConstant.*;
import static kr.modusplant.infrastructure.jwt.enums.JwtTokenType.*;
import static kr.modusplant.domains.record.common.constant.RecordConstant.TEST_RECORD_ORIGINAL_FILENAME;
import static kr.modusplant.domains.record.common.constant.RecordConstant.TEST_RECORD_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

class JwtTokenProviderTest {
    @SuppressWarnings("FieldCanBeLocal")
    private JwtTokenProvider tokenProvider;

    private static final String TEST_KEY_STORE_PASSWORD = "testKeystorePassword";
    private static final String TEST_KEY_ALIAS = "test-modusplant-server";

    @BeforeEach
    void setUp() {
        tokenProvider = createTokenProvider("");
    }

    private JwtTokenProvider createTokenProvider(String keyStoreBase64) {
        JwtTokenProvider provider = new JwtTokenProvider();
        // @Value 어노테이션으로 주입되는 값을 설정
        ReflectionTestUtils.setField(provider,"iss","test-issuer");
        ReflectionTestUtils.setField(provider,"aud","test-audience");
        ReflectionTestUtils.setField(provider,"accessDuration",900000L);
        ReflectionTestUtils.setField(provider,"refreshDuration",3600000L);
        ReflectionTestUtils.setField(provider,"keyStorePassword",TEST_KEY_STORE_PASSWORD);
        ReflectionTestUtils.setField(provider,"keyStoreType","PKCS12");
        ReflectionTestUtils.setField(provider,"keyAlias",TEST_KEY_ALIAS);
        ReflectionTestUtils.setField(provider,"keyStoreFilename","test-modusplant-server-keystore.p12");
        ReflectionTestUtils.setField(provider,"keyStoreBase64",keyStoreBase64);
        return provider;
    }

    private String encodeKeyStore(String alias, String password) throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("EC");
        keyGen.initialize(256);
        KeyPair keyPair = keyGen.generateKeyPair();
        X509Certificate certificate = tokenProvider.generateSelfSignedCertificate(keyPair, "SHA256withECDSA");

        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, password.toCharArray());
        keyStore.setKeyEntry(alias, keyPair.getPrivate(), password.toCharArray(), new Certificate[]{certificate});
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        keyStore.store(outputStream, password.toCharArray());
        return Base64.getEncoder().encodeToString(outputStream.toByteArray());
    }

    @Test
    @DisplayName("같은 인코딩 키스토어로 재초기화 시 활동 수행")
    void testInit_givenSameEncodedKeyStore_willProcessAction() throws Exception {
        // given
        String encodedKeyStore = encodeKeyStore(TEST_KEY_ALIAS, TEST_KEY_STORE_PASSWORD);
        JwtTokenProvider issuingProvider = createTokenProvider(encodedKeyStore);
        issuingProvider.init();
        String refreshToken = issuingProvider.generateRefreshToken(MEMBER_BASIC_USER_UUID);
        JwtTokenProvider restartedProvider = createTokenProvider(encodedKeyStore);

        // when
        restartedProvider.init();

        // then
        assertThat(restartedProvider.getUnexpiredClaims(refreshToken, JwtTokenType.REFRESH).isPresent()).isTrue();
    }

    @Test
    @DisplayName("Base64가 아닌 인코딩 키스토어로 예외 반환")
    void testInit_givenInvalidBase64KeyStore_willThrowException() {
        // given
        JwtTokenProvider provider = createTokenProvider("not-base64!");

        // when & then
        assertThatThrownBy(provider::init)
                .isInstanceOf(TokenKeyStorageException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.INTERNAL_AUTHENTICATION_FAIL);
    }

    @Test
    @DisplayName("비밀번호가 다른 인코딩 키스토어로 예외 반환")
    void testInit_givenWrongKeyStorePassword_willThrowException() throws Exception {
        // given
        JwtTokenProvider provider = createTokenProvider(encodeKeyStore(TEST_KEY_ALIAS, "otherKeystorePassword"));

        // when & then
        assertThatThrownBy(provider::init)
                .isInstanceOf(TokenKeyStorageException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.INTERNAL_AUTHENTICATION_FAIL);
    }

    @Test
    @DisplayName("별칭이 없는 인코딩 키스토어로 예외 반환")
    void testInit_givenMissingKeyAlias_willThrowException() throws Exception {
        // given
        JwtTokenProvider provider = createTokenProvider(encodeKeyStore("other-alias", TEST_KEY_STORE_PASSWORD));

        // when & then
        assertThatThrownBy(provider::init)
                .isInstanceOf(TokenKeyStorageException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.INTERNAL_AUTHENTICATION_FAIL);
    }

    @Test
    @DisplayName("키 생성 실패 시 예외 반환")
    void testInit_givenKeyGenerationFailure_willThrowException() {
        try (
                MockedStatic<Paths> mockedPaths = Mockito.mockStatic(Paths.class);
                MockedStatic<Files> mockedFiles = Mockito.mockStatic(Files.class);
                MockedStatic<KeyPairGenerator> mockedKeyPairGeneration = Mockito.mockStatic(KeyPairGenerator.class)
        ) {
            Path mockedPathForUserHome = Mockito.mock(Path.class);
            Path mockedPathForKeyStoreFile = Mockito.mock(Path.class);
            given(mockedPathForUserHome.resolve("test-modusplant-server-keystore.p12")).willReturn(mockedPathForKeyStoreFile);
            mockedPaths.when(() -> Paths.get(System.getProperty("user.home")))
                    .thenReturn(mockedPathForUserHome);
            mockedFiles.when(() -> Files.exists(any()))
                    .thenReturn(false);
            mockedKeyPairGeneration.when(() -> KeyPairGenerator.getInstance("EC"))
                    .thenThrow(new NoSuchAlgorithmException("NoSuchAlgorithm"));

            assertThatThrownBy(tokenProvider::init)
                    .isInstanceOf(TokenKeyCreationException.class)
                    .extracting("errorCode")
                    .isEqualTo(AuthTokenErrorCode.INTERNAL_AUTHENTICATION_FAIL);
        }
    }

    private static final Map<String, String> TEST_ACCESS_TOKEN_CLAIMS =
            Map.of("nickname", MEMBER_BASIC_USER_NICKNAME, "role", MEMBER_BASIC_USER_ROLE.name());
    private static final String TEST_VIDEO_KEY =
            "record/" + MEMBER_BASIC_USER_UUID + "/" + TEST_RECORD_ULID + "/video.mp4";

    private void initKeys() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("EC");
        keyGen.initialize(256);
        KeyPair keyPair = keyGen.generateKeyPair();
        ReflectionTestUtils.setField(tokenProvider, "privateKey", keyPair.getPrivate());
        ReflectionTestUtils.setField(tokenProvider, "publicKey", keyPair.getPublic());
        ReflectionTestUtils.setField(tokenProvider, "jwtParser",
                ReflectionTestUtils.invokeMethod(tokenProvider, "createJwtParser"));
    }

    // provider의 개인 키로 서명하되 iss·aud만 임의로 정한 토큰 생성
    private String signTokenWith(String issuer, String audience) {
        JwtBuilder builder = Jwts.builder()
                .subject(MEMBER_BASIC_USER_UUID.toString())
                .expiration(new Date(System.currentTimeMillis() + 600_000L))
                .signWith((PrivateKey) ReflectionTestUtils.getField(tokenProvider, "privateKey"));
        if (issuer != null) {
            builder.issuer(issuer);
        }
        if (audience != null) {
            builder.audience().add(audience);
        }
        return builder.compact();
    }

    @Test
    @DisplayName("유효한 토큰으로 true 반환")
    void testValidateToken_givenValidToken_willReturnTrue() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateRefreshToken(MEMBER_BASIC_USER_UUID);

        // when
        boolean result = tokenProvider.getUnexpiredClaims(token, JwtTokenType.REFRESH).isPresent();

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("만료된 토큰으로 false 반환")
    void testValidateToken_givenExpiredToken_willReturnFalse() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(ACCESS, MEMBER_BASIC_USER_UUID.toString(), Map.of(), -60_000L);

        // when
        boolean result = tokenProvider.getUnexpiredClaims(token, JwtTokenType.ACCESS).isPresent();

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("다른 issuer의 토큰으로 예외 반환")
    void testValidateToken_givenForeignIssuer_willThrowException() throws Exception {
        // given
        initKeys();
        String token = signTokenWith("foreign-issuer", "test-audience");

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("다른 audience의 토큰으로 예외 반환")
    void testValidateToken_givenForeignAudience_willThrowException() throws Exception {
        // given
        initKeys();
        String token = signTokenWith("test-issuer", "foreign-audience");

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("issuer와 audience가 없는 토큰으로 예외 반환")
    void testValidateToken_givenMissingIssuerAndAudience_willThrowException() throws Exception {
        // given
        initKeys();
        String token = signTokenWith(null, null);

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("변조된 payload 토큰으로 예외 반환")
    void testValidateToken_givenTamperedPayload_willThrowException() throws Exception {
        // given
        initKeys();
        String[] parts = tokenProvider.generateAccessToken(MEMBER_BASIC_USER_UUID, TEST_ACCESS_TOKEN_CLAIMS).split("\\.");
        String tamperedPayload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace(MEMBER_BASIC_USER_NICKNAME, "hacked");
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(tamperedPayload.getBytes(StandardCharsets.UTF_8));
        String tamperedToken = parts[0] + "." + encodedPayload + "." + parts[2];

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(tamperedToken, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("유효하지 않은 서명 토큰으로 예외 반환")
    void testValidateToken_givenInvalidSignature_willThrowException() throws Exception {
        // given
        initKeys();
        String[] parts = tokenProvider.generateAccessToken(MEMBER_BASIC_USER_UUID, TEST_ACCESS_TOKEN_CLAIMS).split("\\.");
        String tamperedToken = parts[0] + "." + parts[1] + ".fake-signature";

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(tamperedToken, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("refresh token을 access token으로 검증하면 예외 반환")
    void testValidateToken_givenRefreshTokenAsAccessToken_willThrowException() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateRefreshToken(MEMBER_BASIC_USER_UUID);

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("temp token을 access token으로 검증하면 예외 반환")
    void testValidateToken_givenTempTokenAsAccessToken_willThrowException() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(SOCIAL_TEMP, "1234567890", Map.of("socialProvider", "KAKAO"), 600_000L);

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("typ이 없는 토큰으로 예외 반환")
    void testValidateToken_givenMissingType_willThrowException() throws Exception {
        // given
        initKeys();
        String token = signTokenWith("test-issuer", "test-audience");

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("유효한 토큰으로 만료되지 않은 Claims 반환")
    void testGetUnexpiredClaims_givenValidToken_willReturnClaims() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateAccessToken(MEMBER_BASIC_USER_UUID, TEST_ACCESS_TOKEN_CLAIMS);

        // when
        Optional<Claims> result = tokenProvider.getUnexpiredClaims(token, ACCESS);

        // then
        assertThat(result).isPresent();
        assertThat(result.get().getSubject()).isEqualTo(MEMBER_BASIC_USER_UUID.toString());
        assertThat(result.get()).containsAllEntriesOf(TEST_ACCESS_TOKEN_CLAIMS);
    }

    @Test
    @DisplayName("만료된 토큰으로 빈 Optional 반환")
    void testGetUnexpiredClaims_givenExpiredToken_willReturnEmptyOptional() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(ACCESS, MEMBER_BASIC_USER_UUID.toString(), Map.of(), -60_000L);

        // when
        Optional<Claims> result = tokenProvider.getUnexpiredClaims(token, ACCESS);

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("유효하지 않은 서명 토큰으로 예외 반환")
    void testGetUnexpiredClaims_givenInvalidSignature_willThrowException() throws Exception {
        // given
        initKeys();
        String[] parts = tokenProvider.generateAccessToken(MEMBER_BASIC_USER_UUID, TEST_ACCESS_TOKEN_CLAIMS).split("\\.");
        String tamperedToken = parts[0] + "." + parts[1] + ".fake-signature";

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUnexpiredClaims(tamperedToken, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("access token을 temp token으로 읽으면 예외 반환")
    void testGetClaimsFromToken_givenAccessTokenAsTempToken_willThrowException() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateAccessToken(MEMBER_BASIC_USER_UUID, TEST_ACCESS_TOKEN_CLAIMS);

        // when & then
        assertThatThrownBy(() -> tokenProvider.getClaimsFromToken(token, SOCIAL_TEMP))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("유효한 토큰으로 Claims 반환")
    void testGetClaimsFromToken_givenValidToken_willReturnClaims() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateRefreshToken(MEMBER_BASIC_USER_UUID);

        // when
        Claims result = tokenProvider.getClaimsFromToken(token, REFRESH);

        // then
        assertThat(result.getSubject()).isEqualTo(MEMBER_BASIC_USER_UUID.toString());
    }

    @Test
    @DisplayName("다른 issuer의 토큰으로 예외 반환")
    void testGetClaimsFromToken_givenForeignIssuer_willThrowException() throws Exception {
        // given
        initKeys();
        String token = signTokenWith("foreign-issuer", "test-audience");

        // when & then
        assertThatThrownBy(() -> tokenProvider.getClaimsFromToken(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("다른 audience의 토큰으로 예외 반환")
    void testGetClaimsFromToken_givenForeignAudience_willThrowException() throws Exception {
        // given
        initKeys();
        String token = signTokenWith("test-issuer", "foreign-audience");

        // when & then
        assertThatThrownBy(() -> tokenProvider.getClaimsFromToken(token, ACCESS))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("액세스 토큰으로 Claims 반환")
    void testGetClaimsFromToken_givenAccessToken_willReturnClaims() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateAccessToken(MEMBER_BASIC_USER_UUID, TEST_ACCESS_TOKEN_CLAIMS);

        // when
        Claims result = tokenProvider.getClaimsFromToken(token, ACCESS);

        // then
        assertThat(result.getIssuer()).isEqualTo("test-issuer");
        assertThat(result.getAudience()).containsExactly("test-audience");
        assertThat(result.getSubject()).isEqualTo(MEMBER_BASIC_USER_UUID.toString());
        assertThat(result.getExpiration().getTime()).isEqualTo(result.getIssuedAt().getTime() + 900000L);
        assertThat(result).containsAllEntriesOf(TEST_ACCESS_TOKEN_CLAIMS);
    }

    @Test
    @DisplayName("토큰으로 UUID 반환")
    void testGetMemberUuidFromToken_givenToken_willReturnUuid() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateRefreshToken(MEMBER_BASIC_USER_UUID);

        // when
        UUID result = tokenProvider.getMemberUuidFromToken(token, REFRESH);

        // then
        assertThat(result).isEqualTo(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("토큰으로 Date 반환")
    void testGetIssuedAtFromToken_givenToken_willReturnDate() throws Exception {
        // given
        initKeys();
        Date now = new Date();
        String token = tokenProvider.generateRefreshToken(MEMBER_BASIC_USER_UUID);

        // when
        Date result = tokenProvider.getIssuedAtFromToken(token, REFRESH);

        // then
        assertThat(result.getTime()).isCloseTo(now.getTime(), within(5000L));
    }

    @Test
    @DisplayName("토큰으로 Date 반환")
    void testGetExpirationFromToken_givenToken_willReturnDate() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateRefreshToken(MEMBER_BASIC_USER_UUID);

        // when
        Date result = tokenProvider.getExpirationFromToken(token, REFRESH);

        // then
        assertThat(result.getTime()).isEqualTo(tokenProvider.getIssuedAtFromToken(token, REFRESH).getTime() + 3600000L);
    }

    private Map<String, String> uploadClaims() {
        return Map.of(
                "memberId", MEMBER_BASIC_USER_UUID.toString(),
                "videoKey", TEST_VIDEO_KEY,
                "originalFilename", TEST_RECORD_ORIGINAL_FILENAME);
    }

    @Test
    @DisplayName("유효한 업로드 토큰으로 UploadTokenClaims 반환")
    void testGetUploadTokenClaims_givenValidToken_willReturnUploadTokenClaims() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(UPLOAD_RECORD, TEST_RECORD_ULID, uploadClaims(), 600_000L);

        // when
        UploadTokenClaims result = tokenProvider.getUploadTokenClaims(token);

        // then
        assertThat(result).isEqualTo(new UploadTokenClaims(
                TEST_RECORD_ULID, MEMBER_BASIC_USER_UUID, TEST_VIDEO_KEY, TEST_RECORD_ORIGINAL_FILENAME));
    }

    @Test
    @DisplayName("다른 종류의 토큰으로 예외 반환")
    void testGetUploadTokenClaims_givenOtherTokenType_willThrowException() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(SOCIAL_TEMP, TEST_RECORD_ULID, uploadClaims(), 600_000L);

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUploadTokenClaims(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("위조된 토큰으로 예외 반환")
    void testGetUploadTokenClaims_givenMalformedToken_willThrowException() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(UPLOAD_RECORD, TEST_RECORD_ULID, uploadClaims(), 600_000L);
        String tampered = token.substring(0, token.length() - 4) + (token.endsWith("AAAA") ? "BBBB" : "AAAA");

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUploadTokenClaims("not-a-jwt"))
                .isInstanceOf(InvalidTokenException.class);
        assertThatThrownBy(() -> tokenProvider.getUploadTokenClaims(tampered))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("다른 키로 서명된 토큰으로 예외 반환")
    void testGetUploadTokenClaims_givenForeignSignature_willThrowException() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(UPLOAD_RECORD, TEST_RECORD_ULID, uploadClaims(), 600_000L);
        initKeys();

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUploadTokenClaims(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }

    @Test
    @DisplayName("만료된 업로드 토큰으로 예외 반환")
    void testGetUploadTokenClaims_givenExpiredToken_willThrowException() throws Exception {
        // given
        initKeys();
        String token = tokenProvider.generateToken(UPLOAD_RECORD, TEST_RECORD_ULID, uploadClaims(), -60_000L);

        // when & then
        assertThatThrownBy(() -> tokenProvider.getUploadTokenClaims(token))
                .isInstanceOf(InvalidTokenException.class)
                .extracting("errorCode")
                .isEqualTo(AuthTokenErrorCode.CREDENTIAL_NOT_AUTHORIZED);
    }
}
