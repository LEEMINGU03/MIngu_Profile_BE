package cloud.mingu.api.project;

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

/** 개발용 DB를 함께 쓰므로 테스트가 만든 프로젝트만 골라 확인한다. 끝나면 모두 취소된다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	EntityManagerFactory entityManagerFactory;

	@Test
	void 공개본을_명세의_모양으로_보낸다() throws Exception {
		String id = project(0);
		jdbc.update("""
				INSERT INTO project_content (project_id, version, name, progress, description, body, info_rows, cards)
				VALUES (?, 'PUBLISHED', '자리있어', 'MVP 개발 중', '한 줄 소개', '## 소개',
				 '[{"label": "플랫폼", "value": "Android"}, {"label": "저장소", "value": "github", "url": "https://github.com/a"}]',
				 '[{"label": "빈자리 현황", "color": "#2f7bf0"}, {"imageUrl": "projects/a.png"}]')
				""", Long.valueOf(id));

		assertThat(published(id)).isEqualTo(Map.of(
				"id", id,
				"name", "자리있어",
				"status", "MVP 개발 중",
				"desc", "한 줄 소개",
				"rows", List.of(List.of("플랫폼", "Android"), List.of("저장소", "github", "https://github.com/a")),
				"cards", List.of(Map.of("label", "빈자리 현황", "color", "#2f7bf0"), Map.of("imageUrl", "projects/a.png")),
				"body", "## 소개"));
	}

	@Test
	void 비어_있는_소개는_빼고_빈_목록은_보낸다() throws Exception {
		String id = project(0);
		content(id, "PUBLISHED", "이름만");

		assertThat(published(id)).isEqualTo(Map.of(
				"id", id, "name", "이름만", "status", "", "desc", "", "rows", List.of(), "cards", List.of()));
	}

	@Test
	void 편집본만_있는_프로젝트는_보이지_않는다() throws Exception {
		String id = project(0);
		content(id, "DRAFT", "아직 비밀");

		assertThat(ids()).doesNotContain(id);
	}

	@Test
	void 게시한_뒤_고친_내용은_다시_게시할_때까지_보이지_않는다() throws Exception {
		String id = project(0);
		content(id, "PUBLISHED", "공개한 이름");
		content(id, "DRAFT", "고치는 중인 이름");

		assertThat(published(id)).containsEntry("name", "공개한 이름");
		assertThat(body()).doesNotContain("고치는 중인 이름");
	}

	@Test
	void 정한_순서대로_한_번의_SQL로_조회한다() throws Exception {
		String third = project(3);
		String first = project(1);
		String second = project(2);
		for (String id : List.of(third, first, second)) {
			content(id, "PUBLISHED", "프로젝트");
		}
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();

		List<String> ids = ids();

		assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
		assertThat(ids).containsSubsequence(first, second, third);
		statistics.setStatisticsEnabled(false);
	}

	private String project(int sortOrder) {
		return jdbc.queryForObject("INSERT INTO project (sort_order) VALUES (?) RETURNING id", String.class, sortOrder);
	}

	private void content(String projectId, String version, String name) {
		jdbc.update("INSERT INTO project_content (project_id, version, name, progress, description) VALUES (?, ?, ?, '', '')",
				Long.valueOf(projectId), version, name);
	}

	private String body() throws Exception {
		return mvc.perform(get("/projects")).andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	private List<String> ids() throws Exception {
		return JsonPath.read(body(), "$[*].id");
	}

	private Map<String, Object> published(String id) throws Exception {
		List<Map<String, Object>> found = JsonPath.read(body(), "$[?(@.id == '" + id + "')]");
		assertThat(found).hasSize(1);
		return found.get(0);
	}

}
