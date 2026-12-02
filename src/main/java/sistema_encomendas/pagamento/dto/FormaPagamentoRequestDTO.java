package sistema_encomendas.pagamento.dto;

import jakarta.validation.constraints.NotNull;

import sistema_encomendas.shared.enums.FormaPagamento;

/** Corpo do PATCH /pagamentos/{id}/forma */
public record FormaPagamentoRequestDTO(

        @NotNull(message = "A forma de pagamento é obrigatória")
        FormaPagamento formaPagamento
) {
}
