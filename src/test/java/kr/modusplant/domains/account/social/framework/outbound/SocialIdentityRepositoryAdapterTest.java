package kr.modusplant.domains.account.social.framework.outbound;

import kr.modusplant.domains.account.identity.common.util.framework.outbound.jpa.entity.MemberAuthEntityTestUtils;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.entity.MemberAuthEntity;
import kr.modusplant.domains.account.identity.framework.outbound.jpa.repository.MemberAuthJpaRepository;
import kr.modusplant.domains.account.social.common.util.domain.vo.AgreedTermsTestUtils;
import kr.modusplant.domains.account.social.common.util.domain.vo.SocialAccountProfileTestUtils;
import kr.modusplant.domains.account.social.domain.vo.NewSocialAccountProfile;
import kr.modusplant.domains.account.social.domain.vo.SocialAccountProfile;
import kr.modusplant.domains.account.social.framework.outbound.jpa.mapper.supers.SocialIdentityJpaMapper;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberEntityTestUtils;
import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.MemberProfileEntityTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberProfileEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberProfileJpaRepository;
import kr.modusplant.domains.term.common.util.framework.outbound.jpa.entity.MemberTermEntityTestUtils;
import kr.modusplant.domains.term.framework.outbound.jpa.entity.MemberTermEntity;
import kr.modusplant.domains.term.framework.outbound.jpa.repository.MemberTermJpaRepository;
import kr.modusplant.shared.kernel.Nickname;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class SocialIdentityRepositoryAdapterTest implements SocialAccountProfileTestUtils, AgreedTermsTestUtils, MemberEntityTestUtils, MemberAuthEntityTestUtils, MemberTermEntityTestUtils, MemberProfileEntityTestUtils {
    private final MemberJpaRepository memberJpaRepository = mock(MemberJpaRepository.class);
    private final MemberAuthJpaRepository memberAuthJpaRepository = mock(MemberAuthJpaRepository.class);
    private final MemberProfileJpaRepository memberProfileJpaRepository = mock(MemberProfileJpaRepository.class);
    private final MemberTermJpaRepository memberTermJpaRepository = mock(MemberTermJpaRepository.class);
    private final SocialIdentityJpaMapper socialIdentityJpaMapper = mock(SocialIdentityJpaMapper.class);
    private final SocialIdentityRepositoryAdapter socialIdentityRepositoryAdapter = new SocialIdentityRepositoryAdapter(
            memberJpaRepository, memberAuthJpaRepository, memberProfileJpaRepository, memberTermJpaRepository, socialIdentityJpaMapper
    );

    private MemberEntity basicMemberEntity;
    private MemberEntity kakaoMemberEntity;
    private MemberAuthEntity basicMemberAuthEntity;
    private MemberAuthEntity kakaoMemberAuthEntity;

    @BeforeEach
    void setUp() {
        basicMemberEntity = createMemberBasicUserEntityWithUuid();
        kakaoMemberEntity = createMemberKakaoUserEntityWithUuid();
        basicMemberAuthEntity = createMemberAuthBasicUserEntityBuilder()
                .member(basicMemberEntity)
                .build();
        kakaoMemberAuthEntity = createMemberAuthKakaoUserEntityBuilder()
                .member(kakaoMemberEntity)
                .build();
    }

    @Test
    @DisplayName("이메일로 계정 조회 시 SocialAccountProfile을 반환")
    void testGetSocialAccountProfileByEmail_givenEmail_willReturnOptionalSocialAccountProfile() {
        // given
        given(memberAuthJpaRepository.findByEmail(testNormalUserEmail.getValue())).willReturn(Optional.of(basicMemberAuthEntity));
        given(socialIdentityJpaMapper.toSocialAccountProfile(basicMemberEntity, basicMemberAuthEntity)).willReturn(testBasicSocialAccountProfile);

        // when
        Optional<SocialAccountProfile> result = socialIdentityRepositoryAdapter.getSocialAccountProfileByEmail(testNormalUserEmail);

        // then
        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(testBasicSocialAccountProfile);
    }

    @Test
    @DisplayName("존재하지 않는 이메일로 조회 시 빈 Optional을 반환")
    void testGetSocialAccountProfileByEmail_givenEmail_willReturnOptional() {
        // given
        given(memberAuthJpaRepository.findByEmail(testNormalUserEmail.getValue())).willReturn(Optional.empty());

        // when
        Optional<SocialAccountProfile> result = socialIdentityRepositoryAdapter.getSocialAccountProfileByEmail(testNormalUserEmail);

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("이미 존재하는 닉네임 확인 시 true 반환")
    void testExistsByNickname_givenExistingNickname_willReturnTrue() {
        // given
        Nickname nickname = testBasicSocialAccountProfile.getNickname();
        given(memberJpaRepository.existsByNickname(nickname.getValue())).willReturn(true);

        // when
        boolean result = socialIdentityRepositoryAdapter.existsByNickname(nickname);

        // then
        assertThat(result).isTrue();
        verify(memberJpaRepository).existsByNickname(nickname.getValue());
    }

    @Test
    @DisplayName("AccountId로 계정 조회 시 SocialAccountProfile을 반환")
    void testGetSocialAccountProfileByAccountId_givenAccountId_willReturnSocialAccountProfile() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue())).willReturn(Optional.of(basicMemberAuthEntity));
        given(socialIdentityJpaMapper.toSocialAccountProfile(basicMemberEntity, basicMemberAuthEntity)).willReturn(testBasicSocialAccountProfile);

        // when
        SocialAccountProfile result = socialIdentityRepositoryAdapter.getSocialAccountProfileByAccountId(testNormalMemberId);

        // then
        assertThat(result).isEqualTo(testBasicSocialAccountProfile);
        assertThat(result.getAccountId().getValue()).isEqualTo(testNormalMemberId.getValue());
    }

    @Test
    @DisplayName("로그인 시각 업데이트 후 SocialAccountProfile을 반환")
    void testUpdateLoggedInAtAndGetProfile_givenAccountId_willReturnSocialAccountProfile() {
        // given
        given(memberJpaRepository.findByUuid(testKakaoAccountId.getValue())).willReturn(Optional.of(kakaoMemberEntity));
        given(memberJpaRepository.save(kakaoMemberEntity)).willReturn(kakaoMemberEntity);
        given(memberAuthJpaRepository.findByMember(kakaoMemberEntity)).willReturn(Optional.of(kakaoMemberAuthEntity));
        given(socialIdentityJpaMapper.toSocialAccountProfile(kakaoMemberEntity, kakaoMemberAuthEntity)).willReturn(testKakaoSocialAccountProfile);

        // when
        SocialAccountProfile result = socialIdentityRepositoryAdapter.updateLoggedInAtAndGetProfile(testKakaoAccountId);

        // then
        assertThat(result).isEqualTo(testKakaoSocialAccountProfile);
        verify(memberJpaRepository).save(kakaoMemberEntity);
    }

    @Test
    @DisplayName("신규 소셜 계정 저장 시 SocialAccountProfile을 반환")
    void testSaveSocialAccount_givenNewSocialAccountProfileAndIntroductionAndAgreedTerms_willReturnSocialAccountProfile() {
        // given
        NewSocialAccountProfile newSocialAccountProfile = NewSocialAccountProfile.create(
                testKakaoSocialAccountProfile.getSocialCredentials(),
                testKakaoSocialAccountProfile.getEmail(),
                testKakaoSocialAccountProfile.getNickname(),
                testKakaoSocialAccountProfile.getRole());
        MemberProfileEntity memberProfileEntity = createMemberProfileBasicUserEntityBuilder()
                .member(kakaoMemberEntity)
                .build();
        MemberTermEntity memberTermEntity = createMemberTermUserEntity();

        given(socialIdentityJpaMapper.toMemberEntity(newSocialAccountProfile.getNickname(), newSocialAccountProfile.getRole())).willReturn(kakaoMemberEntity);
        given(memberJpaRepository.save(kakaoMemberEntity)).willReturn(kakaoMemberEntity);
        given(socialIdentityJpaMapper.toMemberAuthEntity(kakaoMemberEntity, newSocialAccountProfile.getSocialCredentials(), newSocialAccountProfile.getEmail()))
                .willReturn(kakaoMemberAuthEntity);
        given(memberAuthJpaRepository.save(kakaoMemberAuthEntity)).willReturn(kakaoMemberAuthEntity);
        given(socialIdentityJpaMapper.toMemberProfileEntity(eq(kakaoMemberEntity), any(String.class))).willReturn(memberProfileEntity);
        given(socialIdentityJpaMapper.toMemberTermEntity(kakaoMemberEntity, testAgreedTerms)).willReturn(memberTermEntity);
        given(socialIdentityJpaMapper.toSocialAccountProfile(kakaoMemberEntity, kakaoMemberAuthEntity)).willReturn(testKakaoSocialAccountProfile);

        // when
        SocialAccountProfile result = socialIdentityRepositoryAdapter.saveSocialAccount(newSocialAccountProfile, "소개글", testAgreedTerms);

        // then
        assertThat(result).isEqualTo(testKakaoSocialAccountProfile);
        verify(memberJpaRepository).save(kakaoMemberEntity);
        verify(memberAuthJpaRepository).save(kakaoMemberAuthEntity);
        verify(memberProfileJpaRepository).save(memberProfileEntity);
        verify(memberTermJpaRepository).save(memberTermEntity);
    }

    @Test
    @DisplayName("일반 계정에 카카오 소셜 연동 시 SocialAccountProfile을 반환")
    void testUpdateSocialLinkedAccount_givenAccountIdAndSocialCredentials_willReturnSocialAccountProfile() {
        // given
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue())).willReturn(Optional.of(basicMemberAuthEntity));
        given(memberAuthJpaRepository.save(basicMemberAuthEntity)).willReturn(basicMemberAuthEntity);
        given(memberJpaRepository.findByUuid(basicMemberAuthEntity.getUuid())).willReturn(Optional.of(basicMemberEntity));
        given(memberJpaRepository.save(basicMemberEntity)).willReturn(basicMemberEntity);
        given(socialIdentityJpaMapper.toSocialAccountProfile(basicMemberEntity, basicMemberAuthEntity)).willReturn(testBasicKakaoSocialAccountProfile);

        // when
        SocialAccountProfile result = socialIdentityRepositoryAdapter.updateSocialLinkedAccount(testNormalMemberId, testBasicKakaoSocialCredentials);

        // then
        assertThat(result).isEqualTo(testBasicKakaoSocialAccountProfile);
        verify(memberAuthJpaRepository).save(basicMemberAuthEntity);
        verify(memberJpaRepository).save(basicMemberEntity);
    }

    @Test
    @DisplayName("소셜 연동 해제 시 provider와 providerId를 업데이트")
    void testUpdateSocialUnlinkedAccount_givenAccountId_willUpdateProviderAndProviderId() {
        // given
        MemberAuthEntity linkedMemberAuthEntity = createMemberAuthBasicKakaoEntityBuilder()
                .member(basicMemberEntity)
                .build();
        given(memberAuthJpaRepository.findByUuid(testNormalMemberId.getValue())).willReturn(Optional.of(linkedMemberAuthEntity));
        given(memberAuthJpaRepository.save(linkedMemberAuthEntity)).willReturn(basicMemberAuthEntity);

        // when
        socialIdentityRepositoryAdapter.updateSocialUnlinkedAccount(testNormalMemberId);
        
        // then
        verify(memberAuthJpaRepository).findByUuid(testNormalMemberId.getValue());
        verify(memberAuthJpaRepository).save(linkedMemberAuthEntity);
    }


}