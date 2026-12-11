package economiza.api.Controller;

import economiza.api.DTO.ContaDTO;
import economiza.api.DTO.CriarContaDTO;
import economiza.api.Service.ContaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Unico recurso que NAO exige X-Conta-Id: e por aqui que o cliente
 * descobre quais contas pode usar.
 */
@RestController
@RequestMapping("/contas")
public class ContaController {

    @Autowired
    private ContaService contaService;

    @GetMapping
    public ResponseEntity<List<ContaDTO>> minhasContas() {
        return ResponseEntity.ok(contaService.minhasContas());
    }

    @PostMapping
    public ResponseEntity<ContaDTO> criar(@Valid @RequestBody CriarContaDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contaService.criar(dados));
    }
}
