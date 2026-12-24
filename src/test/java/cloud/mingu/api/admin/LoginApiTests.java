package cloud.mingu.api.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/** 시도 횟수가 서로 섞이지 않도록 테스트마다 다른 IP를 쓴다. */
@SpringBootTest
@AutoConfigureMockMvc
class LoginApiTests {

	@Autowired
	MockMvc mvc;

	private final MockHttpSession session = new MockHttpSession();

	@Test
	void 로그인하면_세션_ID와_CSRF_토큰이_바뀐다() throws Exception {
		String oldToken = csrfToken();
		String oldId = session.getId();

		login("198.51.100.1", "test-admin", "test-password").andExpect(status().isNoContent());

		assertThat(session.getId()).isNotEqualTo(oldId);
		mvc.perform(get("/admin/me").session(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.username").value("test-admin"));
		mvc.perform(post("/admin/logout").session(session).header("X-CSRF-TOKEN", oldToken))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_INVALID"));
	}

	@Test
	void 로그아웃하면_이전_세션을_쓸_수_없다() throws Exception {
		login("198.51.100.2", "test-admin", "test-password").andExpect(status().isNoContent());

		mvc.perform(post("/admin/logout").session(session).header("X-CSRF-TOKEN", csrfToken()))
			.andExpect(status().isNoContent());

		assertThat(session.isInvalid()).isTrue();
		mvc.perform(get("/admin/me").session(session))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void 아이디와_비밀번호_중_무엇이_틀려도_응답이_같다() throws Exception {
		String wrongPassword = login("198.51.100.3", "test-admin", "wrong").andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("LOGIN_FAILED"))
			.andReturn().getResponse().getContentAsString();
		String wrongUsername = login("198.51.100.3", "nobody", "test-password").andExpect(status().isUnauthorized())
			.andReturn().getResponse().getContentAsString();

		assertThat(wrongUsername).isEqualTo(wrongPassword);
		mvc.perform(get("/admin/me").session(session)).andExpect(status().isUnauthorized());
	}

	@Test
	void 여섯_번째_시도는_비밀번호가_맞아도_429다() throws Exception {
		for (int i = 0; i < 5; i++) {
			login("198.51.100.4", "test-admin", "wrong").andExpect(status().isUnauthorized());
		}

		login("198.51.100.4", "test-admin", "test-password")
			.andExpect(status().isTooManyRequests())
			.andExpect(header().exists("Retry-After"))
			.andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
	}

	@Test
	void 로그인에_성공하면_실패_횟수가_초기화된다() throws Exception {
		for (int round = 0; round < 2; round++) {
			for (int i = 0; i < 4; i++) {
				login("198.51.100.5", "test-admin", "wrong").andExpect(status().isUnauthorized());
			}
			login("198.51.100.5", "test-admin", "test-password").andExpect(status().isNoContent());
		}
	}

	@Test
	void 아주_긴_비밀번호도_로그인_실패로_처리한다() throws Exception {
		login("198.51.100.6", "test-admin", "가".repeat(1000))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("LOGIN_FAILED"));
	}

	@Test
	void 로그인_요청도_CSRF_토큰이_없으면_403이다() throws Exception {
		mvc.perform(post("/admin/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("CSRF_INVALID"));
	}

	@Test
	void 로그인하지_않았으면_로그아웃은_401이다() throws Exception {
		mvc.perform(post("/admin/logout").session(session).header("X-CSRF-TOKEN", csrfToken()))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	private String csrfToken() throws Exception {
		String body = mvc.perform(get("/admin/csrf").session(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.token");
	}

	private ResultActions login(String ip, String username, String password) throws Exception {
		return mvc.perform(post("/admin/login").session(session).header("X-CSRF-TOKEN", csrfToken())
			.with(request -> {
				request.setRemoteAddr(ip);
				request.setRequestedSessionId(session.getId()); // 브라우저가 세션 쿠키를 보낸 것과 같다
				return request;
			})
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
	}

}
