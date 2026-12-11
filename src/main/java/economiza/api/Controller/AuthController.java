package economiza.api.Controller;

import economiza.api.DTO.LoginRequestDTO;
import economiza.api.DTO.RegisterRequestDTO;
import economiza.api.DTO.SessaoDTO;
import economiza.api.Service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<SessaoDTO> registrar(@Valid @RequestBody RegisterRequestDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(dados));
    }

    @PostMapping("/login")
    public ResponseEntity<SessaoDTO> login(@Valid @RequestBody LoginRequestDTO dados) {
        return ResponseEntity.ok(authService.login(dados));
    }
}
