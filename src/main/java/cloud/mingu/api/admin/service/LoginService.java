package cloud.mingu.api.admin.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import cloud.mingu.api.error.ApiException;
import cloud.mingu.api.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LoginService {

	private final AuthenticationManager authenticationManager;

	private final SessionAuthenticationStrategy sessionStrategy;

	private final SecurityContextRepository contextRepository;

	private final LoginAttempts attempts;

	public void login(String username, String password, HttpServletRequest request, HttpServletResponse response) {
		String ip = request.getRemoteAddr();
		attempts.start(ip, Instant.now());
		Authentication authentication = authenticate(username, password);
		attempts.clear(ip);

		// Spring의 로그인 화면을 쓰지 않으므로 세션 ID 변경과 로그인 상태 저장을 직접 한다.
		sessionStrategy.onAuthentication(authentication, request, response);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		contextRepository.saveContext(context, request, response);
	}

	public void logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
		new SecurityContextLogoutHandler().logout(request, response, authentication);
	}

	private Authentication authenticate(String username, String password) {
		try {
			return authenticationManager
				.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(username, password));
		}
		catch (AuthenticationException ex) {
			// 아이디와 비밀번호 중 무엇이 틀렸는지 알려 주지 않는다.
			throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.LOGIN_FAILED);
		}
	}

}
