package economiza.api.DTO;

import economiza.api.Model.Lancamento;
import economiza.api.Model.TipoMovimento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record LancamentoDTO(
        UUID id,
        LocalDate data,
        BigDecimal valor,
        TipoMovimento tipo,
        UUID categoriaId,
        String descricao,
        UUID recorrenteId,
        boolean editado
) {
    public static LancamentoDTO de(Lancamento l) {
        return new LancamentoDTO(l.getId(), l.getData(), l.getValor(), l.getTipo(),
                l.getCategoriaId(), l.getDescricao(), l.getRecorrenteId(), l.isEditado());
    }
}
