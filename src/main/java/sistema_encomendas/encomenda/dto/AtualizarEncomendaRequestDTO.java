package sistema_encomendas.encomenda.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo do PUT /encomendas/{id}.
 * Envie a data de entrega e as observações como devem ficar; o que mudar é registrado no histórico.
 */
public record AtualizarEncomendaRequestDTO(

        @NotNull(message = "A data de entrega é obrigatória")
        @FutureOrPresent(message = "A data de entrega não pode estar no passado")
        LocalDate dataEntrega,

        @Size(max = 500, message = "As observações devem ter no máximo 500 caracteres")
        String observacoes,

        @NotNull(message = "O funcionário responsável pela alteração é obrigatório")
        Long funcionarioId,

        @NotBlank(message = "O motivo da alteração é obrigatório")
        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres")
        String motivo
) {
}
