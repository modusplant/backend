package kr.modusplant.domains.term.common.util.usecase.response;

import kr.modusplant.domains.term.usecase.response.SiteMemberTermListItemResponse;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.term.common.constant.MemberTermConstant.*;

public interface SiteMemberTermListItemResponseTestUtils {
    SiteMemberTermListItemResponse testSiteMemberTermListItemResponse = new SiteMemberTermListItemResponse(
            MEMBER_BASIC_USER_UUID,
            false,
            MEMBER_TERM_USER_AGREED_TERMS_OF_USE_VERSION,
            MEMBER_TERM_USER_AGREED_PRIVACY_POLICY_VERSION,
            MEMBER_TERM_USER_AGREED_COMMUNITY_POLICY_VERSION
    );

    SiteMemberTermListItemResponse testWithdrawnSiteMemberTermListItemResponse = new SiteMemberTermListItemResponse(
            null,
            true,
            MEMBER_TERM_USER_AGREED_TERMS_OF_USE_VERSION,
            MEMBER_TERM_USER_AGREED_PRIVACY_POLICY_VERSION,
            MEMBER_TERM_USER_AGREED_COMMUNITY_POLICY_VERSION
    );
}
