package economiza.api.Controller;

import economiza.api.DTO.CategoriaDTO;
import economiza.api.DTO.SalvarCategoriaDTO;
import economiza.api.Service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/categorias")
public class CategoriaController {

    @Autowired
    private CategoriaService categoriaService;

    @GetMapping
    public ResponseEntity<List<CategoriaDTO>> listar(
            @RequestParam(defaultValue = "false") boolean incluirArquivadas) {
        return ResponseEntity.ok(categoriaService.listar(incluirArquivadas));
    }

    @PostMapping
    public ResponseEntity<CategoriaDTO> criar(@Valid @RequestBody SalvarCategoriaDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoriaService.criar(dados));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoriaDTO> atualizar(@PathVariable UUID id,
                                                  @Valid @RequestBody SalvarCategoriaDTO dados) {
        return ResponseEntity.ok(categoriaService.atualizar(id, dados));
    }

    @PatchMapping("/{id}/arquivar")
    public ResponseEntity<CategoriaDTO> arquivar(@PathVariable UUID id) {
        return ResponseEntity.ok(categoriaService.arquivar(id));
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<CategoriaDTO> reativar(@PathVariable UUID id) {
        return ResponseEntity.ok(categoriaService.reativar(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        categoriaService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
