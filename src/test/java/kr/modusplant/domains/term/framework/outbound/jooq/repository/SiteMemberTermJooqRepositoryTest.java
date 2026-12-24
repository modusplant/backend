package kr.modusplant.domains.term.framework.outbound.jooq.repository;

import kr.modusplant.domains.term.common.util.usecase.model.SiteMemberTermReadModelTestUtils;
import kr.modusplant.domains.term.framework.outbound.jooq.mapper.SiteMemberTermJooqMapper;
import kr.modusplant.domains.term.usecase.model.SiteMemberTermReadModel;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class SiteMemberTermJooqRepositoryTest implements SiteMemberTermReadModelTestUtils {

    @Test
    @DisplayName("탈퇴한 회원과 탈퇴하지 않은 회원의 약관 동의로 List 반환")
    void testFindAll_givenWithdrawnAndNotWithdrawnMembers_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createReadModelResult());
        SiteMemberTermJooqRepository repository = new SiteMemberTermJooqRepository(
                provider.createDslContext(), new SiteMemberTermJooqMapper());

        // when & then
        assertThat(repository.findAll())
                .containsExactly(testSiteMemberTermReadModel, testWithdrawnSiteMemberTermReadModel);
        assertThat(provider.getOnlyRecordedStatement().sql())
                .endsWith("from site_member_term join site_member on site_member_term.uuid = site_member.uuid");
    }

    private Result<?> createReadModelResult() {
        return createResult(Arrays.stream(
                new SiteMemberTermReadModel[]{
                        SiteMemberTermReadModelTestUtils.testSiteMemberTermReadModel,
                        SiteMemberTermReadModelTestUtils.testWithdrawnSiteMemberTermReadModel})
                .map(readModel -> new Object[]{
                        readModel.uuid(),
                        readModel.isWithdrawn(),
                        readModel.agreedTermsOfUseVersion(),
                        readModel.agreedPrivacyPolicyVersion(),
                        readModel.agreedCommunityPolicyVersion()
                })
                .toArray(Object[][]::new));
    }
}
