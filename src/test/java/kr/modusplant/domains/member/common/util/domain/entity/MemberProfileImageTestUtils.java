package kr.modusplant.domains.member.common.util.domain.entity;

import kr.modusplant.domains.member.domain.entity.MemberProfileImage;

import static kr.modusplant.domains.member.common.util.domain.vo.MemberProfileImageBytesTestUtils.testMemberProfileImageBytes;
import static kr.modusplant.domains.member.common.util.domain.vo.MemberProfileImagePathTestUtils.testMemberProfileImagePath;
import static kr.modusplant.domains.member.common.util.domain.vo.nullobject.EmptyMemberProfileImageBytesTestUtils.testEmptyMemberProfileImageBytes;
import static kr.modusplant.domains.member.common.util.domain.vo.nullobject.EmptyMemberProfileImagePathTestUtils.testEmptyMemberProfileImagePath;

public interface MemberProfileImageTestUtils {
    MemberProfileImage testMemberProfileImage = MemberProfileImage.create(testMemberProfileImagePath, testMemberProfileImageBytes);
    MemberProfileImage testMemberProfileImageWithEmptyPathAndBytes = MemberProfileImage.create(testEmptyMemberProfileImagePath, testEmptyMemberProfileImageBytes);
}
