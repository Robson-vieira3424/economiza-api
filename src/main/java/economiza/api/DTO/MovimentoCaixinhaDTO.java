package economiza.api.DTO;

import economiza.api.Model.MovimentoCaixinha;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MovimentoCaixinhaDTO(
        UUID id,
        UUID caixinhaId,
        LocalDate data,
        BigDecimal valor,
        String motivo
) {
    public static MovimentoCaixinhaDTO de(MovimentoCaixinha m) {
        return new MovimentoCaixinhaDTO(m.getId(), m.getCaixinhaId(), m.getData(),
                m.getValor(), m.getMotivo());
    }
}
