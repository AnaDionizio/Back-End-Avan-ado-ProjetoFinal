package sistema_encomendas.produto.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import sistema_encomendas.produto.dto.ProdutoRequestDTO;
import sistema_encomendas.produto.dto.ProdutoResponseDTO;
import sistema_encomendas.produto.entity.Produto;

@Component
public class ProdutoMapper {

    public Produto toEntity(ProdutoRequestDTO dto) {
        return new Produto(dto.nome(), dto.descricao(), dto.preco());
    }

    public ProdutoResponseDTO toResponse(Produto produto) {
        return new ProdutoResponseDTO(
                produto.getId(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getPreco(),
                produto.isAtivo());
    }

    public List<ProdutoResponseDTO> toResponseList(List<Produto> produtos) {
        return produtos.stream().map(this::toResponse).toList();
    }
}
