package kr.modusplant.domains.account.social.usecase.port.repository;


import kr.modusplant.domains.account.shared.kernel.AccountId;
import kr.modusplant.domains.account.social.domain.vo.AgreedTerms;
import kr.modusplant.domains.account.social.domain.vo.NewSocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialCredentials;
import kr.modusplant.shared.kernel.Email;
import kr.modusplant.shared.kernel.Nickname;

import java.util.Optional;

public interface SocialIdentityRepository {

    Optional<SocialAccountProfile> getSocialAccountProfileByEmail(Email email);

    SocialAccountProfile getSocialAccountProfileByAccountId(AccountId accountId);

    SocialAccountProfile updateLoggedInAtAndGetProfile(AccountId accountId);

    SocialAccountProfile saveSocialAccount(NewSocialAccountProfile profile, String intro, AgreedTerms agreedTerms);

    SocialAccountProfile updateSocialLinkedAccount(AccountId accountId, SocialCredentials socialCredentials);

    void updateSocialUnlinkedAccount(AccountId accountId);

    boolean existsByNickname(Nickname nickname);
}
