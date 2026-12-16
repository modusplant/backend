package kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository;

import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.entity.PostAutoAbuseReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PostAutoAbuseReportJpaRepository extends JpaRepository<PostAutoAbuseReportEntity, String> {
    void deleteByPostUlid(String postUlid);
}
