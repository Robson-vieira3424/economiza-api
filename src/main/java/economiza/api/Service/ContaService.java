package economiza.api.Service;

import economiza.api.DTO.ContaDTO;
import economiza.api.DTO.CriarContaDTO;
import economiza.api.Model.Conta;
import economiza.api.Model.Membro;
import economiza.api.Model.MembroId;
import economiza.api.Model.PapelMembro;
import economiza.api.Model.Usuario;
import economiza.api.Repository.ContaRepository;
import economiza.api.Repository.MembroRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ContaService {

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private MembroRepository membroRepository;

    @Autowired
    private SessaoService sessaoService;

    /**
     * Contas do usuario. Nao exige X-Conta-Id — e justamente a chamada que
     * o cliente faz para descobrir qual conta mandar.
     */
    @Transactional(readOnly = true)
    public List<ContaDTO> minhasContas() {
        Usuario usuario = sessaoService.usuarioAtual();
        List<Conta> contas = contaRepository.doUsuario(usuario.getId());

        Map<UUID, PapelMembro> papeis = membroRepository.findByIdUsuarioId(usuario.getId())
                .stream()
                .collect(Collectors.toMap(m -> m.getId().getContaId(), Membro::getPapel,
                        (a, b) -> a));

        return contas.stream()
                .map(c -> new ContaDTO(c.getId(), c.getNome(),
                        papeis.getOrDefault(c.getId(), PapelMembro.MEMBRO)))
                .collect(Collectors.toList());
    }

    @Transactional
    public ContaDTO criar(CriarContaDTO dados) {
        Usuario usuario = sessaoService.usuarioAtual();

        Conta conta = new Conta();
        conta.setId(UUID.randomUUID());
        conta.setNome(dados.nome().trim());
        conta.setDonoId(usuario.getId());
        contaRepository.save(conta);

        Membro membro = new Membro();
        membro.setId(new MembroId(conta.getId(), usuario.getId()));
        membro.setPapel(PapelMembro.DONO);
        membroRepository.save(membro);

        return new ContaDTO(conta.getId(), conta.getNome(), PapelMembro.DONO);
    }
}
