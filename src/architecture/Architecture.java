package architecture;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;

import components.Bus;
import components.Demux;
import components.Memory;
import components.Register;
import components.Ula;

public class Architecture {

	private boolean simulation; // this boolean indicates if the execution is done in simulation mode.
								// simulation mode shows the components' status after each instruction

	private boolean halt;
	private Bus extbus1;
	private Bus intbus1;
	private Bus intbus2;
	private Memory memory;
	private Memory statusMemory;
	private int memorySize;
	private Register PC;
	private Register IR;
	private Register RPG;
	private Register RPG1;
	private Register RPG2;
	private Register RPG3;
	private Register StkTOP;
	private Register StkBOT;
	private Register Flags;
	private Ula ula;
	private Demux demux; // only for multiple register purposes

	private ArrayList<String> commandsList;
	private ArrayList<Register> registersList;

	/**
	 * Instanciates all components in this architecture
	 */
	private void componentsInstances() {
		// don't forget the instantiation order
		// buses -> registers -> ula -> memory
		extbus1 = new Bus();
		intbus1 = new Bus();
		intbus2 = new Bus();
		PC = new Register("PC", extbus1, intbus1);
		IR = new Register("IR", extbus1, null);
		RPG = new Register("REG0", extbus1, intbus1);
		RPG1 = new Register("REG1", extbus1, intbus1);
		RPG2 = new Register("REG2", extbus1, intbus1);
		RPG3 = new Register("REG3", extbus1, intbus1);
		Flags = new Register(2, null);
		StkTOP = new Register("StkTOP", null, intbus2);
		StkBOT = new Register("StkBOT", null, intbus2);
		fillRegistersList();
		ula = new Ula(intbus1, intbus2);
		statusMemory = new Memory(2, extbus1);
		memorySize = 128;
		memory = new Memory(memorySize, extbus1);
		demux = new Demux(); // this bus is used only for multiple register operations

		fillCommandsList();
	}

	/**
	 * This method fills the registers list inserting into them all the registers we
	 * have.
	 * IMPORTANT!
	 * The first register to be inserted must be the default RPG
	 */
	private void fillRegistersList() {
		registersList = new ArrayList<Register>();
		registersList.add(RPG);
		registersList.add(RPG1);
		registersList.add(RPG2);
		registersList.add(RPG3);
		registersList.add(PC);
		registersList.add(IR);
		registersList.add(StkTOP);
		registersList.add(StkBOT);
		registersList.add(Flags);
	}

	/**
	 * Constructor that instanciates all components according the architecture
	 * diagram
	 */
	public Architecture() {
		componentsInstances();

		// by default, the execution method is never simulation mode
		simulation = false;
	}

	public Architecture(boolean sim) {
		componentsInstances();

		// in this constructor we can set the simoualtion mode on or off
		simulation = sim;
	}

	// getters

	protected Bus getExtbus1() {
		return extbus1;
	}

	protected Bus getIntbus1() {
		return intbus1;
	}

	protected Bus getIntbus2() {
		return intbus2;
	}

	protected Memory getMemory() {
		return memory;
	}

	protected Register getPC() {
		return PC;
	}

	protected Register getIR() {
		return IR;
	}

	protected Register getRPG() {
		return RPG;
	}

	protected Register getRPG1() {
		return RPG1;
	}

	protected Register getRPG2() {
		return RPG2;
	}

	protected Register getRPG3() {
		return RPG3;
	}

	protected Register getStkTOP() {
		return StkTOP;
	}

	protected Register getStkBOT() {
		return StkBOT;
	}

	protected Register getFlags() {
		return Flags;
	}

	protected Ula getUla() {
		return ula;
	}

	public ArrayList<String> getCommandsList() {
		return commandsList;
	}

	// all the microprograms must be impemented here
	// the instructions table is
	/*
	 *
	 * add addr (rpg <- rpg + addr)
	 * sub addr (rpg <- rpg - addr)
	 * jmp addr (pc <- addr)
	 * jz addr (se bitZero pc <- addr)
	 * jn addr (se bitneg pc <- addr)
	 * read addr (rpg <- addr)
	 * store addr (addr <- rpg)
	 * ldi x (rpg <- x. x must be an integer)
	 * inc (rpg++)
	 * move regA regB (regA <- regB)
	 */

	/**
	 * This method fills the commands list arraylist with all commands used in this
	 * architecture
	 */
	protected void fillCommandsList() {
		commandsList = new ArrayList<String>();
		commandsList.add("addRegReg"); // 0
		commandsList.add("addMemReg"); // 1
		commandsList.add("addRegMem"); // 2
		commandsList.add("subRegReg"); // 3
		commandsList.add("subMemReg"); // 4
		commandsList.add("subImmReg"); // 5
		commandsList.add("moveMemReg"); // 6
		commandsList.add("moveRegMem"); // 7
		commandsList.add("moveRegReg"); // 8
		commandsList.add("moveImmReg"); // 9
		commandsList.add("inc"); // 10
		commandsList.add("jmp"); // 11
		commandsList.add("jn"); // 12
		commandsList.add("jnz"); // 13
		commandsList.add("jeq"); // 14
		commandsList.add("jlw"); // 15
		commandsList.add("call"); // 16
		commandsList.add("ret"); // 17
	}

	/**
	 * This method is used after some ULA operations, setting the flags bits
	 * according the result.
	 * 
	 * @param result is the result of the operation
	 *               NOT TESTED!!!!!!!
	 */
	private void setStatusFlags(int result) {
		Flags.setBit(0, 0);
		Flags.setBit(1, 0);
		if (result == 0) { // bit 0 in flags must be 1 in this case
			Flags.setBit(0, 1);
		}
		if (result < 0) { // bit 1 in flags must be 1 in this case
			Flags.setBit(1, 1);
		}
	}

	/**
	 * This method implements the microprogram for
	 * ADD address
	 * In the machine language this command number is 0, and the address is in the
	 * position next to him
	 * 
	 * where address is a valid position in this memory architecture
	 * The method reads the value from memory (position address) and
	 * performs an add with this value and that one stored in the RPG (the first
	 * register in the register list).
	 * The final result must be in RPG (the first register in the register list).
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.store() now pc points to the parameter
	 * 6. rpg -> intbus1 //rpg.read() the current rpg value must go to the ula
	 * 7. ula <- intbus1 //ula.store()
	 * 8. pc -> extbus (pc.read())
	 * 9. memory reads from extbus //this forces memory to write the data position
	 * in the extbus
	 * 10. memory reads from extbus //this forces memory to write the data value in
	 * the extbus
	 * 11. rpg <- extbus (rpg.store())
	 * 12. rpg -> intbus1 (rpg.read())
	 * 13. ula <- intbus1 //ula.store()
	 * 14. Flags <- zero //the status flags are reset
	 * 15. ula adds
	 * 16. ula -> intbus1 //ula.read()
	 * 17. ChangeFlags //informations about flags are set according the result
	 * 18. rpg <- intbus1 //rpg.store() - the add is complete.
	 * 19. pc -> intbus2 //pc.read() now pc must point the next instruction address
	 * 20. ula <- intbus2 //ula.store()
	 * 21. ula incs
	 * 22. ula -> intbus2 //ula.read()
	 * 23. pc <- intbus2 //pc.store()
	 * end
	 * 
	 * @param address
	 */

	public void addRegReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC points to first REG
		PC.read();
		memory.read(); // id do primeiro registrador no extbus
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(0); // valor do primeiro registrador na ULA (0)
		PC.internalRead(); // Avança PC dnv
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC points to the second REG
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1); // valor do segundo registrador na ULA (1)
		ula.add();
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore(); // RegB <- RegA + RegB (demux ainda aponta para o segundo)
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
	}

	public void addMemReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter address
		
		PC.read();
		memory.read();
		statusMemory.storeIn0(); // guarda o endereço de memória
		PC.internalRead(); // avança pc dnv
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter RPG
		PC.read();
		memory.read();
		demux.setValue(extbus1.get()); // escolhe o registrador
		registersInternalRead();
		ula.store(0); // valor antigo do registrador vai para a ULA (0)
		extbus1.put(0);
		statusMemory.read(); // recupera o endereço guardado
		memory.read(); // troca o endereço pelo valor da memória
		registersStore(); // registrador recebe o valor da memória
		registersInternalRead();
		ula.store(1);
		ula.add();
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore(); // now the add is complete
		
		PC.internalRead(); // we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the next instruction. We go back to the FETCH status.
	}

	public void addRegMem() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter address
		
		PC.read();
    	memory.read(); 
		demux.setValue(extbus1.get()); // escolhe o registrador
		registersInternalRead();
		ula.store(0); // valor antigo do registrador vai para a ULA (0)
		PC.internalRead(); //avançar PC
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the second parameter address
		PC.read(); // pc ->extBus
		memory.read();
		memory.read();
		registersStore(); //extBus->rpgA
		registersInternalRead(); // rpgA->intBus1
		ula.store(1);
		ula.add();
		ula.read(1); //ula->intBus1
		setStatusFlags(intbus1.get());
		registersInternalStore(); //intbus1->rpg0
		PC.read(); //pc->extBus
 		memory.read();                 
		memory.store(); //posição da memoria
		registersRead();
		memory.store();  

		ula.read(0);
    	registersInternalStore();
		PC.internalRead(); //pc->intBus1
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the second parameter address
		
	}

	/**
	 * This method implements the microprogram for
	 * SUB address
	 * In the machine language this command number is 1, and the address is in the
	 * position next to him
	 * 
	 * where address is a valid position in this memory architecture
	 * The method reads the value from memory (position address) and
	 * performs an SUB with this value and that one stored in the rpg (the first
	 * register in the register list).
	 * The final result must be in RPG (the first register in the register list).
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.store() now pc points to the parameter
	 * 6. rpg -> intbus1 //rpg.read() the current rpg value must go to the ula
	 * 7. ula <- intbus1 //ula.store()
	 * 8. pc -> extbus (pc.read())
	 * 9. memory reads from extbus //this forces memory to write the data position
	 * in the extbus
	 * 10. memory reads from extbus //this forces memory to write the data value in
	 * the extbus
	 * 11. rpg <- extbus (rpg.store())
	 * 12. rpg -> intbus1 (rpg.read())
	 * 13. ula <- intbus1 //ula.store()
	 * 14. Flags <- zero //the status flags are reset
	 * 15. ula subs
	 * 16. ula -> intbus1 //ula.read()
	 * 17. ChangeFlags //informations about flags are set according the result
	 * 18. rpg <- intbus1 //rpg.store() - the add is complete.
	 * 19. pc -> intbus2 //pc.read() now pc must point the next instruction address
	 * 20. ula <- intbus2 //ula.store()
	 * 21. ula incs
	 * 22. ula -> intbus2 //ula.read()
	 * 23. pc <- intbus2 //pc.store()
	 * end
	 * 
	 * @param address
	 */

	public void subRegReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC points to first REG
		PC.read();
		memory.read(); // id do primeiro registrador no extbus
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(0); // valor do primeiro registrador na ULA (0)
		PC.internalRead(); // Avança PC dnv
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC points to the second REG
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1); // valor do segundo registrador na ULA (1)
		ula.sub();
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore(); // RegB <- RegA + RegB (demux ainda aponta para o segundo)
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
	}

	public void subMemReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter address
		PC.read();
		memory.read();
		statusMemory.storeIn0(); // guarda o endereço de memória
		PC.internalRead(); // avança pc dnv
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter RPG
		PC.read();
		memory.read();
		demux.setValue(extbus1.get()); // escolhe o registrador
		registersInternalRead();
		ula.store(1); // valor antigo do registrador vai para a ULA (1)
		extbus1.put(0);
		statusMemory.read(); // recupera o endereço guardado
		memory.read(); // troca o endereço pelo valor da memória
		registersStore(); // registrador recebe o valor da memória
		registersInternalRead();
		ula.store(0);
		ula.sub();
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore(); // now the sub is complete
		PC.internalRead(); // we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the next instruction. We go back to the FETCH status.
	}

	public void subImmReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter address
		PC.read();
		memory.read();
		statusMemory.storeIn0(); // Preserva o imediato enquanto o PC busca o registrador.
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //pc e intBus apontam para o 2 parametro
		PC.read();
		memory.read();          
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1);
		extbus1.put(0);
		statusMemory.read();
		registersStore();
		registersInternalRead();
		ula.store(0);
		ula.sub();
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore(); //guarda o resultado no regA
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //pc apontapara prox instrução

	}

	/**
	 * This method implements the microprogram for
	 * read address
	 * In the machine language this command number is 5, and the address is in the
	 * position next to him
	 * 
	 * where address is a valid position in this memory architecture
	 * The method reads the value from memory (position address) and
	 * inserts it into the RPG register (the first register in the register list)
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.store() now pc points to the parameter
	 * 6. pc -> extbus //(pc.read())the address where is the position to be read is
	 * now in the external bus
	 * 7. memory reads from extbus //this forces memory to write the address in the
	 * extbus
	 * 8. memory reads from extbus //this forces memory to write the stored data in
	 * the extbus
	 * 9. RPG <- extbus //the data is read
	 * 10. pc -> intbus2 //pc.read() now pc must point the next instruction address
	 * 11. ula <- intbus2 //ula.store()
	 * 12. ula incs
	 * 13. ula -> intbus2 //ula.read()
	 * 14. pc <- intbus2 //pc.store()
	 * end
	 * 
	 * @param address
	 */

	public void moveMemReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter address

		PC.read();
		memory.read();
		statusMemory.storeIn0(); // guarda o endereço de memória
		PC.internalRead(); // avança pc dnv
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter RPG
		PC.read();
		memory.read();
		demux.setValue(extbus1.get()); // escolhe o registrador
		extbus1.put(0);
		statusMemory.read(); // recupera o endereço guardado
		memory.read(); // troca o endereço pelo valor da memória
		registersStore(); // registrador recebe o valor da memória
		
		PC.internalRead(); // we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the next instruction. We go back to the FETCH status.
	}

	/**
	 * This method implements the microprogram for
	 * store address
	 * In the machine language this command number is 6, and the address is in the
	 * position next to him
	 * 
	 * where address is a valid position in this memory architecture
	 * The method reads the value from RPG (the first register in the register list)
	 * and
	 * inserts it into the memory (position address)
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.store() now pc points to the parameter
	 * 6. pc -> extbus //(pc.read())the parameter address is the external bus
	 * 7. memory reads // memory reads the data in the parameter address.
	 * // this data is the address where the RPG value must be stores
	 * 8. memory stores //memory reads the address and wait for the value
	 * 9. RPG -> Externalbus //RPG.read()
	 * 10. memory stores //memory receives the value and stores it
	 * 11. pc -> intbus2 //pc.read() now pc must point the next instruction address
	 * 12. ula <- intbus2 //ula.store()
	 * 13. ula incs
	 * 14. ula -> intbus2 //ula.read()
	 * 15. pc <- intbus2 //pc.store()
	 * end
	 * 
	 * @param address
	 */

	public void moveRegMem() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // pc aponta para o reg
		PC.read();
		memory.read(); 
		demux.setValue(extbus1.get());
		ula.inc();
		ula.read(1);
		PC.internalStore(); // agora pc aponta para mem
		PC.read(); 

		memory.read(); // the parameter address (pointing to the addres where data must be stored
						// is now in externalbus1
		memory.store(); // the address is in the memory. Now we must to send the data
		registersRead();
		memory.store(); // the data is now stored
		
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the next instruction. We go back to the FETCH status.
	}

	/**
	 * This method implements the microprogram for
	 * move <reg1> <reg2>
	 * In the machine language this command number is 9
	 * 
	 * The method reads the two register ids (<reg1> and <reg2>) from the memory, in
	 * positions just after the command, and
	 * copies the value from the <reg1> register to the <reg2> register
	 * 
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.store() now pc points to the first parameter
	 * 6. pc -> extbus //(pc.read())the address where is the position to be read is
	 * now in the external bus
	 * 7. memory reads from extbus //this forces memory to write the parameter
	 * (first regID) in the extbus
	 * 8. pc -> intbus2 //pc.read() //getting the second parameter
	 * 9. ula <- intbus2 //ula.store()
	 * 10. ula incs
	 * 11. ula -> intbus2 //ula.read()
	 * 12. pc <- intbus2 //pc.store() now pc points to the second parameter
	 * 13. demux <- extbus //now the register to be operated is selected
	 * 14. registers -> intbus1 //this performs the internal reading of the selected
	 * register
	 * 15. PC -> extbus (pc.read())the address where is the position to be read is
	 * now in the external bus
	 * 16. memory reads from extbus //this forces memory to write the parameter
	 * (second regID) in the extbus
	 * 17. demux <- extbus //now the register to be operated is selected
	 * 18. registers <- intbus1 //thid rerforms the external reading of the register
	 * identified in the extbus
	 * 19. 10. pc -> intbus2 //pc.read() now pc must point the next instruction
	 * address
	 * 20. ula <- intbus2 //ula.store()
	 * 21. ula incs
	 * 22. ula -> intbus2 //ula.read()
	 * 23. pc <- intbus2 //pc.store()
	 * 
	 */

	public void moveRegReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter REG1
		PC.read();
		memory.read(); // the first register id is now in the external bus.
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter REG2
		demux.setValue(extbus1.get()); // points to the correct register
		registersInternalRead(); // starts the read from the register identified into demux bus
		PC.read();
		memory.read(); // the second register id is now in the external bus.
		demux.setValue(extbus1.get());// points to the correct register
		registersInternalStore(); // performs an internal store for the register identified into demux bus
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter address
	}

	/**
	 * This method implements the microprogram for
	 * ldi immediate
	 * In the machine language this command number is 7, and the immediate value
	 * is in the position next to him
	 * 
	 * The method moves the value (parameter) into the internalbus1 and the RPG
	 * (the first register in the register list) consumes it
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.store() now pc points to the parameter
	 * 6. pc -> extbus //(pc.read())the address where is the position to be read is
	 * now in the external bus
	 * 7. memory reads from extbus //this forces memory to write the stored data in
	 * the extbus
	 * 8. RPG <- extbus //rpg.store()
	 * 9. 10. pc -> intbus2 //pc.read() now pc must point the next instruction
	 * address
	 * 10. ula <- intbus2 //ula.store()
	 * 11. ula incs
	 * 12. ula -> intbus2 //ula.read()
	 * 13. pc <- intbus2 //pc.store()
	 * end
	 * 
	 * @param address
	 */
	public void moveImmReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter IMM

		PC.read();
		statusMemory.storeIn0(); // guarda o IMM de memória
		PC.internalRead(); // avança pc dnv
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter RPG
		PC.read();
		memory.read();
		demux.setValue(extbus1.get()); // escolhe o registrador
		extbus1.put(0);
		statusMemory.read(); // recupera o endereço guardado
		memory.read(); // troca o endereço pelo valor da memória
		registersStore(); // registrador recebe o valor da memória
		
		PC.internalRead(); // we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the next instruction. We go back to the FETCH status.
	}

	/**
	 * This method implements the microprogram for
	 * inc
	 * In the machine language this command number is 8
	 * 
	 * The method moves the value in rpg (the first register in the register list)
	 * into the ula and performs an inc method
	 * -> inc works just like add rpg (the first register in the register list)
	 * with the mumber 1 stored into the memory
	 * -> however, inc consumes lower amount of cycles
	 * 
	 * The logic is
	 * 
	 * 1. rpg -> intbus1 //rpg.read()
	 * 2. ula <- intbus1 //ula.store()
	 * 3. Flags <- zero //the status flags are reset
	 * 4. ula incs
	 * 5. ula -> intbus1 //ula.read()
	 * 6. ChangeFlags //informations about flags are set according the result
	 * 7. rpg <- intbus1 //rpg.store()
	 * 8. pc -> intbus2 //pc.read() now pc must point the next instruction address
	 * 9. ula <- intbus2 //ula.store()
	 * 10. ula incs
	 * 11. ula -> intbus2 //ula.read()
	 * 12. pc <- intbus2 //pc.store()
	 * end
	 * 
	 * @param address
	 */
	public void inc() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore();
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();// now PC points to the next instruction. We go back to the FETCH status.
	}

	/**
	 * This method implements the microprogram for
	 * JMP address
	 * In the machine language this command number is 2, and the address is in the
	 * position next to him
	 * 
	 * where address is a valid position in this memory architecture (where the PC
	 * is redirecto to)
	 * The method reads the value from memory (position address) and
	 * inserts it into the PC register.
	 * So, the program is deviated
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.store() now pc points to the parameter
	 * 6. pc -> extbus //pc.read()
	 * 7. memory reads from extbus //this forces memory to write the data position
	 * in the extbus
	 * 8. pc <- extbus //pc.store() //pc was pointing to another part of the memory
	 * end
	 * 
	 * @param address
	 */

	public void jmp() {
		//CONFERIR
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // now PC points to the parameter address
		PC.read();
		memory.read();
		PC.store();
	}

	/**
	 * This method implements the microprogram for
	 * jn address
	 * In the machine language this command number is 4, and the address is in the
	 * position next to him
	 * 
	 * where address is a valid position in this memory architecture (where
	 * the PC is redirected to, but only in the case the NEGATIVE bit in Flags is 1)
	 * The method reads the value from memory (position address) and
	 * inserts it into the PC register if the NEG bit in Flags register is setted.
	 * So, the program is deviated conditionally
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.internalstore() now pc points to the parameter
	 * 6. pc -> extbus1 //pc.read() now the parameter address is in the extbus1
	 * 7. Memory -> extbus1 //memory.read() the address (if jn) is in external bus 1
	 * 8. statusMemory(1)<- extbus1 // statusMemory.storeIn1()
	 * 9. ula incs
	 * 10. ula -> intbus2 //ula.read()
	 * 11. PC <- intbus2 // PC.internalStore() PC is now pointing to next
	 * instruction
	 * 12. PC -> extbus1 // PC.read() the next instruction address is in the extbus
	 * 13. statusMemory(0)<- extbus1 // statusMemory.storeIn0()
	 * 14. Flags(bitNEGATIVE) -> extbus1 //the NEGATIVE bit is in the external bus
	 * 15. statusMemory <- extbus // the status memory returns the correct address
	 * according the ZERO bit
	 * 16. PC <- extbus1 // PC stores the new address where the program is
	 * redirected to
	 * end
	 * 
	 * @param address
	 */
	public void jn() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();// now PC points to the parameter address

		PC.read();
		memory.read();// now the parameter value (address of the jz) is in the external bus
		statusMemory.storeIn1(); // the address is in position 1 of the status memory
		ula.inc();
		ula.read(1);
		PC.internalStore();// now PC points to the next instruction
		PC.read();// now the bus has the next istruction address
		statusMemory.storeIn0(); // the address is in the position 0 of the status memory
		
		extbus1.put(Flags.getBit(1)); 
		statusMemory.read(); // gets the correct address (next instruction or parameter address)
		PC.store(); // stores into PC
	}

	/**
	 * This method implements the microprogram for
	 * JZ address
	 * In the machine language this command number is 3, and the address is in the
	 * position next to him
	 * 
	 * where address is a valid position in this memory architecture (where
	 * the PC is redirected to, but only in the case the ZERO bit in Flags is 1)
	 * The method reads the value from memory (position address) and
	 * inserts it into the PC register if the ZERO bit in Flags register is setted.
	 * So, the program is deviated conditionally
	 * The logic is
	 * 1. pc -> intbus2 //pc.read()
	 * 2. ula <- intbus2 //ula.store()
	 * 3. ula incs
	 * 4. ula -> intbus2 //ula.read()
	 * 5. pc <- intbus2 //pc.internalstore() now pc points to the parameter
	 * 6. pc -> extbus1 //pc.read() now the parameter address is in the extbus1
	 * 7. Memory -> extbus1 //memory.read() the address (if jn) is in external bus 1
	 * 8. statusMemory(1)<- extbus1 // statusMemory.storeIn1()
	 * 9. ula incs
	 * 10. ula -> intbus2 //ula.read()
	 * 11. PC <- intbus2 // PC.internalStore() PC is now pointing to next
	 * instruction
	 * 12. PC -> extbus1 // PC.read() the next instruction address is in the extbus
	 * 13. statusMemory(0)<- extbus1 // statusMemory.storeIn0()
	 * 14. Flags(bitZero) -> extbus1 //the ZERO bit is in the external bus
	 * 15. statusMemory <- extbus // the status memory returns the correct address
	 * according the ZERO bit
	 * 16. PC <- extbus1 // PC stores the new address where the program is
	 * redirected to
	 * end
	 * 
	 * @param address
	 */

	public void jnz() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();// now PC points to the parameter address

		PC.read();
		memory.read();
		statusMemory.storeIn0(); // Z = 0: destino do salto.
		ula.inc();
		ula.read(1);
		PC.internalStore();// now PC points to the next instruction
		PC.read();// now the bus has the next istruction address
		statusMemory.storeIn1(); // Z = 1: próxima instrução.
		
		extbus1.put(Flags.getBit(0)); // the ZERO bit is in the external bus
		statusMemory.read(); // gets the correct address (next instruction or parameter address)
		PC.store(); // stores into PC
	}

	public void jeq() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para o 1º operando (id do RegA)

		PC.read();
		memory.read(); // id do RegA no extbus
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(0); // valor do RegA fica na ULA (0)

		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para o 2º operando (id do RegB)

		PC.read();
		memory.read(); // id do RegB no extbus
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1); // valor do RegB fica na ULA (1)

		ula.sub(); // ULA (1) = RegA - RegB
		ula.read(1);
		setStatusFlags(intbus1.get()); // flag zero = 1 quando RegA = RegB

		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para o 3º operando (endereço de destino)

		PC.read();
		memory.read(); // endereço de destino no extbus
		statusMemory.storeIn1(); // célula 1 = destino

		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para a próxima instrução

		PC.read(); // endereço da próxima instrução no extbus
		statusMemory.storeIn0(); // célula 0 = próxima instrução

		extbus1.put(Flags.getBit(0)); // o bit da flag (0 ou 1) vira o endereço da statusMemory
		statusMemory.read(); // devolve o destino (se 1) ou a próxima instrução (se 0)
		PC.store();

	}

	public void jlw() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para o 1º operando (id do RegA)

		PC.read();
		memory.read(); // id do RegA no extbus
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(0); // valor do RegA fica na ULA (0)

		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para o 2º operando (id do RegB)

		PC.read();
		memory.read(); // id do RegB no extbus
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1); // valor do RegB fica na ULA (1)

		ula.sub(); // ULA (1) = RegA - RegB
		ula.read(1);
		setStatusFlags(intbus1.get()); // flag zero = 1 quando RegA = RegB

		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para o 3º operando (endereço de destino)

		PC.read();
		memory.read(); // endereço de destino no extbus
		statusMemory.storeIn1(); // célula 1 = destino

		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); // PC aponta para a próxima instrução

		PC.read(); // endereço da próxima instrução no extbus
		statusMemory.storeIn0(); // célula 0 = próxima instrução

		extbus1.put(Flags.getBit(1)); // o bit da flag (0 ou 1) vira o endereço da statusMemory
		statusMemory.read(); // devolve o destino (se 1) ou a próxima instrução (se 0)
		PC.store();

	}


	//call <mem>            || PC <- mem ((desvio incondicional) mas, 
	// antes de desviar,empilha o endereço de retorno 
	// (endereço da instrução imediatamente posterior ao call 
	// (push(PC++) )

	public void call() {
		// Avança o PC até o parâmetro que contém o destino do call.
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();             // PC = P+1

		// Preserva RPG0 em ULA(0) antes de usá-lo como ponte.
		demux.setValue(0);
		registersInternalRead();        // RPG0 → intbus1
		ula.store(0);                   // ULA(0) = RPG0 original

		// Envia o endereço de StkTOP à memória.
		StkTOP.internalRead();          // StkTOP → intbus2
		ula.internalStore(1);           // intbus2 → ULA(1)
		ula.read(1);                    // ULA(1) → intbus1
		registersInternalStore();       // intbus1 → RPG0
		registersRead();                // RPG0 → extbus1
		memory.store();                 // Guarda o endereço de escrita

		// Empilha o endereço de retorno P+2.
		PC.internalRead();              // P+1 → intbus1
		ula.store(1);
		ula.inc();                      // ULA(1) = P+2
		ula.read(1);
		registersInternalStore();       // RPG0 = P+2
		registersRead();                // P+2 → extbus1
		memory.store();                 // Mem[StkTOP] = P+2

		// Restaura RPG0 antes de reutilizar ULA(0).
		ula.read(0);
		registersInternalStore();

		// Decrementa StkTOP.
		StkTOP.internalRead();
		ula.internalStore(0);           // ULA(0) = StkTOP
		ula.internalStore(1);           // ULA(1) = StkTOP
		ula.inc();                      // ULA(1) = StkTOP + 1
		ula.sub();                      // ULA(1) = StkTOP - (StkTOP + 1) = -1
		ula.add();                      // ULA(1) = StkTOP - 1
		ula.internalRead(1);            // ULA(1) → intbus2
		StkTOP.internalStore();         // StkTOP recebe o novo valor

		// O PC ainda aponta para P+1. Busca o destino e realiza o desvio.
		PC.read();
		memory.read();                  // extbus1 = Mem[P+1]
		PC.store();                     // PC = destino do call

	}

	public void ret() {
		// 1. Salva as flags da última instrução.
		extbus1.put(Flags.getBit(0));
		statusMemory.storeIn0();
		extbus1.put(Flags.getBit(1));
		statusMemory.storeIn1();

		// 2. Compara StkBOT com StkTOP. Zero = 1 indica pilha vazia.
		StkBOT.internalRead();
		ula.internalStore(0);
		StkTOP.internalRead();
		ula.internalStore(1);
		ula.sub();
		ula.read(1);
		setStatusFlags(intbus1.get());

		// Guarda o RPG0 original em ULA(0) e o indicador em RPG0.
		demux.setValue(0);
		registersInternalRead();
		ula.store(0);
		extbus1.put(Flags.getBit(0));
		registersStore();

		// Restaura as flags. O indicador continua disponível em RPG0.
		extbus1.put(0);
		statusMemory.read();
		Flags.setBit(0, extbus1.get());
		extbus1.put(1);
		statusMemory.read();
		Flags.setBit(1, extbus1.get());

		// 3. Prepara os dois endereços possíveis para a leitura.
		PC.read();
		statusMemory.storeIn1();    // Pilha vazia: endereço do próprio RET.

		StkTOP.internalRead();
		ula.internalStore(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();         // Usa PC como ponte para extbus1.
		PC.read();
		statusMemory.storeIn0();    // Pilha com retorno: StkTOP + 1.

		registersRead();            // RPG0 coloca o indicador em extbus1.
		statusMemory.read();        // Seleciona o endereço antes da leitura.
		memory.read();
		statusMemory.storeIn0();    // Guarda o valor lido como candidato ao PC.

		// 4. A posição 1 ainda contém P. Calcula P+1 para a pilha vazia.
		extbus1.put(1);
		statusMemory.read();
		PC.store();
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
		PC.read();
		statusMemory.storeIn1();

		registersRead();
		statusMemory.read();        // 0: retorno salvo. 1: P+1.
		PC.store();

		// 5. Calcula StkTOP = StkTOP - indicador + 1.
		registersInternalRead();
		ula.store(1);               // ULA(1) = indicador.
		ula.read(0);
		registersInternalStore();   // Restaura RPG0 antes de reutilizar ULA(0).

		StkTOP.internalRead();
		ula.internalStore(0);
		ula.sub();
		ula.inc();
		ula.internalRead(1);
		StkTOP.internalStore();
	}

	public ArrayList<Register> getRegistersList() {
		return registersList;
	}

	/**
	 * This method performs an (external) read from a register into the register
	 * list.
	 * The register id must be in the demux bus
	 */
	private void registersRead() {
		registersList.get(demux.getValue()).read();
	}

	/**
	 * This method performs an (internal) read from a register into the register
	 * list.
	 * The register id must be in the demux bus
	 */
	private void registersInternalRead() {
		registersList.get(demux.getValue()).internalRead();
		;
	}

	/**
	 * This method performs an (external) store toa register into the register list.
	 * The register id must be in the demux bus
	 */
	private void registersStore() {
		registersList.get(demux.getValue()).store();
	}

	/**
	 * This method performs an (internal) store toa register into the register list.
	 * The register id must be in the demux bus
	 */
	private void registersInternalStore() {
		registersList.get(demux.getValue()).internalStore();
		;
	}

	public void inicializaPilha(BufferedReader br) throws IOException {
		String linha = br.readLine();
		if (linha != null) {
			extbus1.put(Integer.parseInt(linha));
			PC.store();
			PC.internalRead();
			ula.store(1);
			ula.internalRead(1);

			StkBOT.internalStore();
			StkTOP.internalStore();
			extbus1.put(0);
    		PC.store();
		}

	}

	/**
	 * This method reads an entire file in machine code and
	 * stores it into the memory
	 * NOT TESTED
	 * 
	 * @param filename
	 * @throws IOException
	 */
	public void readExec(String filename) throws IOException {
		BufferedReader br = new BufferedReader(new FileReader(filename + ".dxf"));
		String linha;

		inicializaPilha(br);

		int i = 0;
		while ((linha = br.readLine()) != null) {
			extbus1.put(i);
			memory.store();
			extbus1.put(Integer.parseInt(linha));
			memory.store();
			i++;
		}
		br.close();
	}

	/**
	 * This method executes a program that is stored in the memory
	 */
	public void controlUnitEexec() {
		halt = false;
		while (!halt) {
			fetch();
			decodeExecute();
		}

	}

	/**
	 * This method implements The decode proccess,
	 * that is to find the correct operation do be executed
	 * according the command.
	 * And the execute proccess, that is the execution itself of the command
	 */
	private void decodeExecute() {
		IR.read();
		int command = extbus1.get();
		simulationDecodeExecuteBefore(command);
		switch (command) {
			case 0:
				addRegReg();
				break;
			case 1:
				addMemReg();
				break;
			case 2:
				addRegMem();
				break;
			case 3:
				subRegReg();
				break;
			case 4:
				subMemReg();
				break;
			case 5:
				subImmReg();
				break;
			case 6:
				moveMemReg();
				break;
			case 7:
				moveRegMem();
				break;
			case 8:
				moveRegReg();
				break;
			case 9:
				moveImmReg();
				break;
			case 10:
				inc();
				break;
			case 11:
				jmp();
				break;
			case 12:
				jn();
				break;
			case 13:
				jnz();
				break;
			case 14:
				jeq();
				break;
			case 15:
				jlw();
				break;
			case 16:
				call();
				break;
			case 17:
				ret();
				break;
			default:
				halt = true;
				break;
		}
		if (simulation)
			simulationDecodeExecuteAfter();
	}

	/**
	 * This method is used to show the components status in simulation conditions
	 * NOT TESTED
	 * 
	 * @param command
	 */
	private void simulationDecodeExecuteBefore(int command) {
		System.out.println("----------BEFORE Decode and Execute phases--------------");
		String instruction;
		for (Register r : registersList) {
			System.out.println(r.getRegisterName() + ": " + r.getData());
		}
		if (command != -1)
			instruction = commandsList.get(command);
		else
			instruction = "END";
		System.out.println("Instruction: " + instrucaoCompleta(instruction));
		
	}

	private String instrucaoCompleta(String instrucao) {
		if (instrucao.equals("END") || instrucao.equals("ret")) {
			return instrucao;
		}

		// R = exibir nome do registrador
		// N = exibir número (valor imediato ou endereço)
		String formato;

		if (instrucao.endsWith("RegReg")) {
			formato = "RR";
		} else if (instrucao.endsWith("MemReg") || instrucao.endsWith("ImmReg")) {
			formato = "NR";
		} else if (instrucao.endsWith("RegMem")) {
			formato = "RN";
		} else if (instrucao.equals("jeq") || instrucao.equals("jlw")) {
			formato = "RRN";
		} else if (instrucao.equals("inc")) {
			formato = "R";
		} else {
			formato = "N"; // jmp, jn, jnz e call
		}

		String resultado = instrucao;

		for (int i = 0; i < formato.length(); i++) {
			int valor = memory.getDataList()[PC.getData() + 1 + i];

			if (formato.charAt(i) == 'R') {
				resultado += " %" + registersList.get(valor).getRegisterName();
			} else {
				resultado += " " + valor;
			}
		}

		return resultado;
	}

	/**
	 * This method is used to show the components status in simulation conditions
	 * NOT TESTED
	 */
	private void simulationDecodeExecuteAfter() {
		String instruction;
		System.out.println("-----------AFTER Decode and Execute phases--------------");
		System.out.println("Internal Bus 1: " + intbus1.get());
		System.out.println("Internal Bus 2: " + intbus2.get());
		System.out.println("External Bus 1: " + extbus1.get());
		for (Register r : registersList) {
			System.out.println(r.getRegisterName() + ": " + r.getData());
		}
		Scanner entrada = new Scanner(System.in);
		System.out.println("Press <Enter>");
		String mensagem = entrada.nextLine();
	}

	/**
	 * This method uses PC to find, in the memory,
	 * the command code that must be executed.
	 * This command must be stored in IR
	 * NOT TESTED!
	 */
	private void fetch() {
		PC.read();
		memory.read();
		IR.store();
		simulationFetch();
	}

	/**
	 * This method is used to show the components status in simulation conditions
	 * NOT TESTED!!!!!!!!!
	 */
	private void simulationFetch() {
		if (simulation) {
			System.out.println("-------Fetch Phase------");
			System.out.println("PC: " + PC.getData());
			System.out.println("IR: " + IR.getData());
		}
	}

	/**
	 * This method is used to show in a correct way the operands (if there is any)
	 * of instruction,
	 * when in simulation mode
	 * NOT TESTED!!!!!
	 * 
	 * @param instruction
	 * @return
	 */
	private boolean hasOperands(String instruction) {
		if ("ret".equals(instruction)) // inc is the only one instruction having no operands
			return false;
		else
			return true;
	}

	/**
	 * This method returns the amount of positions allowed in the memory
	 * of this architecture
	 * NOT TESTED!!!!!!!
	 * 
	 * @return
	 */
	public int getMemorySize() {
		return memorySize;
	}

	public static void main(String[] args) throws IOException {
		Architecture arch = new Architecture(true);
		arch.readExec(args[0]);
		arch.controlUnitEexec();
	}

}
