package kr.modusplant.domains.term.common.util.usecase.model;

import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.term.common.constant.MemberTermConstant.*;

public interface SiteMemberTermReadModelTestUtils {
    SiteMemberTermReadModel testSiteMemberTermReadModel = new SiteMemberTermReadModel(
            MEMBER_BASIC_USER_UUID,
            false,
            MEMBER_TERM_USER_AGREED_TERMS_OF_USE_VERSION,
            MEMBER_TERM_USER_AGREED_PRIVACY_POLICY_VERSION,
            MEMBER_TERM_USER_AGREED_COMMUNITY_POLICY_VERSION
    );

    SiteMemberTermReadModel testWithdrawnSiteMemberTermReadModel = new SiteMemberTermReadModel(
            MEMBER_BASIC_USER_UUID,
            true,
            MEMBER_TERM_USER_AGREED_TERMS_OF_USE_VERSION,
            MEMBER_TERM_USER_AGREED_PRIVACY_POLICY_VERSION,
            MEMBER_TERM_USER_AGREED_COMMUNITY_POLICY_VERSION
    );
}
