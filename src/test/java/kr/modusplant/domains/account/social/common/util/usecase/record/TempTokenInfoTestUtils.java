package kr.modusplant.domains.account.social.common.util.usecase.record;

import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.record.TempTokenInfo;

import static kr.modusplant.domains.account.identity.common.constant.MemberAuthConstant.*;

public interface TempTokenInfoTestUtils {
    TempTokenInfo testKakaoTempTokenInfo =
            new TempTokenInfo(MEMBER_AUTH_KAKAO_USER_EMAIL, MEMBER_AUTH_KAKAO_USER_PROVIDER_ID, SocialProvider.KAKAO);

    TempTokenInfo testGoogleTempTokenInfo =
            new TempTokenInfo(MEMBER_AUTH_GOOGLE_USER_EMAIL, MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID, SocialProvider.GOOGLE);

    TempTokenInfo testKakaoTempTokenInfoWithBasicEmail =
            new TempTokenInfo(MEMBER_AUTH_BASIC_USER_EMAIL, MEMBER_AUTH_KAKAO_USER_PROVIDER_ID, SocialProvider.KAKAO);

    TempTokenInfo testGoogleTempTokenInfoWithBasicEmail =
            new TempTokenInfo(MEMBER_AUTH_BASIC_USER_EMAIL, MEMBER_AUTH_GOOGLE_USER_PROVIDER_ID, SocialProvider.GOOGLE);
}
