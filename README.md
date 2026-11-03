# Giovi

Giovi (pronounced as "*jovi*") is a high level, multipurpose, strongly typed,
imperative programming and scripting language.

This is a proof-of-concept implementation of an interpreter; for an overview of
the language see [GioviSpecs](https://github.com/simonvic/GioviSpecs), or the
[manual](https://github.com/simonvic/GioviSpecs_tex) for a more formal
specification.

## Getting started

To build the project you'll need the latest JDK and
[maven](https://maven.apache.org/).

### Building from source

1. Clone the repo
  ```bash
  $ git clone https://github.com/simonvic/Giovi.git
  ```

2. Initialize submodules: this project relies on the grammar files provided by
  [GioviSpecs](https://github.com/simonvic/GioviSpecs); before building the
  project, make sure to initialize the submodules
  ```bash
  $ git submodule update --init
  ```

3. Build with [maven](https://maven.apache.org/).
  ```bash
  $ mvn package
  ```
  This will produce a "fat-jar" (`target/Giovi.jar`)

> [!NOTE]
> If the grammar files change, you may need to regenerate the parser. You can
> do so via the antlr plugin for maven.
>
> ```bash
> $ mvn antlr4:antlr4
> ```
>
> This step is done automatically when building the project.

### Usage

The interpreter can be launched with `java -jar path/to/Giovi.jar`; you can
define an alias in your shell to make the invocation easier.

```bash
alias giovi='java -jar path/to/Giovi.jar'
```

You can execute a program by passing it as the first argument

```bash
giovi some_script.giovi
```

Alternatively, you can pass the program directly as an argument...

```bash
giovi -f '"hello world" -> _out'
```

... or from standard input

```bash
echo '"hello world" -> _out' | giovi -
```

For more info, see the help page

```bash
giovi --help
```

### REPL

A minimal REPL (Read Evaluation Print Loop) is available, allowing you to write
and execute code on the fly

```bash
giovi --repl
> "The sum of 10 and 20 is equal to ${10 + 20}" -> _out
> The sum of 10 and 20 is equal to 30
```

#### Syntax tree

You can pass the `--show-tree` argument to show the syntax tree of a program;
the tree can be output as text `--show-tree=text` or in a GUI with
`--show-tree=gui`

```bash
giovi -f '"hello world" -> _out' --show-tree=gui
```
