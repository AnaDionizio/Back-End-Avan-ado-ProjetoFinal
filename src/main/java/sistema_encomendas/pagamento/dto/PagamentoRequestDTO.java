package sistema_encomendas.pagamento.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import sistema_encomendas.shared.enums.FormaPagamento;

/** Corpo do POST /encomendas/{encomendaId}/pagamentos */
public record PagamentoRequestDTO(

        @NotNull(message = "O valor é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "O valor deve ter no máximo 8 dígitos inteiros e 2 decimais")
        BigDecimal valor,

        @NotNull(message = "A forma de pagamento é obrigatória")
        FormaPagamento formaPagamento,

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres")
        String observacao,

        @NotNull(message = "O funcionário responsável é obrigatório")
        Long funcionarioId
) {
}
