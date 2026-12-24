package cloud.mingu.api.project.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cloud.mingu.api.project.entity.ProjectContent;

public interface ProjectContentRepository extends JpaRepository<ProjectContent, Long> {

	/** 공개 API는 이 메서드로만 조회한다. 편집본이 새어 나가지 않게 조건을 한 곳에 둔다. */
	@Query("""
			select c from ProjectContent c join fetch c.project p
			where c.version = cloud.mingu.api.content.ContentVersion.PUBLISHED
			order by p.sortOrder, p.id desc
			""")
	List<ProjectContent> findAllPublished();

	/** 관리자용. 편집본과 공개본을 모두 조회한다. */
	@Query("select c from ProjectContent c join fetch c.project p order by p.sortOrder, p.id desc")
	List<ProjectContent> findAllVersions();

	/** 관리자용. 프로젝트 하나의 편집본과 공개본. */
	List<ProjectContent> findByProjectId(Long projectId);

}
