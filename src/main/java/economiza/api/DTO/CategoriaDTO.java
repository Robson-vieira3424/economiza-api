package economiza.api.DTO;

import economiza.api.Model.Categoria;
import economiza.api.Model.EscopoCategoria;

import java.util.UUID;

public record CategoriaDTO(
        UUID id,
        String nome,
        String cor,
        String icone,
        EscopoCategoria escopo,
        boolean arquivada,
        int ordem
) {
    public static CategoriaDTO de(Categoria c) {
        return new CategoriaDTO(c.getId(), c.getNome(), c.getCor(), c.getIcone(),
                c.getEscopo(), c.isArquivada(), c.getOrdem());
    }
}
