package kr.modusplant.domains.term.adapter.mapper;

import kr.modusplant.domains.term.common.util.domain.aggregate.SiteMemberTermTestUtils;
import kr.modusplant.domains.term.usecase.port.mapper.SiteMemberTermMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.term.common.util.usecase.model.SiteMemberTermReadModelTestUtils.testSiteMemberTermReadModel;
import static kr.modusplant.domains.term.common.util.usecase.model.SiteMemberTermReadModelTestUtils.testWithdrawnSiteMemberTermReadModel;
import static kr.modusplant.domains.term.common.util.usecase.response.SiteMemberTermListItemResponseTestUtils.testSiteMemberTermListItemResponse;
import static kr.modusplant.domains.term.common.util.usecase.response.SiteMemberTermListItemResponseTestUtils.testWithdrawnSiteMemberTermListItemResponse;
import static kr.modusplant.domains.term.common.util.usecase.response.SiteMemberTermResponseTestUtils.testSiteMemberTermResponse;
import static org.assertj.core.api.Assertions.assertThat;

class SiteMemberTermMapperImplTest implements SiteMemberTermTestUtils {
    private final SiteMemberTermMapper siteMemberTermMapper = new SiteMemberTermMapperImpl();

    @Test
    @DisplayName("toSiteMemberTermResponse로 응답 반환")
    void testToSiteMemberTermResponse_givenValidSiteMemberTerm_willReturnResponse() {
        assertThat(siteMemberTermMapper.toSiteMemberTermResponse(testSiteMemberTerm)).isEqualTo(testSiteMemberTermResponse);
    }

    @Test
    @DisplayName("탈퇴하지 않은 회원의 읽기 모델로 식별자가 있는 응답 반환")
    void testToSiteMemberTermListItemResponse_givenNotWithdrawnMember_willReturnResponse() {
        assertThat(siteMemberTermMapper.toSiteMemberTermListItemResponse(testSiteMemberTermReadModel))
                .isEqualTo(testSiteMemberTermListItemResponse);
    }

    @Test
    @DisplayName("탈퇴한 회원의 읽기 모델로 식별자가 null인 응답 반환")
    void testToSiteMemberTermListItemResponse_givenWithdrawnMember_willReturnResponse() {
        assertThat(siteMemberTermMapper.toSiteMemberTermListItemResponse(testWithdrawnSiteMemberTermReadModel))
                .isEqualTo(testWithdrawnSiteMemberTermListItemResponse);
    }
}
