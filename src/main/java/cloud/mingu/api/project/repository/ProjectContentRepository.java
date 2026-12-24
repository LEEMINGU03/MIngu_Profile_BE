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

}
