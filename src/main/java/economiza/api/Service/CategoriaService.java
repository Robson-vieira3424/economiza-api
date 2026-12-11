package economiza.api.Service;

import economiza.api.DTO.CategoriaDTO;
import economiza.api.DTO.SalvarCategoriaDTO;
import economiza.api.Exception.BusinessException;
import economiza.api.Exception.ResourceNotFoundException;
import economiza.api.Model.Categoria;
import economiza.api.Repository.CategoriaRepository;
import economiza.api.Repository.LancamentoRepository;
import economiza.api.Tenant.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Nenhum metodo aqui filtra por conta. A RLS filtra, inclusive no
 * findById: categoria de outra conta simplesmente nao existe para esta
 * requisicao, e o 404 sai natural.
 *
 * O contaId e escrito nas criacoes porque a coluna e NOT NULL — e a
 * policy "with check" confirma que o valor bate com o tenant da conexao.
 */
@Service
public class CategoriaService {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Transactional(readOnly = true)
    public List<CategoriaDTO> listar(boolean incluirArquivadas) {
        List<Categoria> categorias = incluirArquivadas
                ? categoriaRepository.findByRemovidoEmIsNullOrderByOrdemAsc()
                : categoriaRepository.findByArquivadaFalseAndRemovidoEmIsNullOrderByOrdemAsc();
        return categorias.stream().map(CategoriaDTO::de).toList();
    }

    @Transactional
    public CategoriaDTO criar(SalvarCategoriaDTO dados) {
        UUID contaId = TenantContext.obrigatorio();
        UUID id = dados.id() != null ? dados.id() : UUID.randomUUID();

        // Reenvio do mesmo POST (sync que repetiu) nao duplica: o id veio
        // do cliente, entao basta devolver o que ja existe.
        var existente = categoriaRepository.findByIdAndRemovidoEmIsNull(id);
        if (existente.isPresent()) {
            return CategoriaDTO.de(existente.get());
        }

        if (categoriaRepository.existsByNomeIgnoreCaseAndArquivadaFalseAndRemovidoEmIsNull(dados.nome().trim())) {
            throw new BusinessException("Ja existe uma categoria ativa com este nome");
        }

        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setContaId(contaId);
        aplicar(categoria, dados);
        categoria.setOrdem(dados.ordem() != null ? dados.ordem() : proximaOrdem());

        return CategoriaDTO.de(categoriaRepository.save(categoria));
    }

    @Transactional
    public CategoriaDTO atualizar(UUID id, SalvarCategoriaDTO dados) {
        Categoria categoria = buscar(id);

        boolean trocouNome = !categoria.getNome().equalsIgnoreCase(dados.nome().trim());
        if (trocouNome
                && categoriaRepository.existsByNomeIgnoreCaseAndArquivadaFalseAndRemovidoEmIsNull(dados.nome().trim())) {
            throw new BusinessException("Ja existe uma categoria ativa com este nome");
        }

        aplicar(categoria, dados);
        if (dados.ordem() != null) {
            categoria.setOrdem(dados.ordem());
        }
        return CategoriaDTO.de(categoriaRepository.save(categoria));
    }

    /**
     * Arquiva. Nao apaga.
     *
     * Categoria com lancamento apagada deixaria todo relatorio antigo sem
     * nome e sem cor. Arquivar tira da lista de escolha e preserva o
     * historico.
     */
    @Transactional
    public CategoriaDTO arquivar(UUID id) {
        Categoria categoria = buscar(id);
        categoria.setArquivada(true);
        return CategoriaDTO.de(categoriaRepository.save(categoria));
    }

    @Transactional
    public CategoriaDTO reativar(UUID id) {
        Categoria categoria = buscar(id);
        if (categoriaRepository.existsByNomeIgnoreCaseAndArquivadaFalseAndRemovidoEmIsNull(categoria.getNome())) {
            throw new BusinessException(
                    "Ja existe uma categoria ativa com o nome " + categoria.getNome());
        }
        categoria.setArquivada(false);
        return CategoriaDTO.de(categoriaRepository.save(categoria));
    }

    /**
     * Remocao de verdade so quando nunca foi usada. Com lancamento, so
     * arquivar — e a mensagem diz isso em vez de falhar sem explicar.
     */
    @Transactional
    public void remover(UUID id) {
        Categoria categoria = buscar(id);
        if (lancamentoRepository.existsByCategoriaIdAndRemovidoEmIsNull(id)) {
            throw new BusinessException(
                    "Esta categoria tem lancamentos. Arquive em vez de excluir.");
        }
        categoria.setRemovidoEm(OffsetDateTime.now());
        categoriaRepository.save(categoria);
    }

    private Categoria buscar(UUID id) {
        return categoriaRepository.findByIdAndRemovidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria nao encontrada"));
    }

    private void aplicar(Categoria categoria, SalvarCategoriaDTO dados) {
        categoria.setNome(dados.nome().trim());
        categoria.setCor(dados.cor().trim());
        categoria.setIcone(dados.icone().trim());
        categoria.setEscopo(dados.escopo());
    }

    private int proximaOrdem() {
        return categoriaRepository.findByRemovidoEmIsNullOrderByOrdemAsc().size();
    }
}
