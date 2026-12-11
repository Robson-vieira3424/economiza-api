package economiza.api.Controller;

import economiza.api.DTO.CaixinhaDTO;
import economiza.api.DTO.MexerNaCaixinhaDTO;
import economiza.api.DTO.MovimentoCaixinhaDTO;
import economiza.api.DTO.SalvarCaixinhaDTO;
import economiza.api.Service.CaixinhaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/caixinhas")
public class CaixinhaController {

    @Autowired
    private CaixinhaService caixinhaService;

    @GetMapping
    public ResponseEntity<List<CaixinhaDTO>> listar() {
        return ResponseEntity.ok(caixinhaService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CaixinhaDTO> buscar(@PathVariable UUID id) {
        return ResponseEntity.ok(caixinhaService.buscar(id));
    }

    @GetMapping("/{id}/extrato")
    public ResponseEntity<List<MovimentoCaixinhaDTO>> extrato(@PathVariable UUID id) {
        return ResponseEntity.ok(caixinhaService.extrato(id));
    }

    @PostMapping
    public ResponseEntity<CaixinhaDTO> criar(@Valid @RequestBody SalvarCaixinhaDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(caixinhaService.salvar(dados));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CaixinhaDTO> atualizar(@PathVariable UUID id,
                                                 @Valid @RequestBody SalvarCaixinhaDTO dados) {
        SalvarCaixinhaDTO comId = new SalvarCaixinhaDTO(
                id, dados.nome(), dados.alvo(), dados.pctRateio(), dados.cor(), dados.ordem());
        return ResponseEntity.ok(caixinhaService.salvar(comId));
    }

    /**
     * Aporte e saque sao endpoints separados, e o valor vai sempre
     * positivo. Um unico endpoint aceitando sinal deixaria o cliente
     * mandar negativo num "aporte" e passar por cima da checagem de
     * saldo que o saque faz.
     */
    @PostMapping("/{id}/aportar")
    public ResponseEntity<MovimentoCaixinhaDTO> aportar(@PathVariable UUID id,
                                                        @Valid @RequestBody MexerNaCaixinhaDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(caixinhaService.aportar(id, dados));
    }

    @PostMapping("/{id}/sacar")
    public ResponseEntity<MovimentoCaixinhaDTO> sacar(@PathVariable UUID id,
                                                      @Valid @RequestBody MexerNaCaixinhaDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(caixinhaService.sacar(id, dados));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        caixinhaService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
