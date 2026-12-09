package assembler;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Array;
import java.util.ArrayList;

import org.hamcrest.core.IsNull;

import components.Register;

import architecture.Architecture;

public class Assembler {
	
	private ArrayList<String> lines;
	private ArrayList<String> objProgram;
	private ArrayList<String> execProgram;
	private Architecture arch;
	private ArrayList<String>commands;	
	private ArrayList<String>labels;
	private ArrayList<Integer> labelsAdresses;
	private ArrayList<String>variables;
	private int inicioPilha;
	
	
	public Assembler() {
		lines = new ArrayList<>();
		labels = new ArrayList<>();
		labelsAdresses = new ArrayList<>();
		variables = new ArrayList<>();
		objProgram = new ArrayList<>();
		execProgram = new ArrayList<>();
		arch = new Architecture();
		commands = arch.getCommandsList();	
	}
	
	//getters
	
	public ArrayList<String> getObjProgram() {
		return objProgram;
	}
	
	/**
	 * These methods getters and set below are used only for TDD purposes
	 * @param lines
	 */
	
	protected ArrayList<String> getLabels() {
		return labels;
	}
	
	protected ArrayList<Integer> getLabelsAddresses() {
		return labelsAdresses;
	}
	
	protected ArrayList<String> getVariables() {
		return variables;
	}
	
	protected ArrayList<String> getExecProgram() {
		return execProgram;
	}
	
	protected void setLines(ArrayList<String> lines) {
		this.lines = lines;
	}	

	protected void setExecProgram(ArrayList<String> lines) {
		this.execProgram = lines;
	}	
	
	
	/*
	 * An assembly program is always in the following template
	 * <variables>
	 * <commands>
	 * Obs.
	 * 		variables names are always started with alphabetical char
	 * 	 	variables names must contains only alphabetical and numerical chars
	 *      variables names never uses any command name
	 * 		names ended with ":" identifies labels i.e. address in the memory
	 * 		Commands are only that ones known in the architecture. No comments allowed
	 * 	
	 * 		The assembly file must have the extention .dsf
	 * 		The executable file must have the extention .dxf 	
	 */
	


	/**
	 * This method reads an entire file in assembly 
	 * @param filename
	 * @throws IOException 
	 */
	public void read(String filename) throws IOException {
		   BufferedReader br = new BufferedReader(new		 
		   FileReader(filename+".dsf"));
		   String linha;
		   while ((linha = br.readLine()) != null) {
			     lines.add(linha);
			}
			br.close();
			
	}
	

	/**
	 * This method scans the strings in lines
	 * generating, for each one, the corresponding machine code
	 * @param lines
	 */
	public void parse() {
		for (String s:lines) {
			String tokens[] = s.split(" ");
			if (findCommandNumber(tokens)>=0) { //the line is a command
				proccessCommand(tokens);
			}
			else { //the line is not a command: so, it can be a variable or a label
				if (tokens[0].endsWith(":")){ //if it ends with : it is a label
					String label = tokens[0].substring(0, tokens[0].length()-1); //removing the last character
					labels.add(label);
					labelsAdresses.add(objProgram.size());
				}
				else //otherwise, it must be a variable
					variables.add(tokens[0]);
			}
		}
		
	}



	/**
	 * This method processes a command, putting it and its parameters (if they have)
	 * into the final array
	 * @param tokens
	 */
	protected void proccessCommand(String[] tokens) {
		String command = tokens[0];
		String parameter ="";
		String parameter2 = "";
		String parameter3 = "";
		int commandNumber = findCommandNumber(tokens);
		if (commandNumber == 0) { // processa addRegReg
			parameter = tokens[1];
			parameter2 = tokens[2]; 
		}
		if (commandNumber == 1) { // processa addMemReg
			parameter = tokens[1];
			parameter = "&"+parameter;		
			parameter2 = tokens[2];
		}
		if (commandNumber == 2) { // processa addRegMem
			parameter = tokens[1];
			parameter2 = tokens[2];
			parameter2 = "&"+parameter2;
		}
		if (commandNumber == 3) { // processa subRegReg
			parameter = tokens[1];
			parameter2 = tokens[2]; 
		}
		if (commandNumber == 4) { // processa subMemReg
			parameter = tokens[1];
			parameter = "&"+parameter;		
			parameter2 = tokens[2];
		}
		if (commandNumber == 5) { // processa subImmReg
			parameter = tokens[1];
			parameter2 = tokens[2];
		}
		if (commandNumber == 6) { // processa moveMemReg
			parameter = tokens[1];
			parameter = "&"+parameter;		
			parameter2 = tokens[2];
		}
		if (commandNumber == 7) { // processa moveRegMem
			parameter = tokens[1];
			parameter2 = tokens[2];
			parameter2 = "&"+parameter2;
		}
		if (commandNumber == 8) { // processa moveRegReg
			parameter = tokens[1];
			parameter2 = tokens[2];
			
		}
		if (commandNumber == 9) { // processa moveImmReg
			parameter = tokens[1];
			parameter2 = tokens[2];
		}
		if (commandNumber == 10) { // processa inc
			parameter = tokens[1];
		}
		if (commandNumber == 11) { // processa jmp
			parameter = tokens[1];
			parameter = "&"+parameter;
		}
		if (commandNumber == 12) { // processa jn
			parameter = tokens[1];
			parameter = "&"+parameter;
		}
		if (commandNumber == 13) { // processa jnz
			parameter = tokens[1];
			parameter = "&"+parameter;
		}
		if (commandNumber == 14) { // processa jeq
			parameter = tokens[1];
			parameter2 = tokens[2];
			parameter3 = tokens[3];
			parameter3 = "&"+parameter3;
		}
		if (commandNumber == 15) { // processa jlw
			parameter = tokens[1];
			parameter2 = tokens[2];
			parameter3 = tokens[3];
			parameter3 = "&"+parameter3;
		}
		if (commandNumber == 16) { // processa call
			parameter = tokens[1];
			parameter = "&"+parameter;
		}
		if (commandNumber == 17) { // processa ret
		}


		objProgram.add(Integer.toString(commandNumber));
		if (!parameter.isEmpty()) {
			objProgram.add(parameter);
		}
		if (!parameter2.isEmpty()) {
			objProgram.add(parameter2);
		}
		if (!parameter3.isEmpty()) {
			objProgram.add(parameter3);
		}
	}
	

	/**
	 * This method uses the tokens to search a command
	 * in the commands list and returns its id.
	 * Some commands (as move) can have multiple formats (reg reg, mem reg, reg mem) and
	 * multiple ids, one for each format.
	 * @param tokens
	 * @return
	 */
	private int findCommandNumber(String[] tokens) {

		int p;
		if(tokens[0].equals("add")){ //the command is a add
			p = processAdd(tokens);
		}
		else if(tokens[0].equals("sub")){ //the command is a sub
			p = processSub(tokens);
		}
		else if (tokens[0].equals("move")){ //the command is a move
			p = proccessMove(tokens);
		}
		else {	
			p = commands.indexOf(tokens[0]);
		}
		
		return p;
	}

	private boolean ehNumero(String texto) { 
		// true se for numero, falso se não
		//descobre se a string é um inteiro
		try {
			Integer.parseInt(texto);
			return true;
		} catch (NumberFormatException e) {
			return false;
    }
}

	/**
	 * This method proccess a move command.
	 * It must have differents formats, meaning differents internal commands
	 * @param tokens
	 * @return
	 */
	private int processMove(String[] tokens) {
		String p1 = tokens[1];
		String p2 = tokens[2];
		int p=-1;
		if ((p1.startsWith("%"))&&(p2.startsWith("%"))) { 
			//this is a moveRegReg comand
			p = commands.indexOf("moveRegReg");
		}
		else if ((!(ehNumero(p1)))&&(p2.startsWith("%"))){
			//this is a moveMemReg comand
			p = commands.indexOf("moveMemReg");
		}
		else if ((p1.startsWith("%"))&&(!(ehNumero(p2)))){
			//this is a moveRegMem comand
			p = commands.indexOf("moveRegMem");
		}
		else if ((ehNumero(p1))&&(p2.startsWith("%"))){
			//this is a moveImmReg comand
			p = commands.indexOf("moveImmReg");
		}
		
		return p;
	}

	private int processAdd(String[] tokens) {
		String p1 = tokens[1];
		String p2 = tokens[2];
		int p=-1;
		if ((p1.startsWith("%"))&&(p2.startsWith("%"))) { 
			//this is a addRegReg comand
			p = commands.indexOf("addRegReg");
		}
		else if ((!(ehNumero(p1)))&&(p2.startsWith("%"))){
			//this is a addMemReg comand
			p = commands.indexOf("addMemReg");
		}
		else if ((p1.startsWith("%"))&&(!(ehNumero(p2)))){
			//this is a addRegMem comand
			p = commands.indexOf("addRegMem");
		}
		
		return p;
	}

	private int proccessSub(String[] tokens) {
		String p1 = tokens[1];
		String p2 = tokens[2];
		int p=-1;
		if ((p1.startsWith("%"))&&(p2.startsWith("%"))) { 
			//this is a subRegReg comand
			p = commands.indexOf("subRegReg");
		}
		else if ((!(ehNumero(p1)))&&(p2.startsWith("%"))){
			//this is a subMemReg comand
			p = commands.indexOf("subMemReg");
		}
		else if (((ehNumero(p1)))&&(p2.startsWith("%"))){
			//this is a subImmReg comand
			p = commands.indexOf("subImmReg");
		}
		
		return p;
	}


	/**
	 * This method creates the executable program from the object program
	 * Step 1: check if all variables and labels mentioned in the object 
	 * program are declared in the source program
	 * Step 2: allocate memory addresses (space), from the end to the begin (stack)
	 * to store variables
	 * Step 3: identify memory positions to the labels
	 * Step 4: make the executable by replacing the labels and the variables by the
	 * corresponding memory addresses 
	 * @param filename 
	 * @throws IOException 
	 */
	public void makeExecutable(String filename) throws IOException {
		if (!checkLabels())
			return;
		execProgram = (ArrayList<String>) objProgram.clone();
		replaceAllVariables();
		replaceLabels(); //replacing all labels by the address they refer to
		replaceRegisters(); //replacing all registers by the register id they refer to
		saveExecFile(filename);
		System.out.println("Finished");
	}

	/**
	 * This method replaces all the registers names by its correspondings ids.
	 * registers names must be prefixed by %
	 */
	protected void replaceRegisters() {
		int p=0;
		for (String line:execProgram) {
			if (line.startsWith("%")){ //this line is a register
				line = line.substring(1, line.length());
				int regId = searchRegisterId(line, arch.getRegistersList());
				String newLine = Integer.toString(regId);
				execProgram.set(p, newLine);
			}
			p++;
		}
		
	}

	/**
	 * This method replaces all variables by their addresses.
	 * The addresses o0f the variables startes in the end of the memory
	 * and decreases (creating a stack)
	 */
	protected void replaceAllVariables() {
		int position = arch.getMemorySize()-1; //starting from the end of the memory
		for (String var : this.variables) { //scanning all variables
			replaceVariable(var, position);
			position --;
		}
		inicioPilha = position;
	}

	/**
	 * This method saves the execFile collection into the output file
	 * @param filename
	 * @throws IOException 
	 */
	private void saveExecFile(String filename) throws IOException {
		File file = new File(filename+".dxf");
		BufferedWriter writer = new BufferedWriter(new FileWriter(file));
		writer.write(inicioPilha + "\n");
		for (String l : execProgram)
			writer.write(l+"\n");
		writer.write("-1"); //-1 is a flag indicating that the program is finished
		writer.close();
		
	}

	/**
	 * This method replaces all labels in the execprogram by the corresponding
	 * address they refer to
	 */
	protected void replaceLabels() {
		int i=0;
		for (String label : labels) { //searching all labels
			label = "&"+label;
			int labelPointTo = labelsAdresses.get(i);
			int lineNumber = 0;
			for (String l : execProgram) {
				if (l.equals(label)) {//this label must be replaced by the address
					String newLine = Integer.toString(labelPointTo); // the address
					execProgram.set(lineNumber, newLine);
				}
				lineNumber++;
			}
			i++;
		}
		
	}

	/**
	 * This method replaces all occurences of a variable
	 * name found in the object program by his address
	 * in the executable program
	 * @param var
	 * @param position
	 */
	protected void replaceVariable(String var, int position) {
		var = "&"+var;
		int i=0;
		for (String s:execProgram) {
			if (s.equals(var)) {
				s = Integer.toString(position);
				execProgram.set(i, s);
			}
			i++;
		}
	}

	/**
	 * This method checks if all labels and variables in the object program were in the source
	 * program.
	 * The labels and the variables collection are used for this
	 */
	protected boolean checkLabels() {
		System.out.println("Checking labels and variables");
		for (String line:objProgram) {
			boolean found = false;
			if (line.startsWith("&")) { //if starts with "&", it is a label or a variable
				line = line.substring(1, line.length());
				if (labels.contains(line))
					found = true;
				if (variables.contains(line))
					found = true;
				if (!found) {
					System.out.println("FATAL ERROR! Variable or label "+line+" not declared!");
					return false;
				}
			}
		}
		return true;
	}
	
	/**
	 * This method searches for a register in the architecture register list
	 * by the register name
	 * @param line
	 * @param registersList
	 * @return
	 */
	private int searchRegisterId(String line, ArrayList<Register> registersList) {
		int i=0;
		for (Register r:registersList) {
			if (line.equals(r.getRegisterName())) {
				return i;
			}
			i++;
		}
		return -1;
	}

	public static void main(String[] args) throws IOException {
		String filename = args[0];
		Assembler assembler = new Assembler();
		System.out.println("Reading source assembler file: "+filename+".dsf");
		assembler.read(filename);
		System.out.println("Generating the object program");
		assembler.parse();
		System.out.println("Generating executable: "+filename+".dxf");
		assembler.makeExecutable(filename);
	}
		
}
