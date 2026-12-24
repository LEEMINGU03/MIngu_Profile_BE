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
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
class LoginController {

	private final LoginService loginService;

	@GetMapping("/csrf")
	CsrfResponse csrf(CsrfToken token) {
		return new CsrfResponse(token.getHeaderName(), token.getToken());
	}

	@PostMapping("/login")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void login(@Valid @RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
		loginService.login(login.username(), login.password(), request, response);
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
		loginService.logout(authentication, request, response);
	}

	@GetMapping("/me")
	MeResponse me(Authentication authentication) {
		return new MeResponse(authentication.getName());
	}

}
