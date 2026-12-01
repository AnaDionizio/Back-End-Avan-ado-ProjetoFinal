package sistema_encomendas.encomenda.dto;

import jakarta.validation.constraints.NotNull;

import sistema_encomendas.shared.enums.StatusEncomenda;

/** Corpo do PATCH /encomendas/{id}/status */
public record AlterarStatusRequestDTO(

        @NotNull(message = "O novo status é obrigatório")
        StatusEncomenda status
) {
}
