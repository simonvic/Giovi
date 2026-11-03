package it.simonvic.giovi;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.antlr.v4.gui.TestRig;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.apache.commons.cli.*;

import giovi.Module;
import giovi.Module.FileModule;
import giovi.Module.NativeModule;
import it.simonvic.giovi.antlr.GioviLexer;
import it.simonvic.giovi.antlr.GioviParser;
import it.simonvic.giovi.exceptions.GioviException;

public class Giovi {

	private static final Option OPT_HELP = Option.builder()
		.option("h")
		.longOpt("help")
		.desc("Show this help")
		.get();

	private static final Option OPT_VERBOSE = Option.builder()
		.option("v")
		.longOpt("verbose")
		.desc("")
		.get();

	private static final Option OPT_SHELL = Option.builder()
		.longOpt("shell")
		.desc("Launch interactive REPL Giovi shell")
		.get();

	private static final Option OPT_FROM_ARG = Option.builder()
		.option("f")
		.longOpt("from")
		.hasArg()
		.argName("code")
		.desc("Interpret code from argument")
		.get();

	private static final Option OPT_FORMAT = Option.builder()
		.longOpt("format")
		.hasArg()
		.argName("file")
		.desc("Format a giovi file")
		.get();

	private static final Option OPT_FORMAT_OUTPUT = Option.builder()
		.longOpt("format-output")
		.hasArg()
		.argName("output-file")
		.desc("Choose where to output formatted Giovi file")
		.get();

	private static final Option OPT_DEBUG_AST = Option.builder()
		.longOpt("debug-ast")
		.desc("Debug AST")
		.hasArg()
		.argName("text|gui")
		.desc("Choose how to show the debug AST")
		.get();

	private static final Options OPTIONS = optionsOf(
		OPT_HELP,
		OPT_VERBOSE,
		OPT_SHELL,
		OPT_FROM_ARG,
		OPT_FORMAT,
		OPT_FORMAT_OUTPUT,
		OPT_DEBUG_AST
	);

	private static void printHelp() {
		HelpFormatter f = new HelpFormatter();
		f.setWidth(80);
		f.setOptionComparator(null);
		f.printHelp("Giovi", OPTIONS, true);
	}

	private static Options optionsOf(Option... options) {
		Options opts = new Options();
		for (Option option : options) {
			opts.addOption(option);
		}
		return opts;
	}

	public static void main(String[] args) throws IOException, ParseException {
		CommandLine cli = new DefaultParser().parse(OPTIONS, args);

		if (cli.hasOption(OPT_HELP)) {
			printHelp();
			System.exit(0);
		}

		if (cli.hasOption(OPT_SHELL)) {
			new GioviShell().run();
			return;
		}

		boolean debugAst = cli.hasOption(OPT_DEBUG_AST);
		if (debugAst) {
			debugAst(cli);
			return;
		}

		try {
			visit(cli);
		} catch (GioviException ex) {
			int verbosity = cli.getOptionCount(OPT_VERBOSE);
			if (verbosity >= 3) {
				ex.printStackTrace();
			} else {
				System.err.println(ex.getMessage());
				if (verbosity >= 1) {
					Throwable cause = ex.getCause();
					while (cause != null) {
						if (verbosity >= 2) {
							System.err.println("=> " + cause);
						} else {
							System.err.println("=> " + cause.getMessage());
						}
						cause = cause.getCause();
					}
				}
			}
			System.exit(1);
		}

	}

	/**
	 * Run the interpreter
	 * @param cli
	 * @throws IOException
	 */
	private static void visit(CommandLine cli) throws IOException {
		Module module;
		CharStream charStream;
		if (cli.hasOption(OPT_FROM_ARG)) {
			charStream = CharStreams.fromString(cli.getOptionValue(OPT_FROM_ARG));
			module = new NativeModule("--", GioviVisitor.ROOT_MODULE);
		} else {
			String[] cliArgs = cli.getArgs();
			if (cliArgs.length < 1) {
				printHelp();
				System.exit(1);
			}
			String fileArg = cliArgs[0];
			if (fileArg.equals("-")) {
				charStream = CharStreams.fromStream(System.in);
				module = new NativeModule("-", GioviVisitor.ROOT_MODULE);
			} else {
				charStream = CharStreams.fromStream(new FileInputStream(fileArg));
				module = new FileModule(URI.create("file://" + fileArg));
			}
		}

		var lexer = new GioviLexer(charStream);
		var parser = new GioviParser(new CommonTokenStream(lexer));
		var tree = parser.begin();
		var visitor = new GioviVisitor(module);
		visitor.visit(tree);
	}

	/**
	 * Run the test rig
	 * @param cli
	 */
	private static void debugAst(CommandLine cli) {
		String showMethod = switch (cli.getOptionValue(OPT_DEBUG_AST)) {
			case "gui" -> "-gui";
			case "text" -> "-tree";
			default -> {
				printHelp();
				System.exit(1);
				yield null;
			}
		};
		var testrigArgs = new ArrayList<>(
			List.of(
				"it.simonvic.giovi.antlr.Giovi",
				"begin",
				showMethod
			)
		);
		if (cli.hasOption(OPT_FROM_ARG)) {
			// code from argument
			System.setIn(new ByteArrayInputStream(cli.getOptionValue(OPT_FROM_ARG).getBytes()));
		} else {
			String[] cliArgs = cli.getArgs();
			if (cliArgs.length == 1) {
				// code from file
				testrigArgs.add(cliArgs[0]);
			}
			// code from stdin
		}
		try {
			TestRig.main(testrigArgs.toArray(new String[] {}));
		} catch (Exception e) {
			System.err.println(e.getMessage());
			System.exit(1);
		}
	}

}
