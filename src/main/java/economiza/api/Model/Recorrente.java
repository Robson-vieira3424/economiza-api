package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Gasto que se repete. Dois casos no mesmo lugar:
 * - sem fim (conta de luz, internet): fim e parcelasTotal nulos;
 * - parcelado (compra em 10x): fim preenchido, parcelasTotal preenchido.
 */
@Entity
@Table(name = "recorrente")
@Getter
@Setter
@NoArgsConstructor
public class Recorrente extends RegistroDeConta {

    @Column(name = "categoria_id", nullable = false)
    private UUID categoriaId;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimento tipo;

    @Column(name = "dia_vencimento", nullable = false)
    private int diaVencimento;

    @Column(nullable = false)
    private LocalDate inicio;

    private LocalDate fim;

    @Column(name = "parcelas_total")
    private Integer parcelasTotal;

    @Column(nullable = false)
    private boolean ativo = true;
}
