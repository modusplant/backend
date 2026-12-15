package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PostAutoReportJpaRepository extends JpaRepository<PostAutoReportEntity, String> {
}
