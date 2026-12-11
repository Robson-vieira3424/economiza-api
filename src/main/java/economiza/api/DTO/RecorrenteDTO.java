package economiza.api.DTO;

import economiza.api.Model.Recorrente;
import economiza.api.Model.TipoMovimento;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;

public record RecorrenteDTO(
        UUID id,
        String nome,
        BigDecimal valor,
        TipoMovimento tipo,
        UUID categoriaId,
        int diaVencimento,
        YearMonth inicio,
        YearMonth fim,
        Integer parcelasTotal,
        boolean ativo
) {
    public static RecorrenteDTO de(Recorrente r) {
        return new RecorrenteDTO(
                r.getId(), r.getNome(), r.getValor(), r.getTipo(), r.getCategoriaId(),
                r.getDiaVencimento(),
                YearMonth.from(r.getInicio()),
                r.getFim() == null ? null : YearMonth.from(r.getFim()),
                r.getParcelasTotal(), r.isAtivo());
    }
}
