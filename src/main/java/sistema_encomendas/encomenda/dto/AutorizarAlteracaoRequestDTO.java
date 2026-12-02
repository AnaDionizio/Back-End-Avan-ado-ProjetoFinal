package sistema_encomendas.encomenda.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo do PATCH /encomendas/{id}/autorizar-alteracao */
public record AutorizarAlteracaoRequestDTO(

        @NotNull(message = "O funcionário que autoriza é obrigatório")
        Long funcionarioId,

        @NotBlank(message = "O motivo da autorização é obrigatório")
        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres")
        String motivo
) {
}
