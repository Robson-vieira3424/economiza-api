package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Aporte e saque na mesma tabela, com sinal no valor: positivo entra,
 * negativo sai. Separados, todo relatorio viraria union.
 *
 * O saldo da caixinha NAO e coluna — e a soma destes movimentos. Coluna
 * de saldo e a primeira coisa a dessincronizar.
 */
@Entity
@Table(name = "movimento_caixinha")
@Getter
@Setter
@NoArgsConstructor
public class MovimentoCaixinha extends RegistroDeConta {

    @Column(name = "caixinha_id", nullable = false)
    private UUID caixinhaId;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    private String motivo;

    @Column(name = "criado_por", nullable = false)
    private UUID criadoPor;
}
