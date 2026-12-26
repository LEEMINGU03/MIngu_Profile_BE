package cloud.mingu.api.note.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;

/** 공부 기록이 있는 동안 유지되는 값. 고칠 수 있는 내용은 NoteContent에 있다. */
@Entity
@Getter
public class Note {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Instant createdAt = Instant.now();

}
