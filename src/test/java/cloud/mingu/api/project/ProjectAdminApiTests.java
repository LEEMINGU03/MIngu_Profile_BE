package cloud.mingu.api.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

/** 분석서 2장의 상태 흐름. 개발용 DB를 함께 쓰며, 끝나면 모두 취소된다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectAdminApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void 새_프로젝트는_빈_편집본으로_맨_앞에_생기고_공개되지_않는다() throws Exception {
		String first = create();
		String second = create();

		assertThat(adminIds()).startsWith(second, first);
		assertThat(entry(second)).isEqualTo(entryOf(Map.of(
				"id", second, "name", "", "status", "", "desc", "", "rows", List.of(), "cards", List.of()), null));
		assertThat(publicIds()).doesNotContain(first, second);
	}

	@Test
	void 저장하면_편집본_전체가_바뀌고_뺀_항목은_비워진다() throws Exception {
		String id = create();
		save(id, """
				{"id": "999", "name": "자리있어", "status": "MVP 개발 중", "desc": "한 줄 소개",
				 "rows": [["플랫폼", "Android"], ["저장소", "github", "https://github.com/a"]],
				 "cards": [{"label": "현황", "color": "#2f7bf0"}, {"imageUrl": "projects/a.png"}], "body": "## 소개"}
				""").andExpect(status().isOk());

		assertThat(draft(id)).isEqualTo(Map.of(
				"id", id, "name", "자리있어", "status", "MVP 개발 중", "desc", "한 줄 소개",
				"rows", List.of(List.of("플랫폼", "Android"), List.of("저장소", "github", "https://github.com/a")),
				"cards", List.of(Map.of("label", "현황", "color", "#2f7bf0"), Map.of("imageUrl", "projects/a.png")),
				"body", "## 소개"));

		save(id, named("이름만")).andExpect(status().isOk());
		assertThat(draft(id)).isEqualTo(Map.of(
				"id", id, "name", "이름만", "status", "", "desc", "", "rows", List.of(), "cards", List.of()));
	}

	@Test
	void 임시저장에서_게시_수정_다시_게시_취소까지() throws Exception {
		String id = create();

		save(id, named("처음")).andExpect(jsonPath("$.live").isEmpty());
		assertThat(publicIds()).doesNotContain(id);

		publish(id).andExpect(status().isOk());
		assertThat(entry(id).get("live")).isEqualTo(draft(id));
		assertThat(publicName(id)).isEqualTo("처음");

		save(id, named("고침")).andExpect(jsonPath("$.live.name").value("처음"));
		assertThat(publicName(id)).isEqualTo("처음");

		publish(id).andExpect(jsonPath("$.live.name").value("고침"));
		assertThat(publicName(id)).isEqualTo("고침");

		// 두 번 취소해도 성공이고, 편집본은 남는다
		for (int i = 0; i < 2; i++) {
			send(delete("/admin/projects/" + id + "/publish"), null).andExpect(status().isOk())
				.andExpect(jsonPath("$.draft.name").value("고침"))
				.andExpect(jsonPath("$.live").isEmpty());
		}
		assertThat(publicIds()).doesNotContain(id);

		publish(id).andExpect(status().isOk());
		assertThat(publicName(id)).isEqualTo("고침");
	}

	@Test
	void 공개본을_그대로_저장하면_되돌아간다() throws Exception {
		String id = create();
		save(id, named("공개한 이름"));
		publish(id);
		save(id, named("고치는 중"));

		save(id, named("공개한 이름"));

		assertThat(draft(id)).isEqualTo(entry(id).get("live"));
	}

	@Test
	void 삭제하면_편집본과_공개본이_함께_지워진다() throws Exception {
		String id = create();
		save(id, named("지울 것"));
		publish(id);

		send(delete("/admin/projects/" + id), null).andExpect(status().isNoContent());

		assertThat(adminIds()).doesNotContain(id);
		assertThat(publicIds()).doesNotContain(id);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM project_content WHERE project_id = ?", Integer.class,
				Long.valueOf(id))).isZero();
	}

	@Test
	void 없는_프로젝트는_404다() throws Exception {
		for (MockHttpServletRequestBuilder request : List.of(
				put("/admin/projects/0"), delete("/admin/projects/0"),
				post("/admin/projects/0/publish"), delete("/admin/projects/0/publish"))) {
			send(request, named("이름")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		}
	}

	@Test
	void 순서를_바꾸면_게시하지_않아도_공개_화면에_반영된다() throws Exception {
		String a = create();
		String b = create();
		for (String id : List.of(a, b)) {
			save(id, named("프로젝트"));
			publish(id);
		}
		List<String> ids = new ArrayList<>(adminIds());
		assertThat(ids).startsWith(b, a);
		Collections.swap(ids, 0, 1);

		order(ids).andExpect(status().isNoContent());

		assertThat(adminIds()).isEqualTo(ids);
		assertThat(publicIds()).containsSubsequence(a, b);
	}

	@Test
	void 순서_목록이_현재_프로젝트와_다르면_409이고_바뀌지_않는다() throws Exception {
		String a = create();
		create();
		List<String> before = adminIds();

		List<String> missing = before.subList(1, before.size());
		List<String> unknown = new ArrayList<>(before);
		unknown.set(0, "0");
		List<String> repeated = new ArrayList<>(before);
		repeated.set(0, a);
		List<String> extra = new ArrayList<>(before);
		extra.add(a);
		for (List<String> ids : List.of(missing, unknown, repeated, extra)) {
			order(ids).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ORDER_MISMATCH"));
		}

		assertThat(adminIds()).isEqualTo(before);
	}

	@Test
	void 이름이_비어_있으면_저장은_되고_게시는_안_된다() throws Exception {
		String id = create();
		save(id, named("  ")).andExpect(status().isOk());

		publish(id).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("NOT_PUBLISHABLE"))
			.andExpect(jsonPath("$.errors[0].field").value("name"));
		assertThat(publicIds()).doesNotContain(id);
	}

	@ParameterizedTest
	@ValueSource(strings = { "javascript:alert(1)", "github.com/a", "//evil.example", "https://" })
	void 잘못된_링크는_저장은_되고_게시는_안_된다(String url) throws Exception {
		String id = create();
		save(id, project("이름", "[[\"저장소\", \"a\"], [\"저장소\", \"b\", \"" + url + "\"]]", "[]")).andExpect(status().isOk());

		publish(id).andExpect(status().isConflict()).andExpect(jsonPath("$.errors[0].field").value("rows[1].url"));
	}

	@ParameterizedTest
	@CsvSource({ "projects/a.png,200", "/projects/a.png,200", "https://img.example/a.png,200", "http://img.example/a.png,409",
			"javascript:alert(1),409", "//evil.example/a.png,409", "data:image/png;base64,409" })
	void 카드_이미지는_https_주소나_사이트_안의_경로만_게시된다(String imageUrl, int expected) throws Exception {
		String id = create();
		save(id, project("이름", "[]", "[{\"imageUrl\": \"" + imageUrl + "\"}]")).andExpect(status().isOk());

		publish(id).andExpect(status().is(expected));
	}

	@Test
	void 입력_규칙에_맞지_않으면_저장하지_않는다() throws Exception {
		String id = create();
		save(id, named("원래 이름"));
		String row = "[\"항목\", \"내용\"]";

		rejected(id, named("가".repeat(101)), "name");
		rejected(id, "{\"name\": \"이름\", \"status\": \"\", \"desc\": \"\", \"cards\": []}", "rows");
		rejected(id, project("이름", "[" + String.join(",", Collections.nCopies(21, row)) + "]", "[]"), "rows");
		rejected(id, project("이름", "[[\"항목만\"]]", "[]"), "rows[0].value");
		rejected(id, project("이름", "[null]", "[]"), "rows[0]");
		rejected(id, project("이름", "[[\"" + "가".repeat(51) + "\", \"내용\"]]", "[]"), "rows[0].label");
		rejected(id, project("이름", "[]", "[{}, {}, {}, {}]"), "cards");
		rejected(id, project("이름", "[]", "[{\"color\": \"red\"}]"), "cards[0].color");

		assertThat(draft(id)).containsEntry("name", "원래 이름");
	}

	private String create() throws Exception {
		return JsonPath.read(text(send(post("/admin/projects"), null).andExpect(status().isCreated())), "$.draft.id");
	}

	private ResultActions save(String id, String json) throws Exception {
		return send(put("/admin/projects/" + id), json);
	}

	private ResultActions publish(String id) throws Exception {
		return send(post("/admin/projects/" + id + "/publish"), null);
	}

	private ResultActions order(List<String> ids) throws Exception {
		return send(put("/admin/projects/order"),
				ids.stream().map(id -> "\"" + id + "\"").collect(Collectors.joining(",", "{\"ids\": [", "]}")));
	}

	private void rejected(String id, String json, String field) throws Exception {
		save(id, json).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value(startsWith(field)));
	}

	private String named(String name) {
		return project(name, "[]", "[]");
	}

	private String project(String name, String rows, String cards) {
		return "{\"name\": \"" + name + "\", \"status\": \"\", \"desc\": \"\", \"rows\": " + rows + ", \"cards\": " + cards + "}";
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
		request.with(user("admin")).with(csrf());
		return mvc.perform(json == null ? request : request.contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private String text(ResultActions result) throws Exception {
		return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	private String adminBody() throws Exception {
		return text(mvc.perform(get("/admin/projects").with(user("admin"))).andExpect(status().isOk()));
	}

	private String publicBody() throws Exception {
		return text(mvc.perform(get("/projects")).andExpect(status().isOk()));
	}

	private List<String> adminIds() throws Exception {
		return JsonPath.read(adminBody(), "$[*].draft.id");
	}

	private List<String> publicIds() throws Exception {
		return JsonPath.read(publicBody(), "$[*].id");
	}

	private String publicName(String id) throws Exception {
		List<String> names = JsonPath.read(publicBody(), "$[?(@.id == '" + id + "')].name");
		assertThat(names).hasSize(1);
		return names.get(0);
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

	private Map<String, Object> entryOf(Map<String, Object> draft, Object live) {
		Map<String, Object> entry = new HashMap<>();
		entry.put("draft", draft);
		entry.put("live", live);
		return entry;
	}

}
