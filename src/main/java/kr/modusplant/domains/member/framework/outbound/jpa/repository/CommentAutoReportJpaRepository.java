package kr.modusplant.domains.member.framework.outbound.jpa.repository;

import kr.modusplant.domains.member.framework.outbound.jpa.compositekey.CommentAutoReportCompositeKey;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.CommentAutoReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommentAutoReportJpaRepository
        extends JpaRepository<CommentAutoReportEntity, CommentAutoReportCompositeKey> {
}
