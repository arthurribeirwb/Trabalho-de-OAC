package assembler;

import static org.junit.Assert.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Testes do assembler da B3.
 *
 * Convencao do codigo objeto (antes de trocar variaveis, labels e registradores):
 * - o opcode e o indice da instrucao na commandsList
 * - variavel ou label vira "&nome"
 * - registrador continua "%REG1" (so e trocado pelo id no replaceRegisters)
 * - numero (imediato) continua numero
 */
public class TestAssemblerB3 {

	@Rule
	public TemporaryFolder pastaTemporaria = new TemporaryFolder();

	@Test
	public void testProccessCommand() {
		Assembler ass;

		// add %REG1 %REG2  -> addRegReg (0)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "add", "%REG1", "%REG2" });
		assertEquals("[0, %REG1, %REG2]", ass.getObjProgram().toString());

		// add var %REG1  -> addMemReg (1)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "add", "var", "%REG1" });
		assertEquals("[1, &var, %REG1]", ass.getObjProgram().toString());

		// add %REG1 var  -> addRegMem (2)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "add", "%REG1", "var" });
		assertEquals("[2, %REG1, &var]", ass.getObjProgram().toString());

		// sub %REG1 %REG2  -> subRegReg (3)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "sub", "%REG1", "%REG2" });
		assertEquals("[3, %REG1, %REG2]", ass.getObjProgram().toString());

		// sub var %REG1  -> subMemReg (4)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "sub", "var", "%REG1" });
		assertEquals("[4, &var, %REG1]", ass.getObjProgram().toString());

		// sub 5 %REG1  -> subImmReg (5)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "sub", "5", "%REG1" });
		assertEquals("[5, 5, %REG1]", ass.getObjProgram().toString());

		// sub -5 %REG1  -> subImmReg com imediato negativo
		ass = new Assembler();
		ass.proccessCommand(new String[] { "sub", "-5", "%REG1" });
		assertEquals("[5, -5, %REG1]", ass.getObjProgram().toString());

		// move var %REG1  -> moveMemReg (6)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "move", "var", "%REG1" });
		assertEquals("[6, &var, %REG1]", ass.getObjProgram().toString());

		// move %REG1 var  -> moveRegMem (7)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "move", "%REG1", "var" });
		assertEquals("[7, %REG1, &var]", ass.getObjProgram().toString());

		// move %REG1 %REG2  -> moveRegReg (8)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "move", "%REG1", "%REG2" });
		assertEquals("[8, %REG1, %REG2]", ass.getObjProgram().toString());

		// move 5 %REG1  -> moveImmReg (9)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "move", "5", "%REG1" });
		assertEquals("[9, 5, %REG1]", ass.getObjProgram().toString());

		// inc %REG1  -> inc (10)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "inc", "%REG1" });
		assertEquals("[10, %REG1]", ass.getObjProgram().toString());

		// jmp label  -> jmp (11)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "jmp", "label" });
		assertEquals("[11, &label]", ass.getObjProgram().toString());

		// jn label  -> jn (12)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "jn", "label" });
		assertEquals("[12, &label]", ass.getObjProgram().toString());

		// jnz label  -> jnz (13)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "jnz", "label" });
		assertEquals("[13, &label]", ass.getObjProgram().toString());

		// jeq %REG1 %REG2 label  -> jeq (14), tres operandos
		ass = new Assembler();
		ass.proccessCommand(new String[] { "jeq", "%REG1", "%REG2", "label" });
		assertEquals("[14, %REG1, %REG2, &label]", ass.getObjProgram().toString());

		// jlw %REG1 %REG2 label  -> jlw (15), tres operandos
		ass = new Assembler();
		ass.proccessCommand(new String[] { "jlw", "%REG1", "%REG2", "label" });
		assertEquals("[15, %REG1, %REG2, &label]", ass.getObjProgram().toString());

		// call label  -> call (16)
		ass = new Assembler();
		ass.proccessCommand(new String[] { "call", "label" });
		assertEquals("[16, &label]", ass.getObjProgram().toString());

		// ret  -> ret (17), sem operandos: so uma linha
		ass = new Assembler();
		ass.proccessCommand(new String[] { "ret" });
		assertEquals("[17]", ass.getObjProgram().toString());
	}

	@Test
	public void testParse() {
		Assembler ass = new Assembler();
		ArrayList<String> lines = new ArrayList<String>();
		lines.add("x");
		lines.add("move 5 %REG1");
		lines.add("laco:");
		lines.add("inc %REG1");
		lines.add("jn laco");
		lines.add("move %REG1 x");
		ass.setLines(lines);

		ass.parse();

		// x e variavel, laco: e label, o resto sao comandos
		assertEquals("[9, 5, %REG1, 10, %REG1, 12, &laco, 7, %REG1, &x]", ass.getObjProgram().toString());
		assertEquals("[x]", ass.getVariables().toString());
		assertEquals("[laco]", ass.getLabels().toString());
		// o label laco aponta para a posicao 3 (o move ocupa as posicoes 0, 1 e 2)
		assertEquals(1, ass.getLabelsAddresses().size());
		assertEquals(3, (int) ass.getLabelsAddresses().get(0));
	}

	@Test
	public void testReplaceRegisters() {
		Assembler ass = new Assembler();
		ArrayList<String> lines = new ArrayList<String>();
		lines.add("%REG0");
		lines.add("%REG1");
		lines.add("%REG2");
		lines.add("%REG3");
		lines.add("7"); // linha que nao e registrador nao muda
		ass.setExecProgram(lines);

		ass.replaceRegisters();

		// o id e a posicao do registrador na registersList
		assertEquals("0", ass.getExecProgram().get(0));
		assertEquals("1", ass.getExecProgram().get(1));
		assertEquals("2", ass.getExecProgram().get(2));
		assertEquals("3", ass.getExecProgram().get(3));
		assertEquals("7", ass.getExecProgram().get(4));
	}

	@Test
	public void testMakeExecutable() throws IOException {
		Assembler ass = new Assembler();
		ArrayList<String> lines = new ArrayList<String>();
		lines.add("x");
		lines.add("y");
		lines.add("move 5 %REG1");
		lines.add("laco:");
		lines.add("inc %REG1");
		lines.add("jn laco");
		lines.add("move %REG1 x");
		lines.add("move %REG1 y");
		ass.setLines(lines);
		ass.parse();

		String nomeBase = new File(pastaTemporaria.getRoot(), "testeB3").getPath();
		ass.makeExecutable(nomeBase);

		// le o arquivo gerado
		ArrayList<String> gerado = new ArrayList<String>();
		BufferedReader br = new BufferedReader(new FileReader(nomeBase + ".dxf"));
		String linha;
		while ((linha = br.readLine()) != null) {
			gerado.add(linha);
		}
		br.close();

		// move 5 %REG1 -> 9 5 1 (posicoes 0 a 2)
		// laco: posicao 3; inc %REG1 -> 10 1 (posicoes 3 e 4)
		// jn laco -> 12 3 (posicoes 5 e 6)
		// move %REG1 x -> 7 1 127 (x e a primeira variavel: ultima posicao da memoria)
		// move %REG1 y -> 7 1 126 (y e a segunda: uma posicao antes)
		// -1 marca o fim do programa
		// O cabeçalho guarda o topo inicial da pilha, abaixo das variáveis 127 e 126.
		assertEquals("[125, 9, 5, 1, 10, 1, 12, 3, 7, 1, 127, 7, 1, 126, -1]", gerado.toString());
	}

	@Test
	public void testMakeExecutableComJeqECallRet() throws IOException {
		Assembler ass = new Assembler();
		ArrayList<String> lines = new ArrayList<String>();
		lines.add("call funcao");
		lines.add("jmp fim");
		lines.add("funcao:");
		lines.add("jeq %REG0 %REG1 volta");
		lines.add("volta:");
		lines.add("ret");
		lines.add("fim:");
		ass.setLines(lines);
		ass.parse();

		String nomeBase = new File(pastaTemporaria.getRoot(), "testeB3b").getPath();
		ass.makeExecutable(nomeBase);

		ArrayList<String> gerado = new ArrayList<String>();
		BufferedReader br = new BufferedReader(new FileReader(nomeBase + ".dxf"));
		String linha;
		while ((linha = br.readLine()) != null) {
			gerado.add(linha);
		}
		br.close();

		// call funcao -> 16 4 (posicoes 0 e 1)
		// jmp fim -> 11 9 (posicoes 2 e 3)
		// funcao: posicao 4; jeq %REG0 %REG1 volta -> 14 0 1 8 (posicoes 4 a 7)
		// volta: posicao 8; ret -> 17 (posicao 8)
		// fim: posicao 9 (onde fica o -1 final)
		// Sem variáveis, a posição 127 está disponível para a pilha.
		assertEquals("[127, 16, 4, 11, 9, 14, 0, 1, 8, 17, -1]", gerado.toString());
	}
}
