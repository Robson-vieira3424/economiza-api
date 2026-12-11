package economiza.api.Service;

import economiza.api.DTO.RecorrenteDTO;
import economiza.api.DTO.SalvarRecorrenteDTO;
import economiza.api.Exception.BusinessException;
import economiza.api.Exception.ResourceNotFoundException;
import economiza.api.Model.Categoria;
import economiza.api.Model.Lancamento;
import economiza.api.Model.Recorrente;
import economiza.api.Repository.CategoriaRepository;
import economiza.api.Repository.LancamentoRepository;
import economiza.api.Repository.RecorrenteRepository;
import economiza.api.Tenant.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RecorrenteService {

    @Autowired
    private RecorrenteRepository recorrenteRepository;

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private SessaoService sessaoService;

    @Transactional(readOnly = true)
    public List<RecorrenteDTO> listar() {
        return recorrenteRepository.findByRemovidoEmIsNullOrderByDiaVencimentoAsc()
                .stream().map(RecorrenteDTO::de).toList();
    }

    @Transactional
    public RecorrenteDTO salvar(SalvarRecorrenteDTO dados) {
        UUID contaId = TenantContext.obrigatorio();
        UUID id = dados.id() != null ? dados.id() : UUID.randomUUID();

        Recorrente recorrente = recorrenteRepository.findByIdAndRemovidoEmIsNull(id)
                .orElseGet(() -> {
                    Recorrente novo = new Recorrente();
                    novo.setId(id);
                    novo.setContaId(contaId);
                    return novo;
                });

        Categoria categoria = categoriaRepository.findByIdAndRemovidoEmIsNull(dados.categoriaId())
                .orElseThrow(() -> new BusinessException("Categoria nao encontrada"));
        if (!categoria.getEscopo().vale(dados.tipo())) {
            throw new BusinessException("A categoria " + categoria.getNome()
                    + " nao aceita " + dados.tipo().name().toLowerCase());
        }

        YearMonth fim = resolverFim(dados);

        recorrente.setNome(dados.nome().trim());
        recorrente.setValor(dados.valor());
        recorrente.setTipo(dados.tipo());
        recorrente.setCategoriaId(dados.categoriaId());
        recorrente.setDiaVencimento(dados.diaVencimento());
        recorrente.setInicio(dados.inicio().atDay(1));
        recorrente.setFim(fim == null ? null : fim.atEndOfMonth());
        recorrente.setParcelasTotal(dados.parcelasTotal());
        recorrente.setAtivo(dados.ativo() == null || dados.ativo());

        return RecorrenteDTO.de(recorrenteRepository.save(recorrente));
    }

    /**
     * Parcelado manda parcelasTotal; sem fim manda nada. Quando vem os
     * dois, tem de bater — senao a parcela 10 de 10 cairia num mes em que
     * a regra ja venceu, ou sobrariam meses sem parcela.
     */
    private YearMonth resolverFim(SalvarRecorrenteDTO dados) {
        if (dados.parcelasTotal() == null) {
            return dados.fim();
        }
        YearMonth calculado = dados.inicio().plusMonths(dados.parcelasTotal() - 1L);
        if (dados.fim() != null && !dados.fim().equals(calculado)) {
            throw new BusinessException("Com " + dados.parcelasTotal()
                    + " parcelas a partir de " + dados.inicio()
                    + ", o fim seria " + calculado + " e nao " + dados.fim());
        }
        return calculado;
    }

    @Transactional
    public void remover(UUID id) {
        Recorrente recorrente = recorrenteRepository.findByIdAndRemovidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recorrente nao encontrado"));
        recorrente.setRemovidoEm(OffsetDateTime.now());
        recorrenteRepository.save(recorrente);
        // Os lancamentos ja gerados ficam. Apagar a regra nao apaga o que
        // de fato foi pago nos meses anteriores.
    }

    /**
     * Materializa os lancamentos do mes a partir das regras vigentes.
     *
     * Idempotente de duas formas:
     *
     * 1. O id de cada ocorrencia e DERIVADO de recorrenteId + mes, e nao
     *    sorteado. Rodar de novo gera o mesmo id, entao nao duplica — e,
     *    como o app tambem pode gerar offline, os dois lados chegam ao
     *    mesmo id em vez de criarem dois lancamentos para a mesma conta
     *    de luz.
     * 2. A checagem usa existsById, que ve tambem os removidos. Se o
     *    usuario apagou a ocorrencia deste mes, rodar de novo nao a
     *    ressuscita.
     *
     * Ocorrencia marcada como editada nunca e tocada — e a regra do
     * calendario: mexer na serie nao desfaz o ajuste de um dia so.
     */
    @Transactional
    public List<RecorrenteDTO> gerarDoMes(YearMonth mes) {
        UUID contaId = TenantContext.obrigatorio();
        UUID usuarioId = sessaoService.usuarioAtual().getId();

        LocalDate primeiro = mes.atDay(1);
        LocalDate ultimo = mes.atEndOfMonth();

        List<Recorrente> vigentes = new ArrayList<>(
                recorrenteRepository
                        .findByAtivoTrueAndRemovidoEmIsNullAndInicioLessThanEqualAndFimIsNull(ultimo));
        vigentes.addAll(recorrenteRepository
                .findByAtivoTrueAndRemovidoEmIsNullAndInicioLessThanEqualAndFimGreaterThanEqual(
                        ultimo, primeiro));

        List<RecorrenteDTO> gerados = new ArrayList<>();

        for (Recorrente r : vigentes) {
            UUID idOcorrencia = idDaOcorrencia(r.getId(), mes);
            if (lancamentoRepository.existsById(idOcorrencia)) {
                continue;
            }

            Lancamento l = new Lancamento();
            l.setId(idOcorrencia);
            l.setContaId(contaId);
            l.setCriadoPor(usuarioId);
            l.setRecorrenteId(r.getId());
            l.setCategoriaId(r.getCategoriaId());
            l.setTipo(r.getTipo());
            l.setValor(r.getValor());
            l.setDescricao(r.getNome());
            l.setData(vencimentoEm(mes, r.getDiaVencimento()));
            lancamentoRepository.save(l);

            gerados.add(RecorrenteDTO.de(r));
        }

        return gerados;
    }

    /**
     * Dia 31 em fevereiro nao existe. Sem este clamp, todo recorrente com
     * vencimento depois do dia 28 estouraria em algum mes do ano.
     */
    static LocalDate vencimentoEm(YearMonth mes, int diaVencimento) {
        return mes.atDay(Math.min(diaVencimento, mes.lengthOfMonth()));
    }

    /** Mesma entrada, mesmo id — e o que torna a geracao idempotente. */
    static UUID idDaOcorrencia(UUID recorrenteId, YearMonth mes) {
        return UUID.nameUUIDFromBytes(
                (recorrenteId + ":" + mes).getBytes(StandardCharsets.UTF_8));
    }
}
