package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.compositekey.CommentAutoReportCompositeKey;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.CommentAutoReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommentAutoReportJpaRepository
        extends JpaRepository<CommentAutoReportEntity, CommentAutoReportCompositeKey> {
}
