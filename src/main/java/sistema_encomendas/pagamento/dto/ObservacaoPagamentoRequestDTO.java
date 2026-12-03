package sistema_encomendas.pagamento.dto;

import jakarta.validation.constraints.Size;


public record ObservacaoPagamentoRequestDTO(

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres")
        String observacao
) {
}
