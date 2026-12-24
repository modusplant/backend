package kr.modusplant.domains.term.usecase.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record SiteMemberTermListItemResponse(
        @Schema(description = "약관에 동의한 회원의 식별자(탈퇴한 회원이면 null)", example = "3566cbd8-069a-4c9d-980f-74a2599a4413")
        UUID uuid,

        @Schema(description = "약관에 동의한 회원의 탈퇴 여부", example = "false")
        boolean isWithdrawn,

        @Schema(description = "동의한 이용약관 버전", example = "v1.0.0")
        String agreedTermsOfUseVersion,

        @Schema(description = "동의한 개인정보처리방침 버전", example = "v1.0.0")
        String agreedPrivacyPolicyVersion,

        @Schema(description = "동의한 커뮤니티 운영정책 버전", example = "v1.0.0")
        String agreedCommunityPolicyVersion
) {
}
