package cloud.mingu.api.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManagerFactory;

/** 개발용 DB를 함께 쓰므로 테스트가 만든 글과 카테고리만 골라 확인한다. 끝나면 모두 취소된다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NoteApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	EntityManagerFactory entityManagerFactory;

	@Test
	void 공개본을_명세의_모양으로_보낸다() throws Exception {
		String id = note();
		jdbc.update("""
				INSERT INTO note_content (note_id, version, category_id, title, study_date, period, progress, body, image_url)
				VALUES (?, 'PUBLISHED', ?, 'Three.js', '2026-12', '2026 2학기', '제작 중', '## 소제목', 'notes/a.jpg')
				""", Long.valueOf(id), category("테스트-기술", null, 0));

		assertThat(published(id)).isEqualTo(Map.of(
				"id", id, "date", "2026-12", "title", "Three.js", "category", "테스트-기술", "period", "2026 2학기",
				"status", "제작 중", "body", "## 소제목", "imageUrl", "notes/a.jpg"));
	}

	@Test
	void 비어_있는_선택_항목은_뺀다() throws Exception {
		String id = note();
		content(id, "PUBLISHED", "제목만", "2026-12-24", null);

		assertThat(published(id)).isEqualTo(Map.of("id", id, "date", "2026-12-24", "title", "제목만", "body", ""));
	}

	@Test
	void 편집본의_글과_내용은_보이지_않는다() throws Exception {
		String draftOnly = note();
		content(draftOnly, "DRAFT", "아직 비밀", "2026-12-24", null);
		String changed = note();
		content(changed, "PUBLISHED", "공개한 제목", "2026-12-24", null);
		content(changed, "DRAFT", "고치는 중인 제목", "2026-12-24", null);

		assertThat(ids()).contains(changed).doesNotContain(draftOnly);
		assertThat(published(changed)).containsEntry("title", "공개한 제목");
		assertThat(body("/notes")).doesNotContain("아직 비밀", "고치는 중인 제목");
	}

	@Test
	void 날짜_최신순이고_같으면_나중에_만든_글이_먼저다_SQL은_한_번이다() throws Exception {
		Long category = category("테스트-순서", null, 0);
		String old = note();
		String sameFirst = note();
		String sameSecond = note();
		String newest = note();
		content(newest, "PUBLISHED", "글", "2026-12-24", category);
		content(sameFirst, "PUBLISHED", "글", "2026-12-01", category);
		content(sameSecond, "PUBLISHED", "글", "2026-12-01", null);
		content(old, "PUBLISHED", "글", "2026-11", category);
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();

		List<String> ids = ids();

		assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
		assertThat(ids).containsSubsequence(newest, sameSecond, sameFirst, old);
		statistics.setStatisticsEnabled(false);
	}

	@Test
	void 공개된_글이_있는_카테고리만_순서와_이름순으로_보낸다() throws Exception {
		Long last = category("테스트-가", null, 1002);
		Long second = category("테스트-다", null, 1001);
		Long first = category("테스트-나", "#2f7bf0", 1001);
		Long draftOnly = category("테스트-비밀", null, 1000);
		category("테스트-빈것", "#2f7bf0", 1000);
		for (Long id : List.of(last, second, first, first)) {
			content(note(), "PUBLISHED", "글", "2026-12", id);
		}
		content(note(), "DRAFT", "글", "2026-12", draftOnly);

		List<Map<String, Object>> found = JsonPath.read(body("/note-categories"), "$[?(@.name =~ /테스트-.*/)]");

		assertThat(found).containsExactly(Map.of("name", "테스트-나", "color", "#2f7bf0"), Map.of("name", "테스트-다"),
				Map.of("name", "테스트-가"));
	}

	private String note() {
		return jdbc.queryForObject("INSERT INTO note DEFAULT VALUES RETURNING id", String.class);
	}

	private Long category(String name, String color, int sortOrder) {
		return jdbc.queryForObject("INSERT INTO note_category (name, color, sort_order) VALUES (?, ?, ?) RETURNING id",
				Long.class, name, color, sortOrder);
	}

	private void content(String noteId, String version, String title, String date, Long categoryId) {
		jdbc.update("""
				INSERT INTO note_content (note_id, version, title, study_date, category_id, body)
				VALUES (?, ?, ?, ?, ?, '')
				""", Long.valueOf(noteId), version, title, date, categoryId);
	}

	private String body(String path) throws Exception {
		return mvc.perform(get(path)).andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	private List<String> ids() throws Exception {
		return JsonPath.read(body("/notes"), "$[*].id");
	}

	private Map<String, Object> published(String id) throws Exception {
		List<Map<String, Object>> found = JsonPath.read(body("/notes"), "$[?(@.id == '" + id + "')]");
		assertThat(found).hasSize(1);
		return found.get(0);
	}

}
