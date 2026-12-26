package cloud.mingu.api.note.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cloud.mingu.api.note.entity.NoteContent;

public interface NoteContentRepository extends JpaRepository<NoteContent, Long> {

	/** 공개 API는 이 메서드로만 조회한다. 편집본이 새어 나가지 않게 조건을 한 곳에 둔다. */
	@Query("""
			select c from NoteContent c join fetch c.note n left join fetch c.category
			where c.version = cloud.mingu.api.content.ContentVersion.PUBLISHED
			order by c.studyDate desc, n.id desc
			""")
	List<NoteContent> findAllPublished();

	/** 관리자용. 편집본과 공개본을 모두, 나중에 만든 글부터 조회한다. */
	@Query("select c from NoteContent c join fetch c.note n left join fetch c.category order by n.id desc")
	List<NoteContent> findAllVersions();

	/** 관리자용. 글 하나의 편집본과 공개본. */
	@Query("select c from NoteContent c left join fetch c.category where c.note.id = :noteId")
	List<NoteContent> findByNoteId(Long noteId);

}
