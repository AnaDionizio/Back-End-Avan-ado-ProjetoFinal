package sistema_encomendas.encomenda.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Produto e quantidade de um item (no cadastro da encomenda ou em POST /encomendas/{id}/itens). */
public record ItemEncomendaRequestDTO(

        @NotNull(message = "O produto é obrigatório")
        Long produtoId,

        @NotNull(message = "A quantidade é obrigatória")
        @Min(value = 1, message = "A quantidade deve ser maior que zero")
        Integer quantidade
) {
}
