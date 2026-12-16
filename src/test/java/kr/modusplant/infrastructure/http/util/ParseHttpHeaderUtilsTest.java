package kr.modusplant.infrastructure.http.util;

import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberProfileEntityTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.infrastructure.http.util.ParseHttpHeaderUtils.parseIfModifiedSince;
import static kr.modusplant.infrastructure.http.util.ParseHttpHeaderUtils.parseIfNoneMatch;
import static org.assertj.core.api.Assertions.assertThat;

class ParseHttpHeaderUtilsTest implements MemberEntityTestUtils, MemberProfileEntityTestUtils {
    private final PasswordEncoder passwordEncoder = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    @Test
    @DisplayName("복수 엔터티 태그로 목록 반환")
    void testParseIfNoneMatch_givenMultipleEntityTags_willReturnList() {
        // given
        String firstEntityTag = passwordEncoder.encode(MEMBER_BASIC_USER_UUID + "-null");
        String secondEntityTag = passwordEncoder.encode(MEMBER_BASIC_USER_UUID + "-0");

        // when
        List<String> strings = parseIfNoneMatch(String.format("\"%s\", \"%s\"", firstEntityTag, secondEntityTag));

        // then
        assertThat(strings.getFirst()).isEqualTo(firstEntityTag);
        assertThat(strings.getLast()).isEqualTo(secondEntityTag);
    }

    @Test
    @DisplayName("RFC 1123 형식으로 LocalDateTime 반환")
    void testParseIfModifiedSince_givenRFC1123_willReturnLocalDateTime() {
        // given & when
        LocalDateTime now = LocalDateTime.now();
        String ifModifiedSince = ZonedDateTime.of(now, ZoneId.of("Asia/Seoul")).format(DateTimeFormatter.RFC_1123_DATE_TIME);

        // then
        assertThat(parseIfModifiedSince(ifModifiedSince)).isEqualTo(now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")));
    }

    @Test
    @DisplayName("RFC 1123이 아닌 형식으로 LocalDateTime 반환")
    void testParseIfModifiedSince_givenNoRFC1123_willReturnLocalDateTime() {
        // given & when
        LocalDateTime now = LocalDateTime.now();
        String ifModifiedSince = ZonedDateTime.of(now, ZoneId.of("Asia/Seoul")).format(DateTimeFormatter.ofPattern("EEE,dd MMM yyyy HH:mm:ss z"));

        // then
        assertThat(parseIfModifiedSince(ifModifiedSince)).isEqualTo(now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")));
    }
}