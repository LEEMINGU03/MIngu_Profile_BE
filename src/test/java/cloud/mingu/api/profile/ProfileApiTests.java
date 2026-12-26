package cloud.mingu.api.profile;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** 저장과 게시. 개발용 DB에 프로필이 있으면 그 위에 저장하며, 끝나면 모두 취소된다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfileApiTests {

	private static final String FULL = """
			{"profile": {"nameKo": "이민구", "nameEn": "Lee Mingu", "role": "Backend Developer", "school": "신한대학교",
			 "intro": ["첫 줄", "", "셋째 줄", ""], "interest": "인프라", "github": "LEEMINGU03", "blogImage": "avatar.png",
			 "email": "a@example.com"}, "text": "## EDUCATION\\n- 재학 | 신한대학교"}
			""";

	@Autowired
	MockMvc mvc;

	@Test
	void 저장하고_게시하면_같은_모양으로_공개된다() throws Exception {
		save(FULL).andExpect(status().isOk());
		publish().andExpect(status().isOk())
			.andExpect(content().json("{\"draft\": " + FULL + ", \"live\": " + FULL + "}", JsonCompareMode.STRICT));

		mvc.perform(get("/profile")).andExpect(status().isOk()).andExpect(content().json(FULL, JsonCompareMode.STRICT));
	}

	@Test
	void 게시한_뒤_고친_내용은_다시_게시할_때까지_보이지_않는다() throws Exception {
		save(named("처음"));
		publish();

		save(named("고침")).andExpect(jsonPath("$.draft.profile.nameKo").value("고침"))
			.andExpect(jsonPath("$.live.profile.nameKo").value("처음"));
		publicName("처음");

		publish().andExpect(jsonPath("$.live.profile.nameKo").value("고침"));
		publicName("고침");
	}

	@Test
	void 이름이_비어_있으면_저장은_되고_게시는_안_된다() throws Exception {
		save(named(" ")).andExpect(status().isOk());

		publish().andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("NOT_PUBLISHABLE"))
			.andExpect(jsonPath("$.errors[0].field").value("profile.nameKo"));
	}

	@ParameterizedTest
	@CsvSource({ "avatar.png,200", "https://img.example/a.png,200", "javascript:alert(1),409", "//evil.example/a.png,409" })
	void 사진은_https_주소나_사이트_안의_경로만_게시된다(String url, int expected) throws Exception {
		save(FULL.replace("avatar.png", url)).andExpect(status().isOk());

		publish().andExpect(status().is(expected));
	}

	@Test
	void 입력_규칙에_맞지_않으면_저장하지_않는다() throws Exception {
		save(named("원래 이름"));

		rejected(named("가".repeat(51)), "profile.nameKo");
		rejected(FULL.replace("LEEMINGU03", "a".repeat(40)), "profile.github");
		// 줄바꿈까지 더해 1,001자
		rejected(FULL.replace("\"첫 줄\", \"\", \"셋째 줄\", \"\"", "\"" + "가".repeat(500) + "\", \"" + "가".repeat(500) + "\""),
				"profile.intro");
		rejected(FULL.replace("\"첫 줄\"", "null"), "profile.intro");
		rejected(FULL.replace("\"interest\": \"인프라\",", ""), "profile.interest");
		rejected("{\"text\": \"\"}", "profile");

		mvc.perform(get("/admin/profile").with(user("admin")))
			.andExpect(jsonPath("$.draft.profile.nameKo").value("원래 이름"));
	}

	private String named(String name) {
		return FULL.replace("이민구", name);
	}

	private ResultActions save(String json) throws Exception {
		return mvc.perform(put("/admin/profile").with(user("admin")).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions publish() throws Exception {
		return mvc.perform(post("/admin/profile/publish").with(user("admin")).with(csrf()));
	}

	private void publicName(String name) throws Exception {
		mvc.perform(get("/profile")).andExpect(jsonPath("$.profile.nameKo").value(name));
	}

	private void rejected(String json, String field) throws Exception {
		save(json).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value(startsWith(field)));
	}

}
