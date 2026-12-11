package economiza.api.Service;

import economiza.api.DTO.CaixinhaDTO;
import economiza.api.DTO.MexerNaCaixinhaDTO;
import economiza.api.DTO.MovimentoCaixinhaDTO;
import economiza.api.DTO.SalvarCaixinhaDTO;
import economiza.api.Exception.BusinessException;
import economiza.api.Exception.ResourceNotFoundException;
import economiza.api.Model.Caixinha;
import economiza.api.Model.MovimentoCaixinha;
import economiza.api.Repository.CaixinhaRepository;
import economiza.api.Repository.MovimentoCaixinhaRepository;
import economiza.api.Tenant.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CaixinhaService {

    @Autowired
    private CaixinhaRepository caixinhaRepository;

    @Autowired
    private MovimentoCaixinhaRepository movimentoRepository;

    @Autowired
    private SessaoService sessaoService;

    @Transactional(readOnly = true)
    public List<CaixinhaDTO> listar() {
        Map<UUID, BigDecimal> saldos = saldosPorCaixinha();
        return caixinhaRepository.findByRemovidoEmIsNullOrderByOrdemAsc().stream()
                .map(c -> CaixinhaDTO.de(c, saldos.get(c.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CaixinhaDTO buscar(UUID id) {
        Caixinha caixinha = exigir(id);
        return CaixinhaDTO.de(caixinha, movimentoRepository.saldoDe(id));
    }

    @Transactional(readOnly = true)
    public List<MovimentoCaixinhaDTO> extrato(UUID id) {
        exigir(id);
        return movimentoRepository.findByCaixinhaIdAndRemovidoEmIsNullOrderByDataDesc(id)
                .stream().map(MovimentoCaixinhaDTO::de).toList();
    }

    @Transactional
    public CaixinhaDTO salvar(SalvarCaixinhaDTO dados) {
        UUID contaId = TenantContext.obrigatorio();
        UUID id = dados.id() != null ? dados.id() : UUID.randomUUID();

        Caixinha caixinha = caixinhaRepository.findByIdAndRemovidoEmIsNull(id)
                .orElseGet(() -> {
                    Caixinha nova = new Caixinha();
                    nova.setId(id);
                    nova.setContaId(contaId);
                    nova.setOrdem(caixinhaRepository.findByRemovidoEmIsNullOrderByOrdemAsc().size());
                    return nova;
                });

        BigDecimal pct = dados.pctRateio() == null ? BigDecimal.ZERO : dados.pctRateio();
        exigirRateioSomandoAteUm(id, pct);

        caixinha.setNome(dados.nome().trim());
        caixinha.setAlvo(dados.alvo());
        caixinha.setPctRateio(pct);
        caixinha.setCor(dados.cor().trim());
        if (dados.ordem() != null) {
            caixinha.setOrdem(dados.ordem());
        }

        Caixinha salva = caixinhaRepository.save(caixinha);
        return CaixinhaDTO.de(salva, movimentoRepository.saldoDe(salva.getId()));
    }

    /**
     * A soma dos rateios nao pode passar de 100%.
     *
     * Sem esta checagem, tres caixinhas em 50% cada prometeriam 150% da
     * sobra, e a tela de fechamento sugeriria distribuir dinheiro que nao
     * existe.
     */
    private void exigirRateioSomandoAteUm(UUID idEmEdicao, BigDecimal novoPct) {
        BigDecimal outras = caixinhaRepository.findByRemovidoEmIsNullOrderByOrdemAsc().stream()
                .filter(c -> !c.getId().equals(idEmEdicao))
                .map(Caixinha::getPctRateio)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (outras.add(novoPct).compareTo(BigDecimal.ONE) > 0) {
            BigDecimal disponivel = BigDecimal.ONE.subtract(outras).max(BigDecimal.ZERO);
            throw new BusinessException("As outras caixinhas ja usam "
                    + outras.movePointRight(2).intValue() + "% da sobra. Sobram "
                    + disponivel.movePointRight(2).intValue() + "% para esta.");
        }
    }

    @Transactional
    public MovimentoCaixinhaDTO aportar(UUID caixinhaId, MexerNaCaixinhaDTO dados) {
        return mover(caixinhaId, dados, dados.valor());
    }

    @Transactional
    public MovimentoCaixinhaDTO sacar(UUID caixinhaId, MexerNaCaixinhaDTO dados) {
        BigDecimal saldo = movimentoRepository.saldoDe(caixinhaId);
        if (saldo == null) {
            saldo = BigDecimal.ZERO;
        }
        if (dados.valor().compareTo(saldo) > 0) {
            throw new BusinessException("A caixinha tem " + saldo
                    + " e o saque pedido e de " + dados.valor());
        }
        return mover(caixinhaId, dados, dados.valor().negate());
    }

    private MovimentoCaixinhaDTO mover(UUID caixinhaId, MexerNaCaixinhaDTO dados, BigDecimal valor) {
        UUID contaId = TenantContext.obrigatorio();
        exigir(caixinhaId);

        UUID id = dados.id() != null ? dados.id() : UUID.randomUUID();
        var existente = movimentoRepository.findByIdAndRemovidoEmIsNull(id);
        if (existente.isPresent()) {
            return MovimentoCaixinhaDTO.de(existente.get());
        }

        MovimentoCaixinha movimento = new MovimentoCaixinha();
        movimento.setId(id);
        movimento.setContaId(contaId);
        movimento.setCaixinhaId(caixinhaId);
        movimento.setValor(valor);
        movimento.setData(dados.data() == null ? LocalDate.now() : dados.data());
        movimento.setMotivo(dados.motivo() == null ? null : dados.motivo().trim());
        movimento.setCriadoPor(sessaoService.usuarioAtual().getId());

        return MovimentoCaixinhaDTO.de(movimentoRepository.save(movimento));
    }

    /**
     * Caixinha com saldo nao e removida. O dinheiro teria de ir para algum
     * lugar, e escolher esse lugar por conta propria seria pior do que
     * pedir que o usuario saque primeiro.
     */
    @Transactional
    public void remover(UUID id) {
        Caixinha caixinha = exigir(id);
        BigDecimal saldo = movimentoRepository.saldoDe(id);
        if (saldo != null && saldo.compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessException(
                    "Esta caixinha tem " + saldo + ". Saque antes de excluir.");
        }
        caixinha.setRemovidoEm(OffsetDateTime.now());
        caixinhaRepository.save(caixinha);
    }

    Map<UUID, BigDecimal> saldosPorCaixinha() {
        return new HashMap<>(movimentoRepository.saldos().stream()
                .collect(Collectors.toMap(
                        MovimentoCaixinhaRepository.SaldoPorCaixinha::getCaixinhaId,
                        MovimentoCaixinhaRepository.SaldoPorCaixinha::getSaldo,
                        (a, b) -> a)));
    }

    private Caixinha exigir(UUID id) {
        return caixinhaRepository.findByIdAndRemovidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Caixinha nao encontrada"));
    }
}
