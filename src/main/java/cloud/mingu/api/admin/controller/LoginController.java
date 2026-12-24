package cloud.mingu.api.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cloud.mingu.api.admin.dto.CsrfResponse;
import cloud.mingu.api.admin.dto.LoginRequest;
import cloud.mingu.api.admin.dto.MeResponse;
import cloud.mingu.api.admin.service.LoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "관리자 로그인")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
class LoginController {

	private final LoginService loginService;

	@Operation(summary = "CSRF 토큰 발급", description = "로그인하면 토큰이 바뀌므로 다시 받아야 한다.")
	@GetMapping("/csrf")
	CsrfResponse csrf(@Parameter(hidden = true) CsrfToken token) {
		return new CsrfResponse(token.getHeaderName(), token.getToken());
	}

	@Operation(summary = "로그인")
	@PostMapping("/login")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void login(@Valid @RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
		loginService.login(login.username(), login.password(), request, response);
	}

	@Operation(summary = "로그아웃")
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
		loginService.logout(authentication, request, response);
	}

	@Operation(summary = "로그인 확인")
	@GetMapping("/me")
	MeResponse me(Authentication authentication) {
		return new MeResponse(authentication.getName());
	}

}
