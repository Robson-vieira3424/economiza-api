package economiza.api.Service;

import economiza.api.DTO.LancamentoDTO;
import economiza.api.DTO.SalvarLancamentoDTO;
import economiza.api.Exception.BusinessException;
import economiza.api.Exception.ResourceNotFoundException;
import economiza.api.Model.Categoria;
import economiza.api.Model.Lancamento;
import economiza.api.Repository.CategoriaRepository;
import economiza.api.Repository.LancamentoRepository;
import economiza.api.Tenant.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
public class LancamentoService {

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private SessaoService sessaoService;

    @Transactional(readOnly = true)
    public List<LancamentoDTO> doMes(YearMonth mes) {
        LocalDate de = mes.atDay(1);
        LocalDate ate = mes.atEndOfMonth();
        return lancamentoRepository
                .findByDataBetweenAndRemovidoEmIsNullOrderByDataDesc(de, ate)
                .stream().map(LancamentoDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public List<LancamentoDTO> noPeriodo(LocalDate de, LocalDate ate) {
        if (ate.isBefore(de)) {
            throw new BusinessException("A data final e anterior a inicial");
        }
        return lancamentoRepository
                .findByDataBetweenAndRemovidoEmIsNullOrderByDataDesc(de, ate)
                .stream().map(LancamentoDTO::de).toList();
    }

    @Transactional
    public LancamentoDTO criar(SalvarLancamentoDTO dados) {
        UUID contaId = TenantContext.obrigatorio();
        UUID id = dados.id() != null ? dados.id() : UUID.randomUUID();

        var existente = lancamentoRepository.findByIdAndRemovidoEmIsNull(id);
        if (existente.isPresent()) {
            return LancamentoDTO.de(existente.get());
        }

        Categoria categoria = exigirCategoria(dados.categoriaId());
        exigirEscopoCompativel(categoria, dados);

        Lancamento lancamento = new Lancamento();
        lancamento.setId(id);
        lancamento.setContaId(contaId);
        lancamento.setCriadoPor(sessaoService.usuarioAtual().getId());
        aplicar(lancamento, dados);

        return LancamentoDTO.de(lancamentoRepository.save(lancamento));
    }

    @Transactional
    public LancamentoDTO atualizar(UUID id, SalvarLancamentoDTO dados) {
        Lancamento lancamento = buscar(id);
        Categoria categoria = exigirCategoria(dados.categoriaId());
        exigirEscopoCompativel(categoria, dados);

        aplicar(lancamento, dados);

        // Nasceu de um recorrente e foi mexido na mao: marca, para que
        // recalcular a regra do recorrente nao desfaca este ajuste.
        if (lancamento.getRecorrenteId() != null) {
            lancamento.setEditado(true);
        }

        return LancamentoDTO.de(lancamentoRepository.save(lancamento));
    }

    /** Tombstone, nao delete: sem isto o cliente offline nunca descobre que o registro saiu. */
    @Transactional
    public void remover(UUID id) {
        Lancamento lancamento = buscar(id);
        lancamento.setRemovidoEm(OffsetDateTime.now());
        lancamentoRepository.save(lancamento);
    }

    private Lancamento buscar(UUID id) {
        return lancamentoRepository.findByIdAndRemovidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lancamento nao encontrado"));
    }

    private Categoria exigirCategoria(UUID categoriaId) {
        return categoriaRepository.findByIdAndRemovidoEmIsNull(categoriaId)
                .orElseThrow(() -> new BusinessException("Categoria nao encontrada"));
    }

    private void exigirEscopoCompativel(Categoria categoria, SalvarLancamentoDTO dados) {
        if (!categoria.getEscopo().vale(dados.tipo())) {
            throw new BusinessException(
                    "A categoria " + categoria.getNome() + " nao aceita " + dados.tipo().name().toLowerCase());
        }
    }

    private void aplicar(Lancamento lancamento, SalvarLancamentoDTO dados) {
        lancamento.setData(dados.data());
        lancamento.setValor(dados.valor());
        lancamento.setTipo(dados.tipo());
        lancamento.setCategoriaId(dados.categoriaId());
        lancamento.setDescricao(dados.descricao() == null ? null : dados.descricao().trim());
    }
}
