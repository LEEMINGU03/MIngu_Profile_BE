package cloud.mingu.api.note.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import cloud.mingu.api.note.entity.NoteCategory;

public interface NoteCategoryRepository extends JpaRepository<NoteCategory, Long> {

	/** 공개된 글이 있는 카테고리만. 임시저장 글의 카테고리가 새어 나가지 않게 한다. */
	@Query("""
			select c from NoteCategory c
			where exists (select 1 from NoteContent n
				where n.category = c and n.version = cloud.mingu.api.content.ContentVersion.PUBLISHED)
			order by c.sortOrder, c.name
			""")
	List<NoteCategory> findAllPublished();

	Optional<NoteCategory> findByName(String name);

	/**
	 * 카테고리를 만들고 지우는 작업을 한 번에 하나씩만 하게 한다. 조회는 막지 않으며, 트랜잭션이 끝나면 풀린다.
	 * 여러 글을 동시에 저장할 때 같은 이름을 두 번 만들거나, 다른 글이 막 쓰기 시작한 카테고리를 지우지 않게 한다.
	 */
	@Modifying
	@Query(value = "LOCK TABLE note_category IN SHARE ROW EXCLUSIVE MODE", nativeQuery = true)
	void lock();

	/** 자동 저장으로 남은 입력 중이던 이름을 지운다. 색을 정한 카테고리는 쓰는 글이 없어도 남긴다. */
	@Modifying(flushAutomatically = true)
	@Query("""
			delete from NoteCategory c
			where c.color is null and not exists (select 1 from NoteContent n where n.category = c)
			""")
	void deleteUnused();

}
