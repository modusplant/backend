package kr.modusplant.domains.member.usecase.response;

import kr.modusplant.domains.member.common.util.usecase.response.ProposalOrBugReportPrepareResponseTestUtils;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATH_1;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_STORAGE_URL_1;
import static kr.modusplant.shared.library.jackson.JacksonConfig.objectMapper;
import static org.assertj.core.api.Assertions.assertThat;

class ProposalOrBugReportPrepareResponseTest implements ProposalOrBugReportPrepareResponseTestUtils {
    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(objectMapper());

    @Test
    @DisplayName("스토리지 URL을 마스킹한 String 반환")
    void testImagePrepareResponseToString_givenStorageUrl_willReturnString() {
        // when
        String result = testProposalOrBugReportImagePrepareResponse1.toString();

        // then
        assertThat(result)
                .contains(TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATH_1)
                .doesNotContain(TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_STORAGE_URL_1)
                .contains("storageUrl=***");
    }
}
