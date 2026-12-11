package economiza.api.Controller;

import economiza.api.DTO.LancamentoDTO;
import economiza.api.DTO.SalvarLancamentoDTO;
import economiza.api.Service.LancamentoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/lancamentos")
public class LancamentoController {

    @Autowired
    private LancamentoService lancamentoService;

    /**
     * Por mes (?mes=2026-12) ou por periodo (?de=&ate=). O mes e o caso
     * comum do app, que abre sempre no mes corrente.
     */
    @GetMapping
    public ResponseEntity<List<LancamentoDTO>> listar(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {

        if (de != null && ate != null) {
            return ResponseEntity.ok(lancamentoService.noPeriodo(de, ate));
        }
        return ResponseEntity.ok(lancamentoService.doMes(mes != null ? mes : YearMonth.now()));
    }

    @PostMapping
    public ResponseEntity<LancamentoDTO> criar(@Valid @RequestBody SalvarLancamentoDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lancamentoService.criar(dados));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LancamentoDTO> atualizar(@PathVariable UUID id,
                                                   @Valid @RequestBody SalvarLancamentoDTO dados) {
        return ResponseEntity.ok(lancamentoService.atualizar(id, dados));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        lancamentoService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
