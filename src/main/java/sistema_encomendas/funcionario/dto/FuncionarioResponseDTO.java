package sistema_encomendas.funcionario.dto;

import sistema_encomendas.shared.enums.SetorFuncionario;


public record FuncionarioResponseDTO(
        Long id,
        String nome,
        String email,
        SetorFuncionario setor,
        boolean ativo
) {
}