package cloud.mingu.api.note.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import cloud.mingu.api.note.entity.Note;

public interface NoteRepository extends JpaRepository<Note, Long> {

	/** 편집본과 공개본은 DB의 ON DELETE CASCADE로 함께 지워진다. 지운 글 수를 돌려준다. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from Note n where n.id = :id")
	int deleteWithContents(Long id);

}
