package cloud.mingu.api.note.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 공부 기록의 카테고리. 편집본이 없어서 이름과 색을 바꾸면 공개 화면에 바로 반영된다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NoteCategory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	private String color;

	private int sortOrder;

	public NoteCategory(String name) {
		this.name = name;
	}

}
