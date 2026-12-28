package io.github.kgbis.phatjellyfin.arguments;

import io.github.kgbis.phatjellyfin.action.RootCommandExecutor;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RootCommandTest {

	private final Set<Class<?>> commands = Set.of(ListServersCommand.class, AddServerCommand.class,
			RemoveServerCommand.class, RenameServerCommand.class, DefaultServerCommand.class);

	@Mock
	RemoveServerCommand removeServerCommand;

	@Mock
	private RootCommandExecutor rootCommandExecutor;

	private CommandLine cmd;

	private StringWriter out;

	private StringWriter err;

	@BeforeEach
	void setUp() {
		RootCommand rootCommand = new RootCommand(rootCommandExecutor);

		// Custom factory to allow Picocli to instantiate subcommands that lack a
		// no-argument constructor
		CommandLine.IFactory testFactory = new CommandLine.IFactory() {
			@Override
			public <K> K create(Class<K> cls) throws Exception {
				if (commands.contains(cls)) {
					// Returns a Mockito mock to satisfy Picocli initialization.
					return mock(cls);
				}
				// For HelpCommand or other internal Picocli classes, use the default
				// factory.
				return CommandLine.defaultFactory().create(cls);
			}
		};

		cmd = new CommandLine(rootCommand, testFactory);

		out = new StringWriter();
		err = new StringWriter();
		cmd.setOut(new PrintWriter(out));
		cmd.setErr(new PrintWriter(err));
	}

	@Test
	void shouldExecuteWithDefaultArguments() {
		when(rootCommandExecutor.execute(any())).thenReturn(0);

		// execute it as if it were the command line
		int exitCode = cmd.execute("C:\\Music\\Artist");

		assertEquals(0, exitCode);

		// capture the CliArguments object that passed to the executor
		ArgumentCaptor<CliArguments> captor = ArgumentCaptor.forClass(CliArguments.class);
		verify(rootCommandExecutor).execute(captor.capture());

		CliArguments args = captor.getValue();
		assertFalse(args.apply());
		assertFalse(args.recursive());
		assertEquals(List.of(Path.of("C:\\Music\\Artist")), args.folders());
	}

	@Test
	void shouldParseOptionsAndMultipleFolders() {
		when(rootCommandExecutor.execute(any())).thenReturn(0);

		int exitCode = cmd.execute("-a", "-r", "--server", "mi-servidor", "folder1", "folder2");

		assertEquals(0, exitCode);

		ArgumentCaptor<CliArguments> captor = ArgumentCaptor.forClass(CliArguments.class);
		verify(rootCommandExecutor).execute(captor.capture());

		CliArguments args = captor.getValue();
		assertTrue(args.apply());
		assertTrue(args.recursive());
		assertEquals("mi-servidor", args.serverProfile());
		assertEquals(List.of(Path.of("folder1"), Path.of("folder2")), args.folders());
	}

	@Test
	void shouldFailIfNoFoldersOrSubcommandAreProvided() {
		int exitCode = cmd.execute(); // Sin argumentos

		// Picocli catches ParameterException and returns a usage error code (usally 2).
		assertEquals(CommandLine.ExitCode.USAGE, exitCode);
		assertTrue(err.toString().contains("Missing required parameter: '<folders>'"));
		verifyNoInteractions(rootCommandExecutor);
	}

	@Test
	void shouldShowHelpWithHelpFlag() {
		int exitCode = cmd.execute("--help");

		assertEquals(0, exitCode);
		assertTrue(out.toString().contains("Update Jellyfin metadata"));
		verifyNoInteractions(rootCommandExecutor);
	}

}
