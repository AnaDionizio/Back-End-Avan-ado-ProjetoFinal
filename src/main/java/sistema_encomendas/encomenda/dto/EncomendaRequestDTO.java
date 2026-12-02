package sistema_encomendas.encomenda.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import sistema_encomendas.shared.enums.CanalAtendimento;

/**
 * Dados de entrada para registrar uma encomenda.
 * A lista de itens é opcional: os itens também podem ser adicionados depois.
 */
public record EncomendaRequestDTO(

        @NotNull(message = "A data de entrega é obrigatória")
        @FutureOrPresent(message = "A data de entrega não pode estar no passado")
        LocalDate dataEntrega,

        @Size(max = 500, message = "As observações devem ter no máximo 500 caracteres")
        String observacoes,

        @NotNull(message = "O canal de atendimento é obrigatório")
        CanalAtendimento canalAtendimento,

        @NotNull(message = "O cliente é obrigatório")
        Long clienteId,

        @NotNull(message = "O funcionário responsável é obrigatório")
        Long funcionarioId,

        @NotNull(message = "O tipo de encomenda é obrigatório")
        Long tipoEncomendaId,

        List<@Valid ItemEncomendaRequestDTO> itens
) {
}
