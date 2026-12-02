package sistema_encomendas;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;

import sistema_encomendas.cliente.entity.Cliente;
import sistema_encomendas.encomenda.entity.Encomenda;
import sistema_encomendas.funcionario.entity.Funcionario;
import sistema_encomendas.produto.entity.Produto;
import sistema_encomendas.shared.enums.CanalAtendimento;
import sistema_encomendas.shared.enums.SetorFuncionario;
import sistema_encomendas.tipoencomenda.entity.TipoEncomenda;

/** Fábrica de objetos usados nos testes de unidade (sem banco de dados). */
public final class DadosDeTeste {

    private DadosDeTeste() {
    }

    public static Cliente cliente() {
        return new Cliente("Maria", "85999999999", "maria@teste.com", "Rua A, 10", "12345678901");
    }

    public static Funcionario funcionario() {
        return new Funcionario("Ana", "ana@teste.com", "hash", SetorFuncionario.ATENDIMENTO);
    }

    public static TipoEncomenda tipo(int prazoAlteracaoDias) {
        return new TipoEncomenda("Bolo", "Bolos sob encomenda", prazoAlteracaoDias);
    }

    public static Produto produto(String preco) {
        return new Produto("Bolo de chocolate", "1 kg", new BigDecimal(preco));
    }

    /** Encomenda com entrega daqui a {@code diasAteEntrega} dias e o prazo de alteração informado. */
    public static Encomenda encomenda(int diasAteEntrega, int prazoAlteracaoDias) {
        return new Encomenda(
                LocalDate.now().plusDays(diasAteEntrega),
                "Sem lactose",
                CanalAtendimento.WHATSAPP,
                cliente(),
                funcionario(),
                tipo(prazoAlteracaoDias));
    }

    /** Simula o id que o banco geraria (os testes de unidade não usam banco). */
    public static <T> T comId(T entidade, long id) {
        try {
            Field campo = entidade.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(entidade, id);
            return entidade;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
