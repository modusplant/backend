package kr.modusplant.shared.constant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;

import static kr.modusplant.shared.constant.Regex.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegexTest {

    @Test
    @DisplayName("유효한 이메일 문자열로 참 반환")
    void testPatternEmail_givenValidEmailString_willReturnTrue() {
        assertTrue(PATTERN_EMAIL.matcher("email@naver.kr").matches());
        assertTrue(PATTERN_EMAIL.matcher("1234@5678.com").matches());
        assertTrue(PATTERN_EMAIL.matcher("email999@naver423.item").matches());
        assertTrue(PATTERN_EMAIL.matcher("first.last_name+tag@gmail.com").matches());
        assertTrue(PATTERN_EMAIL.matcher("email-99@mail.co.kr").matches());
    }

    @Test
    @DisplayName("유효하지 않은 이메일 문자열로 거짓 반환")
    void testPatternEmail_givenInvalidEmailString_willReturnFalse() {
        // TLD 가 1자리 이하
        assertFalse(PATTERN_EMAIL.matcher("email@naver.k").matches());
        // TLD 가 5자리 이상
        assertFalse(PATTERN_EMAIL.matcher("email@naver.abcde").matches());
        // TLD 가 대문자
        assertFalse(PATTERN_EMAIL.matcher("1234@5678.AZ").matches());
        // 도메인 주소에 특수 문자 포함
        assertFalse(PATTERN_EMAIL.matcher("email!999@naver.item").matches());
        // TLD, SLD, 또는 3단계 도메인 생략
        assertFalse(PATTERN_EMAIL.matcher("email!999@naver.").matches());
        assertFalse(PATTERN_EMAIL.matcher("email!999@.com").matches());
        assertFalse(PATTERN_EMAIL.matcher("@naver.com").matches());
    }

    @Test
    @DisplayName("유효한 구체화 경로 문자열로 참 반환")
    void testPatternMaterializedPath_givenValidPathString_willReturnTrue() {
        assertTrue(PATTERN_MATERIALIZED_PATH.matcher("5").matches());
        assertTrue(PATTERN_MATERIALIZED_PATH.matcher("2.9").matches());
        assertTrue(PATTERN_MATERIALIZED_PATH.matcher("13.435").matches());
        assertTrue(PATTERN_MATERIALIZED_PATH.matcher("17.354.2146").matches());
    }

    @Test
    @DisplayName("유효하지 않은 구체화 경로 문자열로 거짓 반환")
    void testPatternMaterializedPath_givenInvalidPathString_willReturnFalse() {
        // 잘못된 구분자 사용
        assertFalse(PATTERN_MATERIALIZED_PATH.matcher("2\\4").matches());
        assertFalse(PATTERN_MATERIALIZED_PATH.matcher("2/4").matches());
        assertFalse(PATTERN_MATERIALIZED_PATH.matcher("2-4").matches());
        // 구분자로 시작
        assertFalse(PATTERN_MATERIALIZED_PATH.matcher(".5").matches());
        // 구분자로 종료
        assertFalse(PATTERN_MATERIALIZED_PATH.matcher("5.3.").matches());
    }

    @Test
    @DisplayName("유효한 닉네임 문자열로 참 반환")
    void testPatternNickname_givenValidNicknameString_willReturnTrue() {
        assertTrue(PATTERN_NICKNAME.matcher("개화").matches());
        assertTrue(PATTERN_NICKNAME.matcher("Monster").matches());
        assertTrue(PATTERN_NICKNAME.matcher("낙화Armond1214").matches());
    }

    @Test
    @DisplayName("유효하지 않은 닉네임 문자열로 거짓 반환")
    void testPatternNickname_givenInvalidNicknameString_willReturnFalse() {
        // 1자리 이하
        assertFalse(PATTERN_NICKNAME.matcher("K").matches());
        // 17자리 이상
        assertFalse(PATTERN_NICKNAME.matcher("a".repeat(17)).matches());
        // 한글, 영문, 숫자 이외에 다른 문자 사용
        assertFalse(PATTERN_NICKNAME.matcher("비!").matches());
        assertFalse(PATTERN_NICKNAME.matcher("눈?").matches());
    }

    @Test
    @DisplayName("유효한 비밀번호 문자열로 참 반환")
    void testPatternPassword_givenValidPasswordString_willReturnTrue() {
        assertTrue(PATTERN_PASSWORD.matcher("abcd1234!").matches());
        assertTrue(PATTERN_PASSWORD.matcher(".ranking35").matches());
        assertTrue(PATTERN_PASSWORD.matcher("/trUcker133333/").matches());
    }

    @Test
    @DisplayName("유효하지 않은 비밀번호 문자열로 거짓 반환")
    void testPatternPassword_givenInvalidPasswordString_willReturnFalse() {
        // 7자리 이하
        assertFalse(PATTERN_PASSWORD.matcher("ABCD13;").matches());
        // 65자 이상
        assertFalse(PATTERN_PASSWORD.matcher("a".repeat(63) + "1!").matches());
        // 영문 없음
        assertFalse(PATTERN_PASSWORD.matcher("12345678[]").matches());
        // 숫자 없음
        assertFalse(PATTERN_PASSWORD.matcher("abcdefgh=").matches());
        // 특수문자 없음
        assertFalse(PATTERN_PASSWORD.matcher("abcd1234").matches());
        // 허용되지 않은 특수문자만을 포함
        assertFalse(PATTERN_PASSWORD.matcher("a93안녕하세요").matches());
    }

    @Test
    @DisplayName("유효한 트레이스 ID 문자열로 참 반환")
    void testPatternTraceId_givenValidTraceIdString_willReturnTrue() {
        assertTrue(PATTERN_TRACE_ID.matcher("4bf92f3577b34da6a3ce929d0e0e4736").matches());
        assertTrue(PATTERN_TRACE_ID.matcher("0".repeat(32)).matches());
    }

    @Test
    @DisplayName("유효하지 않은 트레이스 ID 문자열로 거짓 반환")
    void testPatternTraceId_givenInvalidTraceIdString_willReturnFalse() {
        // 31자리 이하
        assertFalse(PATTERN_TRACE_ID.matcher("4bf92f3577b34da6a3ce929d0e0e473").matches());
        // 33자리 이상
        assertFalse(PATTERN_TRACE_ID.matcher("4bf92f3577b34da6a3ce929d0e0e47360").matches());
        // 대문자 포함
        assertFalse(PATTERN_TRACE_ID.matcher("4BF92F3577B34DA6A3CE929D0E0E4736").matches());
        // 하이픈이 포함된 UUID 형식
        assertFalse(PATTERN_TRACE_ID.matcher("4bf92f35-77b3-4da6-a3ce-929d0e0e4736").matches());
    }

    @Test
    @DisplayName("traceId 필드가 있는 로그 문자열에서 트레이스 ID 추출")
    void testPatternTraceIdLogField_givenLogWithTraceIdField_willExtractTraceId() {
        Matcher matcher = PATTERN_TRACE_ID_LOG_FIELD.matcher("[REST API] traceId=4bf92f3577b34da6a3ce929d0e0e4736 | method=GET");

        assertTrue(matcher.find());
        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736", matcher.group(1));

        // 값 바로 뒤에 쉼표가 오는 로그
        Matcher commaMatcher = PATTERN_TRACE_ID_LOG_FIELD.matcher("[REST ERROR] traceId=4bf92f3577b34da6a3ce929d0e0e4736, method=GET");

        assertTrue(commaMatcher.find());
        assertEquals("4bf92f3577b34da6a3ce929d0e0e4736", commaMatcher.group(1));
    }

    @Test
    @DisplayName("traceId 필드가 없는 로그 문자열에서 거짓 반환")
    void testPatternTraceIdLogField_givenLogWithoutTraceIdField_willReturnFalse() {
        assertFalse(PATTERN_TRACE_ID_LOG_FIELD.matcher("[REST API] method=GET | uri=/api").find());
        // 값 없이 필드명만 존재
        assertFalse(PATTERN_TRACE_ID_LOG_FIELD.matcher("[REST API] traceId= | method=GET").find());
    }

    @Test
    @DisplayName("traceId 필드의 값이 트레이스 ID가 아닌 로그 문자열에서 거짓 반환")
    void testPatternTraceIdLogField_givenLogWithInvalidTraceId_willReturnFalse() {
        // 트레이스 ID가 없을 때 기록되는 값
        assertFalse(PATTERN_TRACE_ID_LOG_FIELD.matcher("[REST API] traceId=N/A | method=GET").find());
        // 33자리 이상
        assertFalse(PATTERN_TRACE_ID_LOG_FIELD.matcher("[REST API] traceId=4bf92f3577b34da6a3ce929d0e0e47360 | method=GET").find());
        // 하이픈이 포함된 UUID 형식
        assertFalse(PATTERN_TRACE_ID_LOG_FIELD.matcher("[REST API] traceId=4bf92f35-77b3-4da6-a3ce-929d0e0e4736 | method=GET").find());
    }

    @Test
    @DisplayName("유효한 검증 코드 문자열로 참 반환")
    void testPatternVerifyCode_givenValidVerifyCodeString_willReturnTrue() {
        assertTrue(PATTERN_VERIFY_CODE.matcher("12cA56").matches());
        assertTrue(PATTERN_VERIFY_CODE.matcher("abcdef").matches());
        assertTrue(PATTERN_VERIFY_CODE.matcher("a_1B_2").matches());
    }

    @Test
    @DisplayName("유효하지 않은 검증 코드 문자열로 거짓 반환")
    void testPatternVerifyCode_givenInvalidVerifyCodeString_willReturnFalse() {
        // 5자리 이하
        assertFalse(PATTERN_VERIFY_CODE.matcher("12cA5").matches());
        // 7자리 이상
        assertFalse(PATTERN_VERIFY_CODE.matcher("12cA567").matches());
        // 영문, 숫자, 밑줄 이외의 문자 포함
        assertFalse(PATTERN_VERIFY_CODE.matcher("12cA5!").matches());
        assertFalse(PATTERN_VERIFY_CODE.matcher("12 A56").matches());
    }

    @Test
    @DisplayName("유효한 버전 문자열로 참 반환")
    void testPatternVersion_givenValidVersionString_willReturnTrue() {
        assertTrue(PATTERN_VERSION.matcher("v1.0.0").matches());
        assertTrue(PATTERN_VERSION.matcher("v1.10.131").matches());
        assertTrue(PATTERN_VERSION.matcher("v148.21.14").matches());
    }

    @Test
    @DisplayName("유효하지 않은 버전 문자열로 거짓 반환")
    void testPatternVersion_givenInvalidVersionString_willReturnFalse() {
        // 맨 앞 v 생략
        assertFalse(PATTERN_VERSION.matcher("1.3.5").matches());
        // 맨 뒤에 점 표기
        assertFalse(PATTERN_VERSION.matcher("v1.9.12.").matches());
        // Major, Minor, Patch 중 하나 이상 생략
        assertFalse(PATTERN_VERSION.matcher("v.1.6").matches());
        assertFalse(PATTERN_VERSION.matcher("v6..6").matches());
        assertFalse(PATTERN_VERSION.matcher("v9.3.").matches());
        // Major, Minor, Patch에 숫자가 아닌 문자 포함
        assertFalse(PATTERN_VERSION.matcher("v1.a.4").matches());
        assertFalse(PATTERN_VERSION.matcher("v1.5.4!").matches());
        // 점 이외의 구분자 사용
        assertFalse(PATTERN_VERSION.matcher("v1-5-4").matches());
        assertFalse(PATTERN_VERSION.matcher("v12345").matches());
    }

    @Test
    @DisplayName("유효한 버전 문자열에서 Major, Minor, Patch 추출")
    void testPatternVersion_givenValidVersionString_willExtractMajorMinorPatch() {
        Matcher matcher = PATTERN_VERSION.matcher("v148.21.14");

        assertTrue(matcher.matches());
        assertEquals("148", matcher.group(1));
        assertEquals("21", matcher.group(2));
        assertEquals("14", matcher.group(3));
    }
}
