package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "caixinha")
@Getter
@Setter
@NoArgsConstructor
public class Caixinha extends RegistroDeConta {

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal alvo;

    /** Fatia da sobra mensal destinada a esta caixinha (0 a 1). */
    @Column(name = "pct_rateio", nullable = false, precision = 5, scale = 4)
    private BigDecimal pctRateio = BigDecimal.ZERO;

    @Column(nullable = false)
    private String cor;

    @Column(nullable = false)
    private int ordem = 0;
}
