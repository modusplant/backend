package kr.modusplant.domains.term.framework.inbound.web.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kr.modusplant.domains.term.adapter.controller.SiteMemberTermController;
import kr.modusplant.domains.term.domain.vo.SiteMemberTermId;
import kr.modusplant.domains.term.usecase.request.SiteMemberTermCreateRequest;
import kr.modusplant.domains.term.usecase.request.SiteMemberTermUpdateRequest;
import kr.modusplant.domains.term.usecase.response.SiteMemberTermListItemResponse;
import kr.modusplant.domains.term.usecase.response.SiteMemberTermResponse;
import kr.modusplant.infrastructure.security.util.SecurityAssertionUtils;
import kr.modusplant.shared.library.jackson.DataResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "사이트 회원 약관 API", description = "사이트 회원 약관의 생성, 수정, 조회 기능을 관리하는 API 입니다.")
@RestController
@RequestMapping("/api/v1/member/terms")
@RequiredArgsConstructor
@Validated
public class SiteMemberTermRestController {
    private final SiteMemberTermController siteMemberTermController;

    @Operation(summary = "사이트 회원 약관 등록 API", description = "사이트 회원 약관을 등록합니다.")
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DataResponse<SiteMemberTermResponse>> registerSiteMemberTerm(
            @RequestBody @Valid SiteMemberTermCreateRequest request,
            @AuthenticationPrincipal(expression = "uuid") UUID callerUuid) {
        SecurityAssertionUtils.requireSelf(callerUuid, request.uuid());
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(siteMemberTermController.register(request)));
    }

    @Operation(summary = "사이트 회원 약관 수정 API", description = "사이트 회원 약관을 수정합니다.")
    @PutMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DataResponse<SiteMemberTermResponse>> updateSiteMemberTerm(
            @RequestBody @Valid SiteMemberTermUpdateRequest request,
            @AuthenticationPrincipal(expression = "uuid") UUID callerUuid) {
        SecurityAssertionUtils.requireSelf(callerUuid, request.uuid());
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(siteMemberTermController.update(request)));
    }

    @Operation(summary = "사이트 회원 약관 삭제 API", description = "사이트 회원 약관을 삭제합니다.")
    @DeleteMapping("/{uuid}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DataResponse<Void>> deleteSiteMemberTerm(
        @PathVariable @NotNull UUID uuid,
        @AuthenticationPrincipal(expression = "uuid") UUID callerUuid) {
        SecurityAssertionUtils.requireSelf(callerUuid, uuid);
        siteMemberTermController.delete(SiteMemberTermId.fromUuid(uuid));
        return ResponseEntity.status(HttpStatus.OK).body(DataResponse.ok());
    }

    @Operation(summary = "사이트 회원 약관 조회 API", description = "사이트 회원 약관을 조회합니다.")
    @GetMapping("/{uuid}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DataResponse<SiteMemberTermResponse>> getSiteMemberTerm(
            @PathVariable @NotNull UUID uuid,
            @AuthenticationPrincipal(expression = "uuid") UUID callerUuid) {
        SecurityAssertionUtils.requireSelf(callerUuid, uuid);
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(siteMemberTermController.getSiteMemberTerm(SiteMemberTermId.fromUuid(uuid))));
    }

    @Operation(summary = "사이트 회원 약관 목록 조회 API", description = "사이트 회원 약관 목록을 조회합니다.")
    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<DataResponse<List<SiteMemberTermListItemResponse>>> getSiteMemberTermList() {
        return ResponseEntity.status(HttpStatus.OK).body(
                DataResponse.ok(siteMemberTermController.getSiteMemberTermList()));
    }
}
