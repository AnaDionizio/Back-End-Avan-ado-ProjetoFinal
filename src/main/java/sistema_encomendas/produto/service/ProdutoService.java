package sistema_encomendas.produto.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sistema_encomendas.produto.dto.ProdutoRequestDTO;
import sistema_encomendas.produto.dto.ProdutoResponseDTO;
import sistema_encomendas.produto.entity.Produto;
import sistema_encomendas.produto.mapper.ProdutoMapper;
import sistema_encomendas.produto.repository.ProdutoRepository;
import sistema_encomendas.shared.exception.RecursoNaoEncontradoException;

@Service
public class ProdutoService {

    private final ProdutoRepository repository;
    private final ProdutoMapper mapper;

    public ProdutoService(ProdutoRepository repository, ProdutoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional
    public ProdutoResponseDTO criar(ProdutoRequestDTO dto) {
        Produto salvo = repository.save(mapper.toEntity(dto));
        return mapper.toResponse(salvo);
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponseDTO> listar(Boolean ativo) {
        List<Produto> produtos = (ativo == null) ? repository.findAll() : repository.findByAtivo(ativo);
        return mapper.toResponseList(produtos);
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponseDTO> buscarPorNome(String nome) {
        return mapper.toResponseList(repository.findByNomeContainingIgnoreCase(nome));
    }

    @Transactional(readOnly = true)
    public ProdutoResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(obterEntidade(id));
    }

    /**
     * Atualiza nome, descrição e preço.
     * O novo preço vale só para itens adicionados daqui em diante:
     * os itens já registrados guardam o preço praticado no momento do pedido.
     */
    @Transactional
    public ProdutoResponseDTO atualizar(Long id, ProdutoRequestDTO dto) {
        Produto produto = obterEntidade(id);
        produto.atualizarDados(dto.nome(), dto.descricao());
        produto.alterarPreco(dto.preco());
        return mapper.toResponse(produto);
    }

    @Transactional
    public ProdutoResponseDTO alterarPreco(Long id, BigDecimal novoPreco) {
        Produto produto = obterEntidade(id);
        produto.alterarPreco(novoPreco);
        return mapper.toResponse(produto);
    }

    @Transactional
    public void desativar(Long id) {
        obterEntidade(id).desativar();
    }

    @Transactional
    public void reativar(Long id) {
        obterEntidade(id).reativar();
    }

    /** Usado também por outros módulos (ex.: EncomendaService). */
    @Transactional(readOnly = true)
    public Produto obterEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: id " + id));
    }
}
