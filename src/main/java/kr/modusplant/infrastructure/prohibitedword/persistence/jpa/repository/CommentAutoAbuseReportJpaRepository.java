package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoAbuseReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoAbuseReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommentAutoAbuseReportJpaRepository
        extends JpaRepository<CommentAutoAbuseReportEntity, CommentAutoAbuseReportCompositeKey> {
}
