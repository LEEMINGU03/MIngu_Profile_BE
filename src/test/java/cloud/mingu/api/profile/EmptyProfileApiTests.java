package cloud.mingu.api.profile;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import cloud.mingu.api.profile.repository.ProfileContentRepository;

/**
 * 저장한 적도 게시한 적도 없을 때. 개발용 DB에는 내 프로필이 있을 수 있고 테스트에서 지우지 않으므로,
 * 아무것도 찾지 못하는 가짜 저장소를 쓴다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class EmptyProfileApiTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	ProfileContentRepository contents;

	@Test
	void 게시한_적이_없으면_공개_API는_404다() throws Exception {
		mvc.perform(get("/profile")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void 저장한_적이_없으면_빈_편집본을_보낸다() throws Exception {
		mvc.perform(get("/admin/profile").with(user("admin"))).andExpect(status().isOk())
			.andExpect(content().json("""
					{"draft": {"profile": {"nameKo": "", "nameEn": "", "role": "", "school": "", "intro": [], "interest": "",
					 "github": "", "blogImage": "", "email": ""}, "text": ""}, "live": null}
					""", JsonCompareMode.STRICT));
	}

	@Test
	void 저장한_적이_없으면_게시할_수_없다() throws Exception {
		mvc.perform(post("/admin/profile/publish").with(user("admin")).with(csrf()))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("NOT_PUBLISHABLE"))
			.andExpect(jsonPath("$.errors[0].field").value("profile.nameKo"));
	}

}
