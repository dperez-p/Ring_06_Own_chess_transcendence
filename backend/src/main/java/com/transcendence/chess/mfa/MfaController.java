package com.transcendence.chess.mfa;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

// All these endpoints require a logged-in user: they are not in the permitAll list.
@RestController
@RequestMapping("/api/mfa")
public class MfaController {

    private final MfaService service;

    public MfaController(MfaService service) {
        this.service = service;
    }

    @GetMapping("/status")
    public MfaStatusResponse status(@AuthenticationPrincipal Long userId) {
        return new MfaStatusResponse(service.isEnabled(userId));
    }

    @PostMapping("/setup")
    public MfaSetupResponse setup(@AuthenticationPrincipal Long userId) {
        return service.setup(userId);
    }

    @PostMapping("/enable")
    public RecoveryCodesResponse enable(@AuthenticationPrincipal Long userId,
                                        @Valid @RequestBody MfaCodeRequest request) {
        return new RecoveryCodesResponse(service.enable(userId, request.code()));
    }

    @PostMapping("/disable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disable(@AuthenticationPrincipal Long userId,
                        @Valid @RequestBody MfaDisableRequest request) {
        service.disable(userId, request.password(), request.code());
    }
}
