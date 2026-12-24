package kr.modusplant.domains.term.usecase.model;

import java.util.UUID;

public record SiteMemberTermReadModel(
        UUID uuid,
        boolean isWithdrawn,
        String agreedTermsOfUseVersion,
        String agreedPrivacyPolicyVersion,
        String agreedCommunityPolicyVersion
) {
}
