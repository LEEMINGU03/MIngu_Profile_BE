package cloud.mingu.api.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import cloud.mingu.api.project.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {

	@Query("select coalesce(min(p.sortOrder), 0) from Project p")
	int findFirstSortOrder();

	/** 편집본과 공개본은 DB의 ON DELETE CASCADE로 함께 지워진다. 지운 프로젝트 수를 돌려준다. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from Project p where p.id = :id")
	int deleteWithContents(Long id);

}
