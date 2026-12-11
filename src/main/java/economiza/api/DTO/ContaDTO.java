package economiza.api.DTO;

import economiza.api.Model.PapelMembro;

import java.util.UUID;

public record ContaDTO(UUID id, String nome, PapelMembro papel) {
}
