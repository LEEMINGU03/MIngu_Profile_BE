package cloud.mingu.api.project.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 프로젝트가 있는 동안 유지되는 값. 고칠 수 있는 내용은 ProjectContent에 있다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Project {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Setter
	private int sortOrder;

	private Instant createdAt;

	public Project(int sortOrder) {
		this.sortOrder = sortOrder;
		this.createdAt = Instant.now();
	}

}
