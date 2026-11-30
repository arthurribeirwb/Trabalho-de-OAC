package architecture;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

/**
 * Testes das 18 instruções da arquitetura B3.
 *
 * COMO FUNCIONA
 * Cada teste chama DIRETAMENTE o microprograma da instrução (ex.: arquitetura.addRegReg()),
 * sem passar pelo assembler e sem passar pelo ciclo de busca (fetch). Antes da chamada, o teste:
 *   1. coloca o PC no endereço 10 (onde estaria o opcode da instrução);
 *   2. escreve os operandos nas posições 11, 12 e 13 da memória;
 *   3. coloca valores conhecidos nos registradores.
 * Depois da chamada, confere registradores, memória, flags e o PC.
 *
 * ONDE O PC DEVE TERMINAR (o opcode está no endereço 10)
 *   - instrução com 1 operando (inc, jmp, jn, jnz, call, quando não desvia): PC = 12
 *   - instrução com 2 operandos (add, sub, move):                            PC = 13
 *   - instrução com 3 operandos (jeq, jlw, quando não desvia):                PC = 14
 *   - desvio tomado: PC = endereço de destino
 *
 * OS OPERANDOS FICAM NA MEMÓRIA NA MESMA ORDEM EM QUE SÃO ESCRITOS NO ASSEMBLY
 *   Ex.: "sub %REG0 %REG1"  -> memória[11] = id do REG0, memória[12] = id do REG1
 *        "add 40 %REG1"     -> memória[11] = 40,          memória[12] = id do REG1
 *
 * Os ids dos registradores são descobertos pelo NOME na registersList (REG0, REG1...),
 * então os testes funcionam qualquer que seja a ordem da sua fillRegistersList.
 */
public class TestInstrucoesB3 {

	private static final int ENDERECO_DA_INSTRUCAO = 10;
	private static final int ENDERECO_DO_DADO = 40;
	private static final int ENDERECO_DE_DESTINO = 50;
	private static final int TOPO_INICIAL_DA_PILHA = 100;

	private static final int PC_APOS_UM_OPERANDO = 12;
	private static final int PC_APOS_DOIS_OPERANDOS = 13;
	private static final int PC_APOS_TRES_OPERANDOS = 14;

	// valores "sentinela": registradores que NÃO participam do teste e não podem mudar
	private static final int VALOR_SENTINELA_REG2 = 222;
	private static final int VALOR_SENTINELA_REG3 = 333;

	private Architecture arquitetura;

	@Before
	public void prepararArquitetura() {
		arquitetura = new Architecture();
		colocarPCEm(ENDERECO_DA_INSTRUCAO);
		gravarRegistrador("REG2", VALOR_SENTINELA_REG2);
		gravarRegistrador("REG3", VALOR_SENTINELA_REG3);
		definirFlags(0, 0);
	}

	// =====================================================================
	// FUNÇÕES AUXILIARES (não são testes)
	// =====================================================================

	private int[] memoria() {
		return arquitetura.getMemory().getDataList();
	}

	private void colocarPCEm(int endereco) {
		arquitetura.getExtbus1().put(endereco);
		arquitetura.getPC().store();
	}

	private int lerPC() {
		return arquitetura.getPC().getData();
	}

	private int idDoRegistrador(String nomeDoRegistrador) {
		for (int posicao = 0; posicao < arquitetura.getRegistersList().size(); posicao++) {
			if (nomeDoRegistrador.equals(arquitetura.getRegistersList().get(posicao).getRegisterName())) {
				return posicao;
			}
		}
		fail("Registrador '" + nomeDoRegistrador + "' não encontrado na registersList. "
				+ "Confira o nome dado no construtor (componentsInstances) e se ele foi adicionado em fillRegistersList.");
		return -1;
	}

	/** Grava o valor pelo barramento interno (nos dois, para servir também aos registradores da pilha). */
	private void gravarRegistrador(String nomeDoRegistrador, int valor) {
		arquitetura.getIntbus1().put(valor);
		arquitetura.getIntbus2().put(valor);
		arquitetura.getRegistersList().get(idDoRegistrador(nomeDoRegistrador)).internalStore();
	}

	private int lerRegistrador(String nomeDoRegistrador) {
		return arquitetura.getRegistersList().get(idDoRegistrador(nomeDoRegistrador)).getData();
	}

	/** Escreve os operandos logo depois do opcode: posições 11, 12, 13... */
	private void gravarOperandos(int... operandos) {
		for (int posicao = 0; posicao < operandos.length; posicao++) {
			memoria()[ENDERECO_DA_INSTRUCAO + 1 + posicao] = operandos[posicao];
		}
	}

	private void definirFlags(int zero, int negativo) {
		arquitetura.getFlags().setBit(0, zero);
		arquitetura.getFlags().setBit(1, negativo);
	}

	private void verificarFlags(int zeroEsperado, int negativoEsperado) {
		assertEquals("flag zero", zeroEsperado, arquitetura.getFlags().getBit(0));
		assertEquals("flag negativo", negativoEsperado, arquitetura.getFlags().getBit(1));
	}

	private void verificarPC(int pcEsperado) {
		assertEquals("PC final", pcEsperado, lerPC());
	}

	private void verificarRegistradoresReservasIntactos() {
		assertEquals("REG2 não deveria ter mudado", VALOR_SENTINELA_REG2, lerRegistrador("REG2"));
		assertEquals("REG3 não deveria ter mudado", VALOR_SENTINELA_REG3, lerRegistrador("REG3"));
	}

	private void prepararPilha(int topo, int base) {
		gravarRegistrador("StkTOP", topo);
		gravarRegistrador("StkBOT", base);
	}

	private int opcodeDe(String nomeDaInstrucao) {
		int opcode = arquitetura.getCommandsList().indexOf(nomeDaInstrucao);
		assertTrue("'" + nomeDaInstrucao + "' não está na commandsList", opcode >= 0);
		return opcode;
	}

	private void carregarProgramaNoEndereco0(int... programa) {
		for (int posicao = 0; posicao < programa.length; posicao++) {
			memoria()[posicao] = programa[posicao];
		}
	}

	// =====================================================================
	// ESTRUTURA: lista de comandos e registradores
	// =====================================================================

	@Test
	public void listaDeComandos_temAs18InstrucoesNaOrdemDoSwitch() {
		String[] esperados = { "addRegReg", "addMemReg", "addRegMem", "subRegReg", "subMemReg", "subImmReg",
				"moveMemReg", "moveRegMem", "moveRegReg", "moveImmReg", "inc", "jmp", "jn", "jnz", "jeq", "jlw",
				"call", "ret" };
		assertEquals(18, arquitetura.getCommandsList().size());
		for (int posicao = 0; posicao < esperados.length; posicao++) {
			assertEquals("opcode " + posicao, esperados[posicao], arquitetura.getCommandsList().get(posicao));
		}
	}

	@Test
	public void registradoresDaB3_estaoNaLista() {
		String[] nomes = { "REG0", "REG1", "REG2", "REG3", "PC", "IR", "StkTOP", "StkBOT" };
		for (String nome : nomes) {
			idDoRegistrador(nome); // falha com mensagem clara se não existir
		}
	}

	// =====================================================================
	// 1. add %regA %regB   ||  RegB <- RegA + RegB
	// =====================================================================

	private void executarAddRegReg(int valorRegA, int valorRegB) {
		gravarRegistrador("REG0", valorRegA);
		gravarRegistrador("REG1", valorRegB);
		gravarOperandos(idDoRegistrador("REG0"), idDoRegistrador("REG1"));
		arquitetura.addRegReg();
	}

	@Test
	public void addRegReg_somaPositiva() {
		executarAddRegReg(3, 4);
		assertEquals(7, lerRegistrador("REG1"));
		assertEquals("REG0 (origem) não deveria mudar", 3, lerRegistrador("REG0"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(0, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void addRegReg_resultadoNegativo() {
		executarAddRegReg(-8, 3);
		assertEquals(-5, lerRegistrador("REG1"));
		verificarFlags(0, 1);
	}

	@Test
	public void addRegReg_resultadoZero() {
		executarAddRegReg(5, -5);
		assertEquals(0, lerRegistrador("REG1"));
		verificarFlags(1, 0);
	}

	// =====================================================================
	// 2. add <mem> %regA   ||  RegA <- memória[mem] + RegA
	// =====================================================================

	private void executarAddMemReg(int valorNaMemoria, int valorRegA) {
		memoria()[ENDERECO_DO_DADO] = valorNaMemoria;
		gravarRegistrador("REG1", valorRegA);
		gravarOperandos(ENDERECO_DO_DADO, idDoRegistrador("REG1"));
		arquitetura.addMemReg();
	}

	@Test
	public void addMemReg_somaPositiva() {
		executarAddMemReg(5, 8);
		assertEquals(13, lerRegistrador("REG1"));
		assertEquals("a memória não deveria mudar", 5, memoria()[ENDERECO_DO_DADO]);
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(0, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void addMemReg_resultadoNegativo() {
		executarAddMemReg(-8, 3);
		assertEquals(-5, lerRegistrador("REG1"));
		verificarFlags(0, 1);
	}

	@Test
	public void addMemReg_resultadoZero() {
		executarAddMemReg(5, -5);
		assertEquals(0, lerRegistrador("REG1"));
		verificarFlags(1, 0);
	}

	// =====================================================================
	// 3. add %regA <mem>   ||  memória[mem] <- RegA + memória[mem]   (RegA NÃO muda)
	// =====================================================================

	private void executarAddRegMem(int valorRegA, int valorNaMemoria) {
		gravarRegistrador("REG1", valorRegA);
		memoria()[ENDERECO_DO_DADO] = valorNaMemoria;
		gravarOperandos(idDoRegistrador("REG1"), ENDERECO_DO_DADO);
		arquitetura.addRegMem();
	}

	@Test
	public void addRegMem_somaPositiva() {
		executarAddRegMem(8, 5);
		assertEquals(13, memoria()[ENDERECO_DO_DADO]);
		assertEquals("RegA não deveria mudar", 8, lerRegistrador("REG1"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(0, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void addRegMem_resultadoNegativo() {
		executarAddRegMem(-8, 3);
		assertEquals(-5, memoria()[ENDERECO_DO_DADO]);
		assertEquals(-8, lerRegistrador("REG1"));
		verificarFlags(0, 1);
	}

	@Test
	public void addRegMem_resultadoZero() {
		executarAddRegMem(5, -5);
		assertEquals(0, memoria()[ENDERECO_DO_DADO]);
		assertEquals(5, lerRegistrador("REG1"));
		verificarFlags(1, 0);
	}

	// =====================================================================
	// 4. sub %regA %regB   ||  RegB <- RegA - RegB
	// =====================================================================

	private void executarSubRegReg(int valorRegA, int valorRegB) {
		gravarRegistrador("REG0", valorRegA);
		gravarRegistrador("REG1", valorRegB);
		gravarOperandos(idDoRegistrador("REG0"), idDoRegistrador("REG1"));
		arquitetura.subRegReg();
	}

	@Test
	public void subRegReg_resultadoPositivo() {
		executarSubRegReg(10, 3);
		assertEquals(7, lerRegistrador("REG1"));
		assertEquals("REG0 (origem) não deveria mudar", 10, lerRegistrador("REG0"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(0, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void subRegReg_direcaoDaSubtracao_RegA_menos_RegB() {
		executarSubRegReg(3, 10); // 3 - 10 = -7 (se der +7, a ordem na ULA está invertida)
		assertEquals(-7, lerRegistrador("REG1"));
		verificarFlags(0, 1);
	}

	@Test
	public void subRegReg_resultadoZero() {
		executarSubRegReg(5, 5);
		assertEquals(0, lerRegistrador("REG1"));
		verificarFlags(1, 0);
	}

	// =====================================================================
	// 5. sub <mem> %regA   ||  RegA <- memória[mem] - RegA
	// =====================================================================

	private void executarSubMemReg(int valorNaMemoria, int valorRegA) {
		memoria()[ENDERECO_DO_DADO] = valorNaMemoria;
		gravarRegistrador("REG1", valorRegA);
		gravarOperandos(ENDERECO_DO_DADO, idDoRegistrador("REG1"));
		arquitetura.subMemReg();
	}

	@Test
	public void subMemReg_resultadoPositivo() {
		executarSubMemReg(20, 8);
		assertEquals(12, lerRegistrador("REG1"));
		assertEquals("a memória não deveria mudar", 20, memoria()[ENDERECO_DO_DADO]);
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(0, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void subMemReg_direcaoDaSubtracao_memoria_menos_RegA() {
		executarSubMemReg(5, 8); // 5 - 8 = -3 (se der +3, a ordem na ULA está invertida)
		assertEquals(-3, lerRegistrador("REG1"));
		verificarFlags(0, 1);
	}

	@Test
	public void subMemReg_resultadoZero() {
		executarSubMemReg(8, 8);
		assertEquals(0, lerRegistrador("REG1"));
		verificarFlags(1, 0);
	}

	// =====================================================================
	// 6. sub imm %regA   ||  RegA <- imm - RegA
	// =====================================================================

	private void executarSubImmReg(int valorImediato, int valorRegA) {
		gravarRegistrador("REG1", valorRegA);
		gravarOperandos(valorImediato, idDoRegistrador("REG1"));
		arquitetura.subImmReg();
	}

	@Test
	public void subImmReg_resultadoPositivo() {
		executarSubImmReg(20, 8);
		assertEquals(12, lerRegistrador("REG1"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(0, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void subImmReg_direcaoDaSubtracao_imediato_menos_RegA() {
		executarSubImmReg(5, 8); // 5 - 8 = -3
		assertEquals(-3, lerRegistrador("REG1"));
		verificarFlags(0, 1);
	}

	@Test
	public void subImmReg_resultadoZero() {
		executarSubImmReg(8, 8);
		assertEquals(0, lerRegistrador("REG1"));
		verificarFlags(1, 0);
	}

	@Test
	public void subImmReg_zeroMenosRegA_trocaOSinal() {
		executarSubImmReg(0, 6); // truque usado no MDC: 0 - 6 = -6
		assertEquals(-6, lerRegistrador("REG1"));
	}

	// =====================================================================
	// 7. move <mem> %regA   ||  RegA <- memória[mem]       (move NÃO altera flags)
	// =====================================================================

	@Test
	public void moveMemReg_copiaValorDaMemoriaParaORegistrador() {
		memoria()[ENDERECO_DO_DADO] = 9;
		gravarRegistrador("REG0", 77);
		gravarRegistrador("REG1", 4);
		definirFlags(1, 1);
		gravarOperandos(ENDERECO_DO_DADO, idDoRegistrador("REG1"));

		arquitetura.moveMemReg();

		assertEquals(9, lerRegistrador("REG1"));
		assertEquals("a memória não deveria mudar", 9, memoria()[ENDERECO_DO_DADO]);
		assertEquals("REG0 não deveria mudar", 77, lerRegistrador("REG0"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(1, 1);
		verificarRegistradoresReservasIntactos();
	}

	// =====================================================================
	// 8. move %regA <mem>   ||  memória[mem] <- RegA
	// =====================================================================

	@Test
	public void moveRegMem_copiaORegistradorParaAMemoria() {
		gravarRegistrador("REG0", 77);
		gravarRegistrador("REG1", 21);
		memoria()[ENDERECO_DO_DADO] = 5;
		definirFlags(1, 1);
		gravarOperandos(idDoRegistrador("REG1"), ENDERECO_DO_DADO);

		arquitetura.moveRegMem();

		assertEquals(21, memoria()[ENDERECO_DO_DADO]);
		assertEquals("RegA não deveria mudar", 21, lerRegistrador("REG1"));
		assertEquals("REG0 não deveria mudar", 77, lerRegistrador("REG0"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(1, 1);
		verificarRegistradoresReservasIntactos();
	}

	// =====================================================================
	// 9. move %regA %regB   ||  RegB <- RegA
	// =====================================================================

	@Test
	public void moveRegReg_copiaDeUmRegistradorParaOutro() {
		gravarRegistrador("REG0", 33);
		gravarRegistrador("REG1", 4);
		definirFlags(1, 1);
		gravarOperandos(idDoRegistrador("REG0"), idDoRegistrador("REG1"));

		arquitetura.moveRegReg();

		assertEquals(33, lerRegistrador("REG1"));
		assertEquals("REG0 (origem) não deveria mudar", 33, lerRegistrador("REG0"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(1, 1);
		verificarRegistradoresReservasIntactos();
	}

	// =====================================================================
	// 10. move imm %regA   ||  RegA <- imediato
	// =====================================================================

	@Test
	public void moveImmReg_carregaImediatoNoRegistrador() {
		gravarRegistrador("REG0", 77);
		gravarRegistrador("REG1", 4);
		definirFlags(1, 1);
		gravarOperandos(25, idDoRegistrador("REG1"));

		arquitetura.moveImmReg();

		assertEquals(25, lerRegistrador("REG1"));
		assertEquals("REG0 não deveria mudar", 77, lerRegistrador("REG0"));
		verificarPC(PC_APOS_DOIS_OPERANDOS);
		verificarFlags(1, 1);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void moveImmReg_aceitaImediatoNegativo() {
		gravarOperandos(-7, idDoRegistrador("REG1"));
		arquitetura.moveImmReg();
		assertEquals(-7, lerRegistrador("REG1"));
	}

	// =====================================================================
	// 11. inc %regA   ||  RegA++
	// =====================================================================

	private void executarInc(int valorRegA) {
		gravarRegistrador("REG1", valorRegA);
		gravarOperandos(idDoRegistrador("REG1"));
		arquitetura.inc();
	}

	@Test
	public void inc_somaUm() {
		executarInc(9);
		assertEquals(10, lerRegistrador("REG1"));
		verificarPC(PC_APOS_UM_OPERANDO);
		verificarFlags(0, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void inc_resultadoNegativo() {
		executarInc(-5);
		assertEquals(-4, lerRegistrador("REG1"));
		verificarFlags(0, 1);
	}

	@Test
	public void inc_resultadoZero() {
		executarInc(-1);
		assertEquals(0, lerRegistrador("REG1"));
		verificarFlags(1, 0);
	}

	// =====================================================================
	// 12. jmp <mem>   ||  PC <- mem
	// =====================================================================

	@Test
	public void jmp_desviaIncondicionalmente() {
		definirFlags(1, 1);
		gravarOperandos(ENDERECO_DE_DESTINO);
		arquitetura.jmp();
		verificarPC(ENDERECO_DE_DESTINO);
		verificarFlags(1, 1);
		verificarRegistradoresReservasIntactos();
	}

	// =====================================================================
	// 13. jn <mem>   ||  se última operação < 0 então PC <- mem
	// =====================================================================

	@Test
	public void jn_desviaQuandoFlagNegativoLigada() {
		definirFlags(0, 1);
		gravarOperandos(ENDERECO_DE_DESTINO);
		arquitetura.jn();
		verificarPC(ENDERECO_DE_DESTINO);
		verificarFlags(0, 1);
	}

	@Test
	public void jn_naoDesviaQuandoFlagNegativoDesligada() {
		definirFlags(0, 0);
		gravarOperandos(ENDERECO_DE_DESTINO);
		arquitetura.jn();
		verificarPC(PC_APOS_UM_OPERANDO);
		verificarFlags(0, 0);
	}

	// =====================================================================
	// 14. jnz <mem>   ||  se última operação != 0 então PC <- mem
	// =====================================================================

	@Test
	public void jnz_desviaQuandoFlagZeroDesligada() {
		definirFlags(0, 0);
		gravarOperandos(ENDERECO_DE_DESTINO);
		arquitetura.jnz();
		verificarPC(ENDERECO_DE_DESTINO);
		verificarFlags(0, 0);
	}

	@Test
	public void jnz_naoDesviaQuandoFlagZeroLigada() {
		definirFlags(1, 0);
		gravarOperandos(ENDERECO_DE_DESTINO);
		arquitetura.jnz();
		verificarPC(PC_APOS_UM_OPERANDO);
		verificarFlags(1, 0);
	}

	// =====================================================================
	// 15. jeq %regA %regB <mem>   ||  se RegA == RegB então PC <- mem
	// =====================================================================

	private void executarJeq(int valorRegA, int valorRegB) {
		gravarRegistrador("REG0", valorRegA);
		gravarRegistrador("REG1", valorRegB);
		gravarOperandos(idDoRegistrador("REG0"), idDoRegistrador("REG1"), ENDERECO_DE_DESTINO);
		arquitetura.jeq();
	}

	@Test
	public void jeq_desviaQuandoIguais() {
		executarJeq(7, 7);
		verificarPC(ENDERECO_DE_DESTINO);
		assertEquals(7, lerRegistrador("REG0"));
		assertEquals(7, lerRegistrador("REG1"));
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void jeq_naoDesviaQuandoDiferentes() {
		executarJeq(7, 8);
		verificarPC(PC_APOS_TRES_OPERANDOS);
		assertEquals("REG0 não deveria mudar", 7, lerRegistrador("REG0"));
		assertEquals("REG1 não deveria mudar", 8, lerRegistrador("REG1"));
		verificarRegistradoresReservasIntactos();
	}

	// =====================================================================
	// 16. jlw %regA %regB <mem>   ||  se RegA < RegB então PC <- mem
	// =====================================================================

	private void executarJlw(int valorRegA, int valorRegB) {
		gravarRegistrador("REG0", valorRegA);
		gravarRegistrador("REG1", valorRegB);
		gravarOperandos(idDoRegistrador("REG0"), idDoRegistrador("REG1"), ENDERECO_DE_DESTINO);
		arquitetura.jlw();
	}

	@Test
	public void jlw_desviaQuandoRegAMenorQueRegB() {
		executarJlw(3, 9);
		verificarPC(ENDERECO_DE_DESTINO);
		assertEquals(3, lerRegistrador("REG0"));
		assertEquals(9, lerRegistrador("REG1"));
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void jlw_naoDesviaQuandoIguais() {
		executarJlw(9, 9);
		verificarPC(PC_APOS_TRES_OPERANDOS);
	}

	@Test
	public void jlw_naoDesviaQuandoRegAMaiorQueRegB() {
		executarJlw(9, 3);
		verificarPC(PC_APOS_TRES_OPERANDOS);
		assertEquals(9, lerRegistrador("REG0"));
		assertEquals(3, lerRegistrador("REG1"));
	}

	// =====================================================================
	// 17. call <mem>   ||  empilha o endereço de retorno e PC <- mem
	// 18. ret          ||  PC <- pop()
	// A pilha cresce para endereços MENORES: StkTOP aponta para a próxima posição livre.
	// =====================================================================

	@Test
	public void call_empilhaEnderecoDeRetornoEDesvia() {
		prepararPilha(TOPO_INICIAL_DA_PILHA, TOPO_INICIAL_DA_PILHA);
		gravarRegistrador("REG0", 1);
		gravarRegistrador("REG1", 2);
		definirFlags(1, 0);
		gravarOperandos(ENDERECO_DE_DESTINO);

		arquitetura.call();

		verificarPC(ENDERECO_DE_DESTINO);
		assertEquals("endereço de retorno (instrução seguinte ao call) no topo antigo",
				PC_APOS_UM_OPERANDO, memoria()[TOPO_INICIAL_DA_PILHA]);
		assertEquals("StkTOP recua uma posição", TOPO_INICIAL_DA_PILHA - 1, lerRegistrador("StkTOP"));
		assertEquals("StkBOT não muda", TOPO_INICIAL_DA_PILHA, lerRegistrador("StkBOT"));
		assertEquals("REG0 não deveria mudar", 1, lerRegistrador("REG0"));
		assertEquals("REG1 não deveria mudar", 2, lerRegistrador("REG1"));
		verificarFlags(1, 0);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void ret_voltaParaOEnderecoGuardadoEDesempilha() {
		prepararPilha(TOPO_INICIAL_DA_PILHA - 1, TOPO_INICIAL_DA_PILHA);
		memoria()[TOPO_INICIAL_DA_PILHA] = 77; // endereço de retorno já empilhado
		definirFlags(0, 1);

		arquitetura.ret();

		verificarPC(77);
		assertEquals("StkTOP avança uma posição", TOPO_INICIAL_DA_PILHA, lerRegistrador("StkTOP"));
		assertEquals("StkBOT não muda", TOPO_INICIAL_DA_PILHA, lerRegistrador("StkBOT"));
		verificarFlags(0, 1);
		verificarRegistradoresReservasIntactos();
	}

	@Test
	public void callSeguidoDeRet_voltaParaAInstrucaoSeguinteAoCall() {
		prepararPilha(TOPO_INICIAL_DA_PILHA, TOPO_INICIAL_DA_PILHA);
		gravarOperandos(ENDERECO_DE_DESTINO);

		arquitetura.call();
		arquitetura.ret();

		verificarPC(PC_APOS_UM_OPERANDO);
		assertEquals("a pilha deve voltar ao estado inicial", TOPO_INICIAL_DA_PILHA, lerRegistrador("StkTOP"));
	}

	@Test
	public void callsAninhados_empilhamEDesempilhamNaOrdemCerta() {
		prepararPilha(TOPO_INICIAL_DA_PILHA, TOPO_INICIAL_DA_PILHA);
		gravarOperandos(ENDERECO_DE_DESTINO); // primeiro call (em 10) vai para 50
		arquitetura.call();
		verificarPC(ENDERECO_DE_DESTINO);

		memoria()[ENDERECO_DE_DESTINO + 1] = 60; // segundo call (em 50) vai para 60
		arquitetura.call();
		verificarPC(60);
		assertEquals("retorno do 2º call (instrução depois do call em 50)", 52, memoria()[TOPO_INICIAL_DA_PILHA - 1]);
		assertEquals(TOPO_INICIAL_DA_PILHA - 2, lerRegistrador("StkTOP"));

		arquitetura.ret();
		verificarPC(52);
		arquitetura.ret();
		verificarPC(PC_APOS_UM_OPERANDO);
		assertEquals(TOPO_INICIAL_DA_PILHA, lerRegistrador("StkTOP"));
	}

	// =====================================================================
	// TESTES DE INTEGRAÇÃO: ciclo completo (busca + decodificação + execução)
	// Só rodam bem quando as instruções usadas estiverem implementadas.
	// O timeout evita travar: uma instrução vazia não avança o PC e o simulador ficaria em loop.
	// =====================================================================

	@Test(timeout = 3000)
	public void cicloCompleto_moveImmRegEAddRegReg() {
		int idREG0 = idDoRegistrador("REG0");
		int idREG1 = idDoRegistrador("REG1");
		carregarProgramaNoEndereco0(
				opcodeDe("moveImmReg"), 5, idREG0,
				opcodeDe("moveImmReg"), 7, idREG1,
				opcodeDe("addRegReg"), idREG0, idREG1,
				-1);
		colocarPCEm(0);

		arquitetura.controlUnitEexec();

		assertEquals(5, lerRegistrador("REG0"));
		assertEquals(12, lerRegistrador("REG1"));
	}

	@Test(timeout = 3000)
	public void cicloCompleto_laCoComIncEJn() {
		int idREG0 = idDoRegistrador("REG0");
		// REG0 = -3; laço: inc REG0; jn laço  -> termina quando REG0 chega a 0
		carregarProgramaNoEndereco0(
				opcodeDe("moveImmReg"), -3, idREG0,   // endereços 0-2
				opcodeDe("inc"), idREG0,              // endereços 3-4  (início do laço)
				opcodeDe("jn"), 3,                    // endereços 5-6
				-1);                                  // endereço 7
		colocarPCEm(0);

		arquitetura.controlUnitEexec();

		assertEquals(0, lerRegistrador("REG0"));
	}

	@Test(timeout = 3000)
	public void cicloCompleto_callERet() {
		int idREG0 = idDoRegistrador("REG0");
		prepararPilha(TOPO_INICIAL_DA_PILHA, TOPO_INICIAL_DA_PILHA);
		carregarProgramaNoEndereco0(
				opcodeDe("call"), 5,                  // endereços 0-1
				-1,                                   // endereço 2: fim, depois de voltar
				0, 0,                                 // endereços 3-4: não executados
				opcodeDe("moveImmReg"), 42, idREG0,   // endereços 5-7: "função"
				opcodeDe("ret"));                     // endereço 8
		colocarPCEm(0);

		arquitetura.controlUnitEexec();

		assertEquals(42, lerRegistrador("REG0"));
		assertEquals("pilha deve terminar vazia", TOPO_INICIAL_DA_PILHA, lerRegistrador("StkTOP"));
	}
}
