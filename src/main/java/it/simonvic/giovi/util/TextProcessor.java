package it.simonvic.giovi.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

import giovi.GioviParserVisitResult;
import giovi.lang.GioviText;
import it.simonvic.giovi.GioviVisitor;
import it.simonvic.giovi.antlr.GioviLexer;
import it.simonvic.giovi.antlr.GioviParser;
import it.simonvic.giovi.exceptions.GioviException;
import it.simonvic.giovi.lang.Scope;

public class TextProcessor {


	private static final String QUOTED_REPLACEMENT_SLASH = Matcher.quoteReplacement("\\");
	private static final Pattern PATTERN_QUOTED_ESCAPED_SLASH = Pattern.compile(
		Pattern.quote("\\\\")
	);
	private static final Pattern PATTERN_QUOTED_ESCAPED_SPACE = Pattern.compile(
		Pattern.quote("\\s")
	);
	private static final Pattern PATTERN_QUOTED_ESCAPED_TAB = Pattern.compile(
		Pattern.quote("\\t")
	);
	private static final Pattern PATTERN_QUOTED_ESCAPED_NEWLINE = Pattern.compile(
		Pattern.quote("\\n")
	);
	private static final Pattern PATTERN_QUOTED_ESCAPED_BACKSPACE = Pattern.compile(
		Pattern.quote("\\b")
	);
	private static final Pattern PATTERN_QUOTED_ESCAPED_RETURN = Pattern.compile(
		Pattern.quote("\\r")
	);
	private static final Pattern PATTERN_QUOTED_ESCAPED_FORMFEED = Pattern.compile(
		Pattern.quote("\\f")
	);

	private static final Pattern PATTERN_ESCAPE_CHAR = Pattern.compile(
		Matcher.quoteReplacement("\\([\"'${}])")
	);

	private static final Pattern PATTERN_ESCAPE_UNICODE = Pattern.compile(
		Matcher.quoteReplacement("\\u([a-fA-F0-9]{4})")
	);

	private static final Pattern PATTERN_EXPRESSION = Pattern.compile("\\$\\{([^\\$]*)}");
	private static final Pattern PATTERN_VARIABLE = Pattern.compile("\\$[a-zA-Z]\\w*");

	private String text;

	public TextProcessor(String text) {
		this.text = text;
	}

	public GioviText collect() {
		return new GioviText(text);
	}

	public String collectString() {
		return text;
	}

	public static TextProcessor of(String text) {
		return new TextProcessor(text);
	}

	public TextProcessor trimDelimiters(int delimitersCount) {
		this.text = trimDelimiters(this.text, delimitersCount);
		return this;
	}

	public TextProcessor injectVariables(Scope scope) {
		this.text = injectVariables(this.text, scope);
		return this;
	}

	public TextProcessor injectExpressions(GioviVisitor visitor) {
		this.text = injectExpressions(this.text, visitor);
		return this;
	}

	public TextProcessor trimIncidentalWhitespaces() {
		this.text = trimIncidentalWhiteSpaces(this.text);
		return this;
	}

	public TextProcessor unescapeEscapes() {
		this.text = unescapeEscapes(this.text);
		return this;
	}


	public static String trimDelimiters(String text, int delimitersCount) {
		return text.substring(delimitersCount, text.length() - delimitersCount);
	}

	public static String injectVariables(String text, Scope scope) {
		return PATTERN_VARIABLE
			.matcher(text)
			.replaceAll(
				matchResult -> scope
					.getVariable(matchResult.group().substring(1))
					.orElseThrow(
						() -> new GioviException(
							"Variable not declared: " + matchResult.group().substring(1)
						)
					)
					.unwrap()
					.toString()
			);
	}

	public static String injectExpressions(String text, GioviVisitor visitor) {
		return PATTERN_EXPRESSION
			.matcher(text)
			.replaceAll(matchResult -> {
				GioviLexer lexer = new GioviLexer(CharStreams.fromString(matchResult.group(1)));
				CommonTokenStream tokens = new CommonTokenStream(lexer);
				GioviParser parser = new GioviParser(tokens);
				GioviParserVisitResult expression = visitor.visit(parser.expression());
				return expression != null
					? expression.toString()
					: "";
			});
	}

	public static String trimIncidentalWhiteSpaces(String text) {
		if (text.isEmpty()) return text;

		// find leader character used for indentation
		char indentationLeader = indentationLeader(text);

		// get minimum count of incidental indentation whitespaces
		int minIncidentalWhiteSpace = text.lines()
			.skip(1)
			.mapToInt(line -> TextProcessor.startingIndentationCharCount(line, indentationLeader))
			.min()
			.orElse(0);

		StringBuilder s = new StringBuilder();
		List<String> linesList = new ArrayList<>(text.lines().toList());
		switch (linesList.size()) {
			case 0:
				return "";
			case 1:
				return linesList.getFirst();
		}

		// if first line (i.e. line with delimiter) is empty, skip it
		if (linesList.getFirst().isEmpty()) {
			linesList.removeFirst();
		}

		// build text and remove all incidental indentation characters
		linesList.forEach(line -> {
			s.append(
				line.replaceFirst(indentationLeader + "{" + minIncidentalWhiteSpace + "}", "")
			);
			s.append("\n");
		});

		// delete last new line if last line (i.e. line with delimiter) is not empty
		if (text.charAt(text.length() - 1) != '\n') {
			s.deleteCharAt(s.length() - 1);
		}
		return s.toString();
	}

	private static int startingIndentationCharCount(String line, char indentationLeader) {
		if (line.isEmpty()) return 0;
		int count = 0;
		char firstChar = line.charAt(0);
		if (firstChar != '\t' && firstChar != ' ') {
			return 0;
		}
		for (char c : line.toCharArray()) {
			if (c != indentationLeader) {
				return count;
			}
			count++;
		}
		return count;
	}

	public static char indentationLeader(String text) {
		String[] lines = text.split("\n");
		if (lines.length <= 1 || lines[1].isEmpty()) return '\t';
		return lines[1].charAt(0) == ' ' ? ' ' : '\t';
	}

	public static String unescapeEscapes(String text) {
		text = PATTERN_QUOTED_ESCAPED_SLASH.matcher(text).replaceAll(QUOTED_REPLACEMENT_SLASH);
		text = PATTERN_QUOTED_ESCAPED_SPACE.matcher(text).replaceAll("\s");
		text = PATTERN_QUOTED_ESCAPED_TAB.matcher(text).replaceAll("\t");
		text = PATTERN_QUOTED_ESCAPED_NEWLINE.matcher(text).replaceAll("\n");
		text = PATTERN_QUOTED_ESCAPED_BACKSPACE.matcher(text).replaceAll("\b");
		text = PATTERN_QUOTED_ESCAPED_RETURN.matcher(text).replaceAll("\r");
		text = PATTERN_QUOTED_ESCAPED_FORMFEED.matcher(text).replaceAll("\f");
		text = PATTERN_ESCAPE_CHAR.matcher(text).replaceAll(result -> result.group(1));
		text = PATTERN_ESCAPE_UNICODE.matcher(text).replaceAll(
			result -> String.valueOf((char) Integer.parseInt(result.group(1), 16))
		);
		return text;
	}

}
