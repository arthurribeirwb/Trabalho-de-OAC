package assembler;

import static org.junit.Assert.*;

import org.junit.Test;

import architecture.Architecture;

/**
 * Testes de call e ret (pilha). Deixe este arquivo para quando a parte da pilha
 * estiver pronta (inicializacao de StkTOP e StkBOT).
 *
 * Aqui a pilha e preparada a mao em cada teste (StkTOP = StkBOT = 100).
 * Quando o assembler/readExec inicializarem a pilha de verdade, acrescente um teste
 * conferindo que StkTOP e StkBOT comecam com o valor certo.
 */
public class TestPilhaB3 extends Architecture {

	@Test
	public void testCall() {

		// call 50
		getMemory().getDataList()[31] = 50;
		getExtbus1().put(30);
		getPC().store();

		// pilha vazia: StkTOP e StkBOT apontam para a posicao 100
		getIntbus2().put(100);
		getStkTOP().internalStore();
		getIntbus2().put(100);
		getStkBOT().internalStore();

		call();

		// PC deve estar em 50
		getPC().read();
		assertEquals(50, getExtbus1().get());
		// o endereco de retorno (32, instrucao depois do call) esta na posicao 100
		assertEquals(32, getMemory().getDataList()[100]);
		// StkTOP recuou uma posicao (a pilha cresce para enderecos menores)
		getStkTOP().internalRead();
		assertEquals(99, getIntbus2().get());
		// StkBOT nao muda
		getStkBOT().internalRead();
		assertEquals(100, getIntbus2().get());
	}

	@Test
	public void testRet() {

		// ret   (o endereco de retorno 77 ja esta empilhado na posicao 100)
		getMemory().getDataList()[100] = 77;
		getExtbus1().put(30);
		getPC().store();
		getIntbus2().put(99);
		getStkTOP().internalStore();
		getIntbus2().put(100);
		getStkBOT().internalStore();

		ret();

		// PC volta para 77
		getPC().read();
		assertEquals(77, getExtbus1().get());
		// StkTOP avancou uma posicao: voltou para 100
		getStkTOP().internalRead();
		assertEquals(100, getIntbus2().get());
	}

	@Test(timeout = 3000)
	public void testProgramaComCallERet() {
		//	posicao 0:  call 5
		//	posicao 2:  fim
		//	posicao 5:  move 42 %REG1
		//	posicao 8:  ret
		getMemory().getDataList()[0] = 16;
		getMemory().getDataList()[1] = 5;
		getMemory().getDataList()[2] = -1;
		getMemory().getDataList()[5] = 9;
		getMemory().getDataList()[6] = 42;
		getMemory().getDataList()[7] = 1;
		getMemory().getDataList()[8] = 17;

		getIntbus2().put(100);
		getStkTOP().internalStore();
		getIntbus2().put(100);
		getStkBOT().internalStore();

		controlUnitEexec();

		getRegistersList().get(1).read();
		assertEquals(42, getExtbus1().get());
		// a pilha terminou vazia
		getStkTOP().internalRead();
		assertEquals(100, getIntbus2().get());
	}
}
