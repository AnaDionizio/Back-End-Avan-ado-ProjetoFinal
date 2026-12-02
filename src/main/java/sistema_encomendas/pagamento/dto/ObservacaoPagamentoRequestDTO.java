package sistema_encomendas.pagamento.dto;

import jakarta.validation.constraints.Size;

/** Corpo do PATCH /pagamentos/{id}/observacao (envie null ou vazio para limpar). */
public record ObservacaoPagamentoRequestDTO(

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres")
        String observacao
) {
}
