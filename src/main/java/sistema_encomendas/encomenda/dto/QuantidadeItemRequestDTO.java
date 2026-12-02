package sistema_encomendas.encomenda.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Corpo do PATCH /encomendas/{id}/itens/{itemId} */
public record QuantidadeItemRequestDTO(

        @NotNull(message = "A quantidade é obrigatória")
        @Min(value = 1, message = "A quantidade deve ser maior que zero")
        Integer quantidade
) {
}
