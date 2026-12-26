package cloud.mingu.api.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

/** 분석서 2장의 상태 흐름과 카테고리 처리. 개발용 DB를 함께 쓰며, 끝나면 모두 취소된다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NoteAdminApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void 새_글은_오늘_날짜의_빈_편집본이고_공개되지_않는다() throws Exception {
		String id = create();

		assertThat(draft(id)).isEqualTo(Map.of(
				"id", id, "date", LocalDate.now(ZoneId.of("Asia/Seoul")).toString(), "title", "", "body", ""));
		assertThat(entry(id).get("live")).isNull();
		assertThat(publicBody("/notes")).doesNotContain("\"id\":\"" + id + "\"");
	}

	@Test
	void 저장하면_편집본_전체가_바뀌고_뺀_항목은_비워진다() throws Exception {
		String id = create();
		save(id, """
				{"id": "999", "date": "2026-12", "title": "Three.js", "category": " 테스트-기술 ", "period": "2026 2학기",
				 "status": "제작 중", "body": "## 소제목", "imageUrl": "notes/a.jpg"}
				""").andExpect(status().isOk());

		assertThat(draft(id)).isEqualTo(Map.of(
				"id", id, "date", "2026-12", "title", "Three.js", "category", "테스트-기술", "period", "2026 2학기",
				"status", "제작 중", "body", "## 소제목", "imageUrl", "notes/a.jpg"));

		save(id, "{\"date\": \"\", \"title\": \"\", \"body\": \"\"}").andExpect(status().isOk());
		assertThat(draft(id)).isEqualTo(Map.of("id", id, "date", "", "title", "", "body", ""));
	}

	@Test
	void 임시저장에서_게시_수정_다시_게시_취소까지() throws Exception {
		String id = create();

		save(id, note("처음", null)).andExpect(jsonPath("$.live").isEmpty());
		assertThat(publicTitles(id)).isEmpty();

		publish(id).andExpect(status().isOk());
		assertThat(entry(id).get("live")).isEqualTo(draft(id));
		assertThat(publicTitles(id)).containsExactly("처음");

		save(id, note("고침", null)).andExpect(jsonPath("$.live.title").value("처음"));
		assertThat(publicTitles(id)).containsExactly("처음");

		publish(id).andExpect(jsonPath("$.live.title").value("고침"));
		assertThat(publicTitles(id)).containsExactly("고침");

		// 두 번 취소해도 성공이고, 편집본은 남는다
		for (int i = 0; i < 2; i++) {
			send(delete("/admin/notes/" + id + "/publish"), null).andExpect(status().isOk())
				.andExpect(jsonPath("$.draft.title").value("고침"))
				.andExpect(jsonPath("$.live").isEmpty());
		}
		assertThat(publicTitles(id)).isEmpty();
	}

	@Test
	void 삭제하면_편집본과_공개본과_쓰지_않는_카테고리가_지워진다() throws Exception {
		String id = create();
		save(id, note("지울 것", "테스트-지울것"));
		publish(id);

		send(delete("/admin/notes/" + id), null).andExpect(status().isNoContent());

		assertThat(publicTitles(id)).isEmpty();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM note_content WHERE note_id = ?", Integer.class,
				Long.valueOf(id))).isZero();
		assertThat(categories()).isEmpty();
	}

	@Test
	void 없는_글은_404다() throws Exception {
		for (MockHttpServletRequestBuilder request : List.of(put("/admin/notes/0"), delete("/admin/notes/0"),
				post("/admin/notes/0/publish"), delete("/admin/notes/0/publish"))) {
			send(request, note("제목", null)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		}
	}

	@Test
	void 목록은_편집본의_날짜_최신순이다() throws Exception {
		String old = create();
		String sameFirst = create();
		String sameSecond = create();
		save(old, dated("2026-12-24"));
		publish(old);
		save(old, dated("2026-11")); // 공개본의 날짜가 더 최신이어도 편집본의 날짜로 정한다
		save(sameFirst, dated("2026-12-01"));
		save(sameSecond, dated("2026-12-01"));

		List<String> ids = JsonPath.read(adminBody(), "$[*].draft.id");
		assertThat(ids).containsSubsequence(sameSecond, sameFirst, old);
	}

	@Test
	void 입력_중이던_카테고리_이름은_남지_않는다() throws Exception {
		String id = create();

		save(id, note("글", "테스트-기"));
		save(id, note("글", "테스트-기술"));

		assertThat(categories()).containsExactly("테스트-기술");
	}

	@Test
	void 다른_글이나_공개본이_쓰는_카테고리와_색을_정한_카테고리는_남는다() throws Exception {
		jdbc.update("INSERT INTO note_category (name, color) VALUES ('테스트-색', '#2f7bf0')");
		String a = create();
		String b = create();
		save(a, note("글", "테스트-함께"));
		save(b, note("글", "테스트-함께"));
		save(a, note("글", "테스트-공개"));
		publish(a);

		save(a, note("글", null));

		assertThat(categories()).containsExactlyInAnyOrder("테스트-색", "테스트-함께", "테스트-공개");
	}

	@Test
	void 임시저장_글만_있는_카테고리는_게시할_때까지_보이지_않는다() throws Exception {
		String id = create();
		save(id, note("글", "테스트-비밀"));
		assertThat(publicBody("/note-categories")).doesNotContain("테스트-비밀");

		publish(id);
		assertThat(publicBody("/note-categories")).contains("테스트-비밀");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "2026-12", "2026-12-24", "2028-02-29" })
	void 빈_날짜와_실제_날짜는_저장된다(String date) throws Exception {
		save(create(), dated(date)).andExpect(status().isOk()).andExpect(jsonPath("$.draft.date").value(date));
	}

	@ParameterizedTest
	@ValueSource(strings = { "2026-1", "2026-13", "2026-02-30", "2026-12-24 ", "26-12-24", "2026" })
	void 잘못된_날짜는_저장하지_않는다(String date) throws Exception {
		rejected(create(), dated(date), "date");
	}

	@Test
	void 제목과_날짜가_비어_있으면_게시할_수_없다() throws Exception {
		String id = create();
		save(id, "{\"date\": \"\", \"title\": \" \", \"body\": \"\"}").andExpect(status().isOk());

		publish(id).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("NOT_PUBLISHABLE"))
			.andExpect(jsonPath("$.errors[0].field").value("title"))
			.andExpect(jsonPath("$.errors[1].field").value("date"));
	}

	@ParameterizedTest
	@CsvSource({ "notes/a.jpg,200", "https://img.example/a.png,200", "javascript:alert(1),409", "//evil.example/a.png,409" })
	void 표지는_https_주소나_사이트_안의_경로만_게시된다(String imageUrl, int expected) throws Exception {
		String id = create();
		save(id, "{\"date\": \"2026-12\", \"title\": \"글\", \"body\": \"\", \"imageUrl\": \"" + imageUrl + "\"}")
			.andExpect(status().isOk());

		publish(id).andExpect(status().is(expected));
	}

	@Test
	void 입력_규칙에_맞지_않으면_저장하지_않는다() throws Exception {
		String id = create();
		save(id, note("원래 제목", null));

		rejected(id, note("가".repeat(201), null), "title");
		rejected(id, note("제목", "가".repeat(51)), "category");
		rejected(id, "{\"title\": \"제목\", \"body\": \"\"}", "date");
		rejected(id, "{\"date\": \"\", \"title\": \"제목\"}", "body");

		assertThat(draft(id)).containsEntry("title", "원래 제목");
	}

	private String create() throws Exception {
		return JsonPath.read(text(send(post("/admin/notes"), null).andExpect(status().isCreated())), "$.draft.id");
	}

	private ResultActions save(String id, String json) throws Exception {
		return send(put("/admin/notes/" + id), json);
	}

	private ResultActions publish(String id) throws Exception {
		return send(post("/admin/notes/" + id + "/publish"), null);
	}

	private void rejected(String id, String json, String field) throws Exception {
		save(id, json).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value(field));
	}

	private String note(String title, String category) {
		return "{\"date\": \"2026-12-24\", \"title\": \"" + title + "\", \"body\": \"\""
				+ (category == null ? "" : ", \"category\": \"" + category + "\"") + "}";
	}

	private String dated(String date) {
		return "{\"date\": \"" + date + "\", \"title\": \"글\", \"body\": \"\"}";
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
		request.with(user("admin")).with(csrf());
		return mvc.perform(json == null ? request : request.contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private String text(ResultActions result) throws Exception {
		return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	private String adminBody() throws Exception {
		return text(mvc.perform(get("/admin/notes").with(user("admin"))).andExpect(status().isOk()));
	}

	private String publicBody(String path) throws Exception {
		return text(mvc.perform(get(path)).andExpect(status().isOk()));
	}

	private List<String> publicTitles(String id) throws Exception {
		return JsonPath.read(publicBody("/notes"), "$[?(@.id == '" + id + "')].title");
	}

	private List<String> categories() {
		return jdbc.queryForList("SELECT name FROM note_category WHERE name LIKE '테스트-%'", String.class);
	}

	private Map<String, Object> entry(String id) throws Exception {
		List<Map<String, Object>> found = JsonPath.read(adminBody(), "$[?(@.draft.id == '" + id + "')]");
		assertThat(found).hasSize(1);
		return found.get(0);
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> draft(String id) throws Exception {
		return (Map<String, Object>) entry(id).get("draft");
	}

}
