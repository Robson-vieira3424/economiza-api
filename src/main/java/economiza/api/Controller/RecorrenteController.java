package economiza.api.Controller;

import economiza.api.DTO.RecorrenteDTO;
import economiza.api.DTO.SalvarRecorrenteDTO;
import economiza.api.Service.RecorrenteService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/recorrentes")
public class RecorrenteController {

    @Autowired
    private RecorrenteService recorrenteService;

    @GetMapping
    public ResponseEntity<List<RecorrenteDTO>> listar() {
        return ResponseEntity.ok(recorrenteService.listar());
    }

    @PostMapping
    public ResponseEntity<RecorrenteDTO> criar(@Valid @RequestBody SalvarRecorrenteDTO dados) {
        return ResponseEntity.ok(recorrenteService.salvar(dados));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RecorrenteDTO> atualizar(@PathVariable UUID id,
                                                   @Valid @RequestBody SalvarRecorrenteDTO dados) {
        SalvarRecorrenteDTO comId = new SalvarRecorrenteDTO(
                id, dados.nome(), dados.valor(), dados.tipo(), dados.categoriaId(),
                dados.diaVencimento(), dados.inicio(), dados.fim(),
                dados.parcelasTotal(), dados.ativo());
        return ResponseEntity.ok(recorrenteService.salvar(comId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        recorrenteService.remover(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Materializa os lancamentos do mes. Pode ser chamado quantas vezes
     * quiser: o id de cada ocorrencia e derivado de recorrente + mes, e
     * ocorrencia editada ou apagada nao e tocada.
     */
    @PostMapping("/gerar")
    public ResponseEntity<List<RecorrenteDTO>> gerar(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes) {
        return ResponseEntity.ok(
                recorrenteService.gerarDoMes(mes != null ? mes : YearMonth.now()));
    }
}
